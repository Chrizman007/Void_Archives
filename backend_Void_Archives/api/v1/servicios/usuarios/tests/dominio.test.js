const test = require('node:test');
const assert = require('node:assert/strict');
const mongoose = require('mongoose');

const { Usuario, ROLES_VALIDOS } = require('../src/dominio/schemas/UsuarioSchema');
const { UsuarioDTO } = require('../src/infraestructura/dto/UsuarioDTO');

test('UsuarioSchema: valida los 3 roles RBAC oficiales y asigna lector por defecto', () => {
  assert.deepEqual(ROLES_VALIDOS, ['lector', 'administrador', 'desarrollador']);

  const nuevoUsuario = new Usuario({
    nombre: 'Quirrel',
    correo: 'quirrel@voidarchives.com',
    password: 'Password123!'
  });

  const err = nuevoUsuario.validateSync();
  assert.equal(err, undefined);
  assert.equal(nuevoUsuario.rol, 'lector');
});

test('UsuarioSchema: rechaza roles fuera del modelo RBAC (CU13)', () => {
  const usuarioRolInvalido = new Usuario({
    nombre: 'Zote',
    correo: 'zote@voidarchives.com',
    password: 'Password123!',
    rol: 'superroot'
  });

  const err = usuarioRolInvalido.validateSync();
  assert.ok(err);
  assert.ok(err.errors.rol);
});

test('UsuarioDTO: omite el hash de contraseña al serializar respuestas públicas', () => {
  const id = new mongoose.Types.ObjectId();
  const dto = new UsuarioDTO({
    _id: id,
    nombre: 'Rey Pálido',
    correo: 'admin@voidarchives.com',
    password: '$2a$10$hash_secreto_no_exponer',
    rol: 'administrador'
  });

  assert.equal(dto.id, id);
  assert.equal(dto.rol, 'administrador');
  assert.equal(Object.prototype.hasOwnProperty.call(dto, 'password'), false);
});
