package com.voidarchives.negocio;

import com.voidarchives.model.AuthResponse;
import com.voidarchives.model.CambiarRolRequest;
import com.voidarchives.model.LoginRequest;
import com.voidarchives.model.RegistroRequest;
import com.voidarchives.model.UsuarioRolResponse;
import com.voidarchives.model.UsuariosListResponse;
import com.voidarchives.network.AuthClient;
import com.voidarchives.network.RetrofitClient;

import java.util.Locale;

import retrofit2.Call;

/**
 * Capa de Negocio (Cliente Móvil): Reglas de validación de identidad, credenciales,
 * registro de cuentas (CU07), autenticación JWT (CU01) y autorización por roles RBAC (CU13).
 */
public class AuthNegocio {

    public static String validarDatosLogin(String correo, String password) {
        if (correo == null || correo.trim().isEmpty() || password == null || password.isEmpty()) {
            return "Por favor, completa todos los campos del sello.";
        }
        if (!correo.contains("@") || !correo.contains(".")) {
            return "Ingresa un formato de correo electrónico válido.";
        }
        return null;
    }

    public static String validarDatosRegistro(String nombre, String correo, String password) {
        if (nombre == null || nombre.trim().isEmpty()
                || correo == null || correo.trim().isEmpty()
                || password == null || password.isEmpty()) {
            return "Todos los campos son obligatorios para forjar un nuevo sello.";
        }
        if (!correo.contains("@") || !correo.contains(".")) {
            return "Ingresa un correo electrónico válido.";
        }
        if (password.length() < 6) {
            return "La contraseña del sello debe tener al menos 6 caracteres.";
        }
        return null;
    }

    public static boolean esAdministrador(String rol) {
        return rol != null && "administrador".equals(rol.trim().toLowerCase(Locale.ROOT));
    }

    public static boolean esDesarrollador(String rol) {
        return rol != null && "desarrollador".equals(rol.trim().toLowerCase(Locale.ROOT));
    }

    public Call<AuthResponse> iniciarSesion(String correo, String password) {
        AuthClient client = RetrofitClient.getClient().create(AuthClient.class);
        return client.iniciarSesion(new LoginRequest(correo.trim(), password));
    }

    public Call<AuthResponse> registrarUsuario(String nombre, String correo, String password) {
        AuthClient client = RetrofitClient.getClient().create(AuthClient.class);
        return client.registrarUsuario(new RegistroRequest(nombre.trim(), correo.trim(), password));
    }

    public Call<UsuariosListResponse> obtenerCatalogoUsuarios(String bearerToken) {
        AuthClient client = RetrofitClient.getClient().create(AuthClient.class);
        return client.obtenerUsuarios(bearerToken);
    }

    public Call<UsuarioRolResponse> asignarRol(String bearerToken, String usuarioId, String nuevoRol) {
        AuthClient client = RetrofitClient.getClient().create(AuthClient.class);
        return client.asignarRolUsuario(bearerToken, usuarioId, new CambiarRolRequest(nuevoRol));
    }
}
