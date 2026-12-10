const test = require('node:test');
const assert = require('node:assert/strict');
const http = require('node:http');
const fs = require('node:fs');
const path = require('node:path');
const express = require('express');
const mongoose = require('mongoose');
const jwt = require('jsonwebtoken');
const grpc = require('@grpc/grpc-js');
const protoLoader = require('@grpc/proto-loader');

const { ArticuloRepository } = require('../src/dominio/repositorio/ArticuloRepositorio');
const { router, config } = require('../src/negocios/ArticuloService');
const { iniciarServidorGrpc } = require('../grpc/GrpcServer');

config.jwtSecret = 'void_archives_ci_test_secret_2026';

const storeArticulos = new Map();

function instalarMockRepositorioArticulos() {
  storeArticulos.clear();

  ArticuloRepository.obtenerTodos = async () => Array.from(storeArticulos.values());

  ArticuloRepository.obtenerPorId = async (id) => storeArticulos.get(String(id)) || null;

  ArticuloRepository.crear = async (datos) => {
    const _id = new mongoose.Types.ObjectId();
    const doc = {
      _id,
      titulo: datos.titulo,
      categoria: datos.categoria,
      descripcion: datos.descripcion,
      contenido: datos.contenido,
      estado: datos.estado || 'Publicado',
      vistas: datos.vistas || 0,
      imagen: datos.imagen || '',
      video: datos.video || '',
      autorId: datos.autorId,
      autor: datos.autor,
      createdAt: new Date(),
      updatedAt: new Date()
    };
    storeArticulos.set(String(_id), doc);
    return doc;
  };

  ArticuloRepository.actualizar = async (id, datos) => {
    const doc = storeArticulos.get(String(id));
    if (!doc) return null;
    Object.assign(doc, datos, { updatedAt: new Date() });
    return doc;
  };

  ArticuloRepository.eliminarPorId = async (id) => {
    const doc = storeArticulos.get(String(id));
    if (!doc) return null;
    storeArticulos.delete(String(id));
    return doc;
  };

  // Emula incremento atómico $inc de MongoDB bajo concurrencia
  ArticuloRepository.incrementarVistas = async (id) => {
    const doc = storeArticulos.get(String(id));
    if (!doc) return null;
    doc.vistas = (doc.vistas || 0) + 1;
    return doc;
  };

  ArticuloRepository.actualizarImagen = async (id, nombreImagen) => {
    const doc = storeArticulos.get(String(id));
    if (!doc) return null;
    doc.imagen = nombreImagen;
    return doc;
  };

  ArticuloRepository.actualizarVideo = async (id, nombreVideo) => {
    const doc = storeArticulos.get(String(id));
    if (!doc) return null;
    doc.video = nombreVideo;
    return doc;
  };
}

