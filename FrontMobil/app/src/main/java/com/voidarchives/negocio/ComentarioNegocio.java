package com.voidarchives.negocio;

import com.voidarchives.model.ComentarioRequest;
import com.voidarchives.model.ComentarioResponse;
import com.voidarchives.model.ComentariosListResponse;
import com.voidarchives.network.ComentarioClient;
import com.voidarchives.network.RetrofitClient;

import retrofit2.Call;

/**
 * Capa de Negocio (Cliente Móvil): Reglas de validación para publicación de comentarios (CU11)
 * y moderación administrativa (CU12).
 */
public class ComentarioNegocio {

    public static final int MAX_CARACTERES_COMENTARIO = 512;

    public static String validarContenidoComentario(String contenido) {
        if (contenido == null || contenido.trim().isEmpty()) {
            return "Escribe un comentario antes de inscribirlo en la crónica.";
        }
        if (contenido.trim().length() > MAX_CARACTERES_COMENTARIO) {
            return "El comentario excede el límite permitido de 512 caracteres.";
        }
        return null;
    }

    public Call<ComentariosListResponse> listarComentarios(String articuloId) {
        ComentarioClient client = RetrofitClient.getClient().create(ComentarioClient.class);
        return client.obtenerComentarios(articuloId, 100, 0);
    }

    public Call<ComentarioResponse> publicarComentario(String bearerToken, String articuloId, String contenido) {
        ComentarioClient client = RetrofitClient.getClient().create(ComentarioClient.class);
        return client.crearComentario(bearerToken, articuloId, new ComentarioRequest(contenido.trim()));
    }

    public Call<Void> moderarComentario(String bearerToken, String comentarioId) {
        ComentarioClient client = RetrofitClient.getClient().create(ComentarioClient.class);
        return client.eliminarComentario(bearerToken, comentarioId);
    }
}
