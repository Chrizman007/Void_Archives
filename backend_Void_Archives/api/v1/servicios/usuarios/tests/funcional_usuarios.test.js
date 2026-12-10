const test = require('node:test');
const assert = require('node:assert/strict');
const http = require('node:http');
const express = require('express');
const mongoose = require('mongoose');
const bcrypt = require('bcryptjs');

const { UsuarioRepository } = require('../src/dominio/repositorio/UsuarioRepositorio');
const { router, config } = require('../src/negocios/UsuarioService');

config.jwtSecret = 'void_archives_ci_test_secret_2026';

// Almacén en memoria que emula el repositorio de MongoDB para pruebas funcionales deterministas
const storeUsuarios = new Map();

function instalarMockRepositorio() {
  storeUsuarios.clear();

  UsuarioRepository.buscarPorCorreo = async (correo) => {
    for (const u of storeUsuarios.values()) {
      if (u.correo === correo) return u;
    }
    return null;
  };

  UsuarioRepository.obtenerTodos = async () => Array.from(storeUsuarios.values());

  UsuarioRepository.obtenerPorId = async (id) => storeUsuarios.get(String(id)) || null;

  UsuarioRepository.obtenerPrimerAdminRaiz = async () => {
    for (const u of storeUsuarios.values()) {
      if (u.rol === 'administrador') return u;
    }
    return null;
  };

  UsuarioRepository.crear = async (datos) => {
    const _id = new mongoose.Types.ObjectId();
    const salt = await bcrypt.genSalt(8);
    const passwordHash = await bcrypt.hash(datos.password, salt);
    const doc = {
      _id,
      nombre: datos.nombre,
      correo: datos.correo,
      password: passwordHash,
      rol: datos.rol || 'lector',
      fechaRegistro: new Date()
    };
    storeUsuarios.set(String(_id), doc);
    return doc;
  };

  UsuarioRepository.actualizarRol = async (id, nuevoRol) => {
    const doc = storeUsuarios.get(String(id));
    if (!doc) return null;
    doc.rol = nuevoRol;
    return doc;
  };
}

test('Suite Funcional Usuarios: CU07, CU01, CU10 y CU13 (Seguridad JWT y RBAC)', async (t) => {
  instalarMockRepositorio();

  const app = express();
  app.use(express.json());
  app.use('/auth', router);

  const server = http.createServer(app);
  await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve));
  const port = server.address().port;
  const baseUrl = `http://127.0.0.1:${port}/auth`;

  t.after(() => server.close());

  // Sembrar Administrador Raíz inicial
  const adminRaiz = await UsuarioRepository.crear({
    nombre: 'Rey Pálido (Admin Raíz)',
    correo: 'admin@voidarchives.com',
    password: 'Password123!',
    rol: 'administrador'
  });

  // ── CU07: Registrar Cuenta Nueva ───────────────────────────────────────────
  const resRegistro = await fetch(`${baseUrl}/registro`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      nombre: 'Caballero Lector',
      correo: 'lector_nuevo@voidarchives.com',
      password: 'Password123!'
    })
  });
  assert.equal(resRegistro.status, 201, 'CU07: Debe crear cuenta nueva con HTTP 201');
  const bodyRegistro = await resRegistro.json();
  assert.equal(bodyRegistro.usuario.rol, 'lector', 'CU07: Rol inicial por defecto debe ser lector');
  assert.equal(bodyRegistro.usuario.password, undefined, 'Seguridad: No debe exponer hash de password');
  const lectorId = bodyRegistro.usuario.id;

  // CU07 EX01: Rechazo de correo duplicado
  const resDuplicado = await fetch(`${baseUrl}/registro`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      nombre: 'Duplicado',
      correo: 'lector_nuevo@voidarchives.com',
      password: 'Password123!'
    })
  });
  assert.equal(resDuplicado.status, 400, 'CU07: Correo duplicado debe responder HTTP 400 (UsuarioYaExisteException)');

  // ── CU01: Iniciar Sesión ───────────────────────────────────────────────────
  const resLoginAdmin = await fetch(`${baseUrl}/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ correo: 'admin@voidarchives.com', password: 'Password123!' })
  });
  assert.equal(resLoginAdmin.status, 200, 'CU01: Login válido debe responder HTTP 200');
  const authHeaderAdmin = resLoginAdmin.headers.get('authorization');
  assert.ok(authHeaderAdmin && authHeaderAdmin.startsWith('Bearer '), 'CU01: Debe emitir JWT en header Authorization');

  const resLoginLector = await fetch(`${baseUrl}/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ correo: 'lector_nuevo@voidarchives.com', password: 'Password123!' })
  });
  const authHeaderLector = resLoginLector.headers.get('authorization');

  // CU01 EX01: Credenciales inválidas
  const resLoginFallido = await fetch(`${baseUrl}/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ correo: 'admin@voidarchives.com', password: 'ClaveIncorrecta' })
  });
  assert.equal(resLoginFallido.status, 401, 'CU01: Contraseña inválida debe responder HTTP 401');

  // ── CU10: Cerrar Sesión / Rechazo sin Token o con Token inválido ───────────
  const resSinSesion = await fetch(`${baseUrl}/usuarios`);
  assert.equal(resSinSesion.status, 401, 'CU10: Petición tras cerrar sesión (sin JWT) debe ser rechazada con 401');

  const resTokenCorrupto = await fetch(`${baseUrl}/usuarios`, {
    headers: { Authorization: 'Bearer token.invalido.falso' }
  });
  assert.equal(resTokenCorrupto.status, 401, 'CU10: Token corrupto debe ser rechazado con 401');

  // ── CU13: Asignar Rol a Usuario (RBAC) ─────────────────────────────────────
  // Lector no puede listar ni cambiar roles (403 Forbidden)
  const resLectorProhibido = await fetch(`${baseUrl}/usuarios`, {
    headers: { Authorization: authHeaderLector }
  });
  assert.equal(resLectorProhibido.status, 403, 'CU13: Rol lector debe recibir 403 en gestión de usuarios');

  // Administrador lista cuentas y promueve lector a desarrollador
  const resListaUsuarios = await fetch(`${baseUrl}/usuarios`, {
    headers: { Authorization: authHeaderAdmin }
  });
  assert.equal(resListaUsuarios.status, 200, 'CU13: Administrador debe consultar catálogo de usuarios');
  const listaData = await resListaUsuarios.json();
  assert.equal(listaData.total, 2);

  const resCambioRol = await fetch(`${baseUrl}/usuarios/${lectorId}/rol`, {
    method: 'PUT',
    headers: {
      'Content-Type': 'application/json',
      Authorization: authHeaderAdmin
    },
    body: JSON.stringify({ rol: 'desarrollador' })
  });
  assert.equal(resCambioRol.status, 200, 'CU13: Cambio de rol válido debe responder HTTP 200');
  const cambioData = await resCambioRol.json();
  assert.equal(cambioData.usuario.rol, 'desarrollador');

  // Protección de inmutabilidad del Administrador Raíz
  const resDegradarRaiz = await fetch(`${baseUrl}/usuarios/${adminRaiz._id}/rol`, {
    method: 'PUT',
    headers: {
      'Content-Type': 'application/json',
      Authorization: authHeaderAdmin
    },
    body: JSON.stringify({ rol: 'lector' })
  });
  assert.equal(resDegradarRaiz.status, 403, 'CU13: No debe permitir degradar al Administrador Raíz');
});
