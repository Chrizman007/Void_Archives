const test = require('node:test');
const assert = require('node:assert/strict');
const mongoose = require('mongoose');

const { Comentario } = require('../src/dominio/schemas/ComentarioSchema');
const { ComentarioDTO } = require('../src/infraestructura/dto/ComentarioDTO');

test('ComentarioSchema: exige articuloId, autorId, contenido y orden secuencial', () => {
  const comentarioValido = new Comentario({
    articuloId: new mongoose.Types.ObjectId(),
    autorId: new mongoose.Types.ObjectId(),
    autorNombre: 'Iselda',
    contenido: 'Excelente mapa de Bocasucia.',
    orden: 1
  });

  assert.equal(comentarioValido.validateSync(), undefined);

  const comentarioIncompleto = new Comentario({ autorNombre: 'Iselda' });
  const err = comentarioIncompleto.validateSync();
  assert.ok(err.errors.articuloId);
  assert.ok(err.errors.contenido);
});

test('ComentarioDTO: transforma documento Mongoose a contrato REST limpio', () => {
  const id = new mongoose.Types.ObjectId();
  const articuloId = new mongoose.Types.ObjectId();
  const autorId = new mongoose.Types.ObjectId();

  const dto = new ComentarioDTO({
    _id: id,
    articuloId,
    autorId,
    autorNombre: 'Cornifer',
    contenido: 'Actualización de coordenadas.',
    orden: 3
  });

  assert.equal(dto.id, id);
  assert.equal(dto.articuloId, articuloId);
  assert.equal(dto.autorNombre, 'Cornifer');
  assert.equal(dto.orden, 3);
});
