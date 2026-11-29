const { Usuario } = require('../schemas/UsuarioSchema');

const UsuarioRepository = {
  buscarPorCorreo: async (correo) => {
    return await Usuario.findOne({ correo });
  },

  obtenerTodos: async () => {
    return await Usuario.find().sort({ fechaRegistro: 1 });
  },

  obtenerPorId: async (id) => {
    return await Usuario.findById(id);
  },

  obtenerPrimerAdminRaiz: async () => {
    return await Usuario.findOne({ rol: 'administrador' }).sort({ fechaRegistro: 1 });
  },

  crear: async (datosUsuario) => {
    const nuevoUsuario = new Usuario(datosUsuario);
    return await nuevoUsuario.save();
  },

  actualizarRol: async (id, nuevoRol) => {
    return await Usuario.findByIdAndUpdate(
      id,
      { rol: nuevoRol },
      { new: true, runValidators: true }
    );
  }
};

module.exports = {
  UsuarioRepository
};
