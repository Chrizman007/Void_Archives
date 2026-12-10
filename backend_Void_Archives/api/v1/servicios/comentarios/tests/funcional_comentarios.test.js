const test = require('node:test');
const assert = require('node:assert/strict');
const http = require('node:http');
const express = require('express');
const mongoose = require('mongoose');
const jwt = require('jsonwebtoken');

const { ComentarioRepository } = require('../src/dominio/repositorio/ComentarioRepositorio');
const { router, config } = require('../src/negocios/ComentarioService');

config.jwtSecret = 'void_archives_ci_test_secret_2026';

const storeComentarios = new Map();
const storeContadores = new Map();

function instalarMockRepositorioComentarios() {
  storeComentarios.clear();
  storeContadores.clear();

  ComentarioRepository.listarPorArticulo = async (articuloId, limit = 100, skip = 0) => {
    const lista = Array.from(storeComentarios.values())
      .filter((c) => String(c.articuloId) === String(articuloId))
      .sort((a, b) => a.orden - b.orden);
    return lista.slice(skip, skip + limit);
  };

  // Emula la secuencia atómica $inc de CommentCounter en MongoDB
  ComentarioRepository.crearConSecuencia = async (articuloId, autorId, autorNombre, contenido) => {
    const key = String(articuloId);
    const siguienteOrden = (storeContadores.get(key) || 0) + 1;
    storeContadores.set(key, siguienteOrden);

    const _id = new mongoose.Types.ObjectId();
    const doc = {
      _id,
      articuloId: new mongoose.Types.ObjectId(articuloId),
      autorId: new mongoose.Types.ObjectId(autorId),
      autorNombre,
      contenido,
      orden: siguienteOrden,
      createdAt: new Date(),
      updatedAt: new Date()
    };
    storeComentarios.set(String(_id), doc);
    return doc;
  };

  ComentarioRepository.eliminarPorId = async (id) => {
    const doc = storeComentarios.get(String(id));
    if (!doc) return null;
    storeComentarios.delete(String(id));
    return doc;
  };
}

test('Suite Funcional Comentarios: CU11 (Publicación y Concurrencia Simultánea) y CU12 (Moderación RBAC)', async (t) => {
  instalarMockRepositorioComentarios();

  const app = express();
  app.use(express.json());
  app.use('/comentarios', router);

  const server = http.createServer(app);
  await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve));
  const port = server.address().port;
  const baseUrl = `http://127.0.0.1:${port}/comentarios`;

  t.after(() => server.close());

  const articuloId = String(new mongoose.Types.ObjectId());
  const tokenLector = jwt.sign(
    { id: String(new mongoose.Types.ObjectId()), nombre: 'Quirrel', rol: 'lector' },
    config.jwtSecret
  );
  const tokenAdmin = jwt.sign(
    { id: String(new mongoose.Types.ObjectId()), nombre: 'Rey Pálido', rol: 'administrador' },
    config.jwtSecret
  );

  // ── CU11: Validación de comentario vacío (400) y concurrencia de 10 envíos simultáneos ─
  const resVacio = await fetch(`${baseUrl}/${articuloId}`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${tokenLector}` },
    body: JSON.stringify({ contenido: '   ' })
  });
  assert.equal(resVacio.status, 400, 'CU11: Comentario vacío debe rechazarse con HTTP 400');

  const enviosSimultaneos = Array.from({ length: 10 }, (_, idx) =>
    fetch(`${baseUrl}/${articuloId}`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${tokenLector}` },
      body: JSON.stringify({ contenido: `Anotación concurrente #${idx + 1} en el archivo` })
    })
  );

  const respuestas = await Promise.all(enviosSimultaneos);
  for (const r of respuestas) {
    assert.equal(r.status, 201, 'CU11: Creación concurrente exitosa con HTTP 201');
  }

  const resLista = await fetch(`${baseUrl}/${articuloId}`);
  assert.equal(resLista.status, 200);
  const dataLista = await resLista.json();
  assert.equal(dataLista.total, 10, 'Concurrencia CU11: Deben persistirse los 10 comentarios simultáneos sin pérdida');
  const ordenes = dataLista.comentarios.map((c) => c.orden);
  assert.deepEqual(ordenes, [1, 2, 3, 4, 5, 6, 7, 8, 9, 10], 'Consistencia CU11: Secuencia estricta sin colisiones');

  // ── CU12: Moderación de Comentarios (Solo Administrador) ───────────────────
  const primerComentarioId = dataLista.comentarios[0].id;

  const resIntentoLector = await fetch(`${baseUrl}/${primerComentarioId}`, {
    method: 'DELETE',
    headers: { Authorization: `Bearer ${tokenLector}` }
  });
  assert.equal(resIntentoLector.status, 403, 'CU12: Un lector no puede moderar comentarios (403)');

  const resModerarAdmin = await fetch(`${baseUrl}/${primerComentarioId}`, {
    method: 'DELETE',
    headers: { Authorization: `Bearer ${tokenAdmin}` }
  });
  assert.equal(resModerarAdmin.status, 200, 'CU12: El administrador elimina el comentario exitosamente (200)');

  const resListaPost = await fetch(`${baseUrl}/${articuloId}`);
  const dataPost = await resListaPost.json();
  assert.equal(dataPost.total, 9, 'CU12: El comentario moderado ya no aparece en el artículo');
});