test('Suite Funcional Artículos: CU02, CU03, CU04, CU05 (REST+gRPC), CU06, CU08, CU09, CU14, CU15 y Concurrencia', async (t) => {
  instalarMockRepositorioArticulos();

  const app = express();
  app.set('trust proxy', true);
  app.use(express.json({ limit: '50mb' }));
  app.use('/articulos', router);

  const server = http.createServer(app);
  await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve));
  const port = server.address().port;
  const baseUrl = `http://127.0.0.1:${port}/articulos`;

  const adminId = String(new mongoose.Types.ObjectId());
  const tokenAdmin = jwt.sign({ id: adminId, nombre: 'Rey Pálido', rol: 'administrador' }, config.jwtSecret);
  const tokenLector = jwt.sign({ id: String(new mongoose.Types.ObjectId()), nombre: 'Cornifer', rol: 'lector' }, config.jwtSecret);

  const archivosTemporales = [];
  t.after(() => {
    server.close();
    for (const f of archivosTemporales) {
      if (fs.existsSync(f)) fs.unlinkSync(f);
    }
  });

  // ── CU02: Registrar Artículo ───────────────────────────────────────────────
  const resBloqueoLector = await fetch(baseUrl, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${tokenLector}` },
    body: JSON.stringify({ titulo: 'Intento Lector', categoria: 'Lore', descripcion: 'd', contenido: 'c' })
  });
  assert.equal(resBloqueoLector.status, 403, 'CU02: Lector no puede crear artículos (403)');

  const categoriasSemilla = ['Lore', 'Items', 'Enemigos', 'Ubicaciones', 'Personajes'];
  let idPrincipal = null;
  for (const cat of categoriasSemilla) {
    const resCrear = await fetch(baseUrl, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${tokenAdmin}` },
      body: JSON.stringify({
        titulo: `Crónica de ${cat}`,
        categoria: cat,
        descripcion: `Resumen oficial de ${cat}`,
        contenido: `Contenido detallado sobre ${cat} en Hallownest.`,
        estado: 'Publicado'
      })
    });
    assert.equal(resCrear.status, 201, `CU02: Creación de categoría ${cat} debe devolver 201`);
    const creado = await resCrear.json();
    if (!idPrincipal) idPrincipal = creado.articulo.id;
  }

  // ── CU08 + Concurrencia: Buscar/Visualizar e Incremento Concurrente de Vistas ─
  const lecturasConcurrentes = Array.from({ length: 8 }, (_, idx) =>
    fetch(`${baseUrl}/${idPrincipal}`, {
      headers: { 'X-Forwarded-For': `10.20.30.${idx + 1}` }
    })
  );
  const respuestasVistas = await Promise.all(lecturasConcurrentes);
  for (const r of respuestasVistas) {
    assert.equal(r.status, 200, 'CU08: Lectura concurrente exitosa');
  }
  const resDetalle = await fetch(`${baseUrl}/${idPrincipal}`, {
    headers: { 'X-Forwarded-For': '10.20.30.1' } // Misma IP dentro del cooldown -> no duplica vista
  });
  const detalleActual = await resDetalle.json();
  assert.equal(detalleActual.vistas, 8, 'Concurrencia CU08: 8 clientes simultáneos + cooldown anti-spam deben totalizar exactamente 8 vistas');

  // ── CU03: Actualizar Artículo ──────────────────────────────────────────────
  const resActualizar = await fetch(`${baseUrl}/${idPrincipal}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${tokenAdmin}` },
    body: JSON.stringify({
      titulo: 'Crónica de Lore (Edición Definitiva)',
      contenido: 'Texto histórico revisado por los Archivos del Vacío.'
    })
  });
  assert.equal(resActualizar.status, 200, 'CU03: Actualización debe responder 200');
  const dataActualizada = await resActualizar.json();
  assert.equal(dataActualizada.articulo.titulo, 'Crónica de Lore (Edición Definitiva)');

  // ── CU14: Archivar y Restaurar Artículo ────────────────────────────────────
  const resArchivar = await fetch(`${baseUrl}/${idPrincipal}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${tokenAdmin}` },
    body: JSON.stringify({ estado: 'Archivado' })
  });
  assert.equal(resArchivar.status, 200, 'CU14: Archivado debe responder 200');
  assert.equal((await resArchivar.json()).articulo.estado, 'Archivado');

  const resRestaurar = await fetch(`${baseUrl}/${idPrincipal}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${tokenAdmin}` },
    body: JSON.stringify({ estado: 'Publicado' })
  });
  assert.equal((await resRestaurar.json()).articulo.estado, 'Publicado', 'CU14: Restauración a Publicado');

  // ── CU05: Subir Multimedia (Imagen REST, Video MP4 REST y Streaming gRPC) ──
  const pngTinyBase64 = Buffer.from('VOID_ARCHIVES_PNG_TEST').toString('base64');
  const resImg = await fetch(`${baseUrl}/${idPrincipal}/imagen`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${tokenAdmin}` },
    body: JSON.stringify({ nombreArchivo: 'ci_test_img.png', imagenBase64: pngTinyBase64 })
  });
  assert.equal(resImg.status, 200, 'CU05: Subida de imagen REST debe responder 200');
  archivosTemporales.push(path.join(__dirname, '..', 'public', 'imagenes', 'ci_test_img.png'));

  const mp4TinyBase64 = Buffer.from('VOID_ARCHIVES_MP4_STREAM_TEST').toString('base64');
  const resVid = await fetch(`${baseUrl}/${idPrincipal}/video`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${tokenAdmin}` },
    body: JSON.stringify({ nombreArchivo: 'ci_test_video.mp4', videoBase64: mp4TinyBase64 })
  });
  assert.equal(resVid.status, 200, 'CU05: Subida de video MP4 debe responder 200');
  assert.equal((await resVid.json()).articulo.video, 'ci_test_video.mp4');
  archivosTemporales.push(path.join(__dirname, '..', 'public', 'videos', 'ci_test_video.mp4'));

  // Prueba real de Streaming binario sobre gRPC (SubirImagen + DescargarImagen)
  const grpcPortTest = 50591;
  const grpcServer = iniciarServidorGrpc(grpcPortTest);
  await new Promise((r) => setTimeout(r, 150));

  const protoDef = protoLoader.loadSync(path.join(__dirname, '..', 'proto', 'media.proto'), {
    keepCase: true,
    longs: String,
    enums: String,
    defaults: true,
    oneofs: true
  });
  const MediaService = grpc.loadPackageDefinition(protoDef).media.MediaService;
  const grpcClient = new MediaService(`127.0.0.1:${grpcPortTest}`, grpc.credentials.createInsecure());

  const payloadBinario = Buffer.from('GRPC_BINARY_CHUNK_HALLOWNEST_2026');
  const respGrpcUpload = await new Promise((resolve, reject) => {
    const stream = grpcClient.SubirImagen((err, response) => (err ? reject(err) : resolve(response)));
    stream.write({ articuloId: idPrincipal, nombreArchivo: 'ci_grpc_test.png', chunk: payloadBinario });
    stream.end();
  });
  assert.equal(respGrpcUpload.exito, true, 'CU05 gRPC: Streaming SubirImagen exitoso');
  archivosTemporales.push(path.join(__dirname, '..', 'public', 'imagenes', 'ci_grpc_test.png'));

  const descargadoGrpc = await new Promise((resolve, reject) => {
    const chunks = [];
    const call = grpcClient.DescargarImagen({ nombreArchivo: 'ci_grpc_test.png' });
    call.on('data', (msg) => chunks.push(msg.chunk));
    call.on('end', () => resolve(Buffer.concat(chunks)));
    call.on('error', reject);
  });
  assert.deepEqual(descargadoGrpc, payloadBinario, 'CU05 gRPC: Integridad binaria exacta en DescargarImagen');
  grpcClient.close();
  grpcServer.forceShutdown();

  // ── CU06: Consumir API Pública y Rupturas de Protocolo (FA01 400 / FA02 404) ─
  const resFa01 = await fetch(`${baseUrl}/id_malformado_ruptura`);
  assert.equal(resFa01.status, 400, 'CU06 FA01: ID corrupto debe responder HTTP 400 controlada');

  const resFa02 = await fetch(`${baseUrl}/000000000000000000000000`);
  assert.equal(resFa02.status, 404, 'CU06 FA02: ObjectId inexistente debe responder HTTP 404 controlada');

  // ── CU09 & CU15: Actividad por Categoría y Exportación Íntegra de Catálogo JSON ─
  const resCatalogo = await fetch(baseUrl);
  assert.equal(resCatalogo.status, 200, 'CU09/CU15: Consulta íntegra del catálogo');
  const catalogoJson = await resCatalogo.json();
  assert.equal(catalogoJson.total, 5, 'CU09: Las 5 categorías están presentes para métricas de actividad');
  const exportSerialized = JSON.stringify(catalogoJson, null, 2);
  assert.ok(exportSerialized.includes('ci_test_video.mp4'), 'CU15: Respaldo JSON conserva metadatos multimedia');

  // ── CU04: Eliminar Artículo Definitivamente ────────────────────────────────
  const resEliminar = await fetch(`${baseUrl}/${idPrincipal}`, {
    method: 'DELETE',
    headers: { Authorization: `Bearer ${tokenAdmin}` }
  });
  assert.equal(resEliminar.status, 200, 'CU04: Eliminación permanente responde 200');

  const resVerificarBorrado = await fetch(`${baseUrl}/${idPrincipal}`);
  assert.equal(resVerificarBorrado.status, 404, 'CU04: Artículo eliminado ya no existe en catálogo');
});
