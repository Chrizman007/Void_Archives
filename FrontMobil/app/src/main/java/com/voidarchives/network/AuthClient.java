package com.voidarchives.network;

import com.voidarchives.model.AuthResponse;
import com.voidarchives.model.CambiarRolRequest;
import com.voidarchives.model.LoginRequest;
import com.voidarchives.model.RegistroRequest;
import com.voidarchives.model.UsuarioRolResponse;
import com.voidarchives.model.UsuariosListResponse;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;

public interface AuthClient {

    @POST("auth/login")
    Call<AuthResponse> iniciarSesion(@Body LoginRequest loginRequest);

    @POST("auth/registro")
    Call<AuthResponse> registrarUsuario(@Body RegistroRequest registroRequest);

    @GET("auth/usuarios")
    Call<UsuariosListResponse> obtenerUsuarios(
            @Header("Authorization") String bearerToken
    );

    @PUT("auth/usuarios/{id}/rol")
    Call<UsuarioRolResponse> asignarRolUsuario(
            @Header("Authorization") String bearerToken,
            @Path("id") String idUsuario,
            @Body CambiarRolRequest request
    );
}
