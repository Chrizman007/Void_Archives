const test = require('node:test');
const assert = require('node:assert/strict');
const path = require('node:path');
const mongoose = require('mongoose');
const protoLoader = require('@grpc/proto-loader');

const { Articulo, CATEGORIAS_VALIDAS, ESTADOS_VALIDOS } = require('../src/dominio/schemas/ArticuloSchema');
const { ArticuloDTO } = require('../src/infraestructura/dto/ArticuloDTO');

test('ArticuloSchema: valida categorías y estados oficiales de Void Archives', () => {
  assert.deepEqual(CATEGORIAS_VALIDAS, ['Lore', 'Items', 'Enemigos', 'Ubicaciones', 'Personajes']);
  assert.deepEqual(ESTADOS_VALIDOS, ['EnBorrador', 'EnRevision', 'Publicado', 'Archivado']);

  const docValido = new Articulo({
    titulo: 'El Caballero del Vacío',
    descripcion: 'Vasija elegida para contener la infección.',
    contenido: 'Crónica completa de Hallownest.',
    categoria: 'Personajes',
    autorId: new mongoose.Types.ObjectId(),
    autor: 'Cornifer'
  });

  const errValido = docValido.validateSync();
  assert.equal(errValido, undefined);
  assert.equal(docValido.estado, 'EnBorrador');
  assert.equal(docValido.vistas, 0);
});

test('ArticuloSchema: rechaza categorías no permitidas', () => {
  const docInvalido = new Articulo({
    titulo: 'Crónica inválida',
    descripcion: 'Prueba',
    contenido: 'Texto',
    categoria: 'CategoriaInexistente',
    autorId: new mongoose.Types.ObjectId()
  });

  const err = docInvalido.validateSync();
  assert.ok(err);
  assert.ok(err.errors.categoria);
});

test('ArticuloDTO: mapea campos multimedia de imagen y video MP4 (CU05)', () => {
  const fakeId = new mongoose.Types.ObjectId();
  const dto = new ArticuloDTO({
    _id: fakeId,
    titulo: 'Sendero Verde',
    categoria: 'Ubicaciones',
    descripcion: 'Zona de vegetación exuberante.',
    contenido: 'Detalle completo.',
    estado: 'Publicado',
    vistas: 42,
    imagen: 'sendero.png',
    video: 'sendero_demo.mp4',
    autorId: fakeId,
    autor: 'Hornet'
  });

  assert.equal(dto.id, fakeId);
  assert.equal(dto.imagen, 'sendero.png');
  assert.equal(dto.video, 'sendero_demo.mp4');
  assert.equal(dto.estado, 'Publicado');
});

test('Contrato gRPC: media.proto carga correctamente las definiciones RPC', () => {
  const protoPath = path.join(__dirname, '..', 'grpc', 'media.proto');
  const packageDef = protoLoader.loadSync(protoPath, {
    keepCase: true,
    longs: String,
    enums: String,
    defaults: true,
    oneofs: true
  });
  assert.ok(packageDef);
});
