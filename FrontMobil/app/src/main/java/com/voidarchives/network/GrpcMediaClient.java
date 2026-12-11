package com.voidarchives.network;

import com.voidarchives.network.grpc.MediaGrpcContract;
import com.voidarchives.network.grpc.MediaGrpcContract.DescargaRequest;
import com.voidarchives.network.grpc.MediaGrpcContract.DescargaResponse;
import com.voidarchives.network.grpc.MediaGrpcContract.ImagenRequest;
import com.voidarchives.network.grpc.MediaGrpcContract.ImagenResponse;

import java.io.ByteArrayOutputStream;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

import io.grpc.CallOptions;
import io.grpc.ClientCall;
import io.grpc.ManagedChannel;
import io.grpc.okhttp.OkHttpChannelBuilder;
import io.grpc.stub.ClientCalls;
import io.grpc.stub.StreamObserver;

/**
 * Capa de Datos (RPC): Cliente gRPC nativo Android sobre HTTP/2 hacia el puerto 50051.
 * Ejecuta client-streaming (SubirImagen) y server-streaming (DescargarImagen) usando Protocol Buffers.
 */
public class GrpcMediaClient {

    private static final int CHUNK_SIZE_BYTES = 16 * 1024; // Bloques binarios de 16 KB

    public interface UploadCallback {
        void onSuccess(String urlImagenGuardada, int totalChunks, long latenciaMs);
        void onError(Throwable error);
    }

    public interface DownloadCallback {
        void onSuccess(byte[] bytesDescargados, int totalChunks, long latenciaMs);
        void onError(Throwable error);
    }

    private ManagedChannel crearCanal() {
        return OkHttpChannelBuilder
                .forAddress(RetrofitClient.getHostActivo(), RetrofitClient.getPuertoGrpcActivo())
                .usePlaintext()
                .build();
    }

    public void subirImagenStreaming(String idArticulo, String nombreArchivo, byte[] contenidoBinario, UploadCallback callback) {
        final long inicioMs = System.currentTimeMillis();
        final ManagedChannel channel = crearCanal();
        final int[] contadorChunks = {0};

        CallOptions callOptions = CallOptions.DEFAULT.withDeadlineAfter(12, TimeUnit.SECONDS);
        ClientCall<ImagenRequest, ImagenResponse> call =
                channel.newCall(MediaGrpcContract.METHOD_SUBIR_IMAGEN, callOptions);

        StreamObserver<ImagenResponse> responseObserver = new StreamObserver<ImagenResponse>() {
            @Override
            public void onNext(ImagenResponse response) {
                long latencia = System.currentTimeMillis() - inicioMs;
                if (response.isExito()) {
                    callback.onSuccess(response.getUrlImagen(), contadorChunks[0], latencia);
                } else {
                    callback.onError(new IllegalStateException("gRPC rechazó la carga: " + response.getMensaje()));
                }
            }

            @Override
            public void onError(Throwable t) {
                apagarCanal(channel);
                callback.onError(t);
            }

            @Override
            public void onCompleted() {
                apagarCanal(channel);
            }
        };

        StreamObserver<ImagenRequest> requestObserver =
                ClientCalls.asyncClientStreamingCall(call, responseObserver);

        try {
            int offset = 0;
            if (contenidoBinario == null || contenidoBinario.length == 0) {
                requestObserver.onNext(new ImagenRequest(idArticulo, new byte[0], nombreArchivo));
                contadorChunks[0] = 1;
            } else {
                while (offset < contenidoBinario.length) {
                    int end = Math.min(offset + CHUNK_SIZE_BYTES, contenidoBinario.length);
                    byte[] slice = Arrays.copyOfRange(contenidoBinario, offset, end);
                    requestObserver.onNext(new ImagenRequest(idArticulo, slice, nombreArchivo));
                    contadorChunks[0]++;
                    offset = end;
                }
            }
            requestObserver.onCompleted();
        } catch (Exception ex) {
            requestObserver.onError(ex);
            apagarCanal(channel);
        }
    }

    public void descargarImagenStreaming(String nombreArchivo, DownloadCallback callback) {
        final long inicioMs = System.currentTimeMillis();
        final ManagedChannel channel = crearCanal();
        final ByteArrayOutputStream acumulador = new ByteArrayOutputStream();
        final int[] contadorChunks = {0};

        CallOptions callOptions = CallOptions.DEFAULT.withDeadlineAfter(12, TimeUnit.SECONDS);
        ClientCall<DescargaRequest, DescargaResponse> call =
                channel.newCall(MediaGrpcContract.METHOD_DESCARGAR_IMAGEN, callOptions);

        ClientCalls.asyncServerStreamingCall(
                call,
                new DescargaRequest(nombreArchivo),
                new StreamObserver<DescargaResponse>() {
                    @Override
                    public void onNext(DescargaResponse response) {
                        try {
                            acumulador.write(response.getChunk());
                            contadorChunks[0]++;
                        } catch (Exception ignored) {
                        }
                    }

                    @Override
                    public void onError(Throwable t) {
                        apagarCanal(channel);
                        callback.onError(t);
                    }

                    @Override
                    public void onCompleted() {
                        long latencia = System.currentTimeMillis() - inicioMs;
                        apagarCanal(channel);
                        callback.onSuccess(acumulador.toByteArray(), contadorChunks[0], latencia);
                    }
                }
        );
    }

    private void apagarCanal(ManagedChannel channel) {
        if (channel != null && !channel.isShutdown()) {
            channel.shutdown();
        }
    }
}
