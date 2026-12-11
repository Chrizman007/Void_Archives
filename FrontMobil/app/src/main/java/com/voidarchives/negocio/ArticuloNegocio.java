package com.voidarchives.negocio;

import android.util.Base64;

import androidx.annotation.NonNull;

import com.voidarchives.model.ArticuloDTO;
import com.voidarchives.model.ArticuloRequest;
import com.voidarchives.model.ArticuloResponse;
import com.voidarchives.model.ArticulosListResponse;
import com.voidarchives.model.ImagenUploadRequest;
import com.voidarchives.network.ArticuloClient;
import com.voidarchives.network.GrpcMediaClient;
import com.voidarchives.network.RetrofitClient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Capa de Negocio (Cliente Móvil): Reglas de negocio para gestión de crónicas (CU02-CU04, CU14),
 * búsqueda y clasificación (CU08), estadísticas (CU09) y transmisión híbrida multimedia
 * priorizando streaming binario gRPC (:50051) con respaldo REST (:3000) (CU05).
 */
public class ArticuloNegocio {

    public interface CargaMultimediaListener {
        void onExito(String protocoloUtilizado, String detalle);
        void onFallo(String mensajeError);
    }

    public static String validarCamposArticulo(String titulo, String descripcion, String contenido) {
        if (titulo == null || titulo.trim().isEmpty()
                || descripcion == null || descripcion.trim().isEmpty()
                || contenido == null || contenido.trim().isEmpty()) {
            return "Por favor, completa título, descripción breve y contenido de la crónica.";
        }
        return null;
    }

    public static List<ArticuloDTO> filtrarYOrdenarPublicados(
            List<ArticuloDTO> catalogoCompleto,
            String categoriaSeleccionada,
            String terminoBusqueda
    ) {
        List<ArticuloDTO> resultado = new ArrayList<>();
        if (catalogoCompleto == null) {
            return resultado;
        }

        String termino = terminoBusqueda != null ? terminoBusqueda.trim().toLowerCase(Locale.ROOT) : "";
        String categoria = categoriaSeleccionada != null ? categoriaSeleccionada : "TODOS";

        for (ArticuloDTO art : catalogoCompleto) {
            if (!"Publicado".equalsIgnoreCase(art.getEstado())) {
                continue;
            }

            if (!"TODOS".equals(categoria)
                    && !"DESTACADOS".equals(categoria)
                    && !"RECIENTES".equals(categoria)) {
                if (art.getCategoria() == null || !art.getCategoria().equalsIgnoreCase(categoria)) {
                    continue;
                }
            }

            if (!termino.isEmpty()) {
                String titulo = art.getTitulo() != null ? art.getTitulo().toLowerCase(Locale.ROOT) : "";
                String desc = art.getDescripcion() != null ? art.getDescripcion().toLowerCase(Locale.ROOT) : "";
                String cat = art.getCategoria() != null ? art.getCategoria().toLowerCase(Locale.ROOT) : "";
                if (!titulo.contains(termino) && !desc.contains(termino) && !cat.contains(termino)) {
                    continue;
                }
            }

            resultado.add(art);
        }

        if ("DESTACADOS".equals(categoria)) {
            Collections.sort(resultado, (a, b) -> Integer.compare(b.getVistas(), a.getVistas()));
        } else if ("RECIENTES".equals(categoria)) {
            Collections.sort(resultado, (a, b) -> {
                if (a.getFechaCreacion() == null || b.getFechaCreacion() == null) return 0;
                return b.getFechaCreacion().compareTo(a.getFechaCreacion());
            });
        }

        return resultado;
    }

    public Call<ArticulosListResponse> obtenerCatalogo() {
        ArticuloClient client = RetrofitClient.getClient().create(ArticuloClient.class);
        return client.obtenerArticulos();
    }

    public Call<ArticuloResponse> guardarArticulo(
            String bearerToken,
            String idExistente,
            ArticuloRequest request
    ) {
        ArticuloClient client = RetrofitClient.getClient().create(ArticuloClient.class);
        if (idExistente != null && !idExistente.trim().isEmpty()) {
            return client.actualizarArticulo(bearerToken, idExistente, request);
        }
        return client.crearArticulo(bearerToken, request);
    }

    /**
     * Transmite la imagen utilizando primero Streaming Binario gRPC (HTTP/2, puerto 50051).
     * Si el canal RPC se encuentra restringido (p. ej. túnel USB solo en 3000), conmuta a REST.
     */
    public void subirImagenPriorizandoGrpc(
            String bearerToken,
            String idArticulo,
            String nombreArchivo,
            byte[] bytesImagen,
            CargaMultimediaListener listener
    ) {
        GrpcMediaClient grpcClient = new GrpcMediaClient();
        grpcClient.subirImagenStreaming(idArticulo, nombreArchivo, bytesImagen, new GrpcMediaClient.UploadCallback() {
            @Override
            public void onSuccess(String urlImagenGuardada, int totalChunks, long latenciaMs) {
                listener.onExito("gRPC (:50051)", totalChunks + " bloques binarios en " + latenciaMs + " ms");
            }

            @Override
            public void onError(Throwable errorGrpc) {
                // Conmutación transparente a REST si el puerto 50051 no está enrutado localmente
                String base64 = Base64.encodeToString(bytesImagen, Base64.NO_WRAP);
                ArticuloClient restClient = RetrofitClient.getClient().create(ArticuloClient.class);
                restClient.subirImagenArticulo(bearerToken, idArticulo, new ImagenUploadRequest(nombreArchivo, base64))
                        .enqueue(new Callback<ArticuloResponse>() {
                            @Override
                            public void onResponse(@NonNull Call<ArticuloResponse> call, @NonNull Response<ArticuloResponse> response) {
                                if (response.isSuccessful()) {
                                    listener.onExito("REST (:3000)", "Respaldo Base64 completado");
                                } else {
                                    listener.onFallo("Fallo al subir imagen (" + response.code() + ")");
                                }
                            }

                            @Override
                            public void onFailure(@NonNull Call<ArticuloResponse> call, @NonNull Throwable t) {
                                listener.onFallo("Fallo de red multimedia: " + t.getMessage());
                            }
                        });
            }
        });
    }
}
