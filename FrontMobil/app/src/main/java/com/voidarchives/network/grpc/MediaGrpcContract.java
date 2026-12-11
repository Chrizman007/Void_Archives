package com.voidarchives.network.grpc;

import com.google.protobuf.CodedInputStream;
import com.google.protobuf.CodedOutputStream;
import com.google.protobuf.WireFormat;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

import io.grpc.MethodDescriptor;

/**
 * Contrato binario Protocol Buffers v3 para el servicio gRPC media.MediaService (proto/media.proto).
 * Serializa y deserializa con compatibilidad binaria exacta hacia @grpc/grpc-js en Node.js (:50051).
 */
public final class MediaGrpcContract {

    public static final String SERVICE_NAME = "media.MediaService";

    private MediaGrpcContract() {
    }

    public static final class ImagenRequest {
        private final String articuloId;
        private final byte[] chunk;
        private final String nombreArchivo;

        public ImagenRequest(String articuloId, byte[] chunk, String nombreArchivo) {
            this.articuloId = articuloId != null ? articuloId : "";
            this.chunk = chunk != null ? chunk : new byte[0];
            this.nombreArchivo = nombreArchivo != null ? nombreArchivo : "";
        }

        public String getArticuloId() {
            return articuloId;
        }

        public byte[] getChunk() {
            return chunk;
        }

        public String getNombreArchivo() {
            return nombreArchivo;
        }

        public byte[] toByteArray() throws IOException {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            CodedOutputStream cos = CodedOutputStream.newInstance(baos);
            if (!articuloId.isEmpty()) {
                cos.writeString(1, articuloId);
            }
            if (chunk.length > 0) {
                cos.writeByteArray(2, chunk);
            }
            if (!nombreArchivo.isEmpty()) {
                cos.writeString(3, nombreArchivo);
            }
            cos.flush();
            return baos.toByteArray();
        }

        public static ImagenRequest parseFrom(InputStream is) throws IOException {
            CodedInputStream cis = CodedInputStream.newInstance(is);
            String articuloId = "";
            byte[] chunk = new byte[0];
            String nombreArchivo = "";
            int tag;
            while ((tag = cis.readTag()) != 0) {
                int field = WireFormat.getTagFieldNumber(tag);
                if (field == 1) {
                    articuloId = cis.readStringRequireUtf8();
                } else if (field == 2) {
                    chunk = cis.readByteArray();
                } else if (field == 3) {
                    nombreArchivo = cis.readStringRequireUtf8();
                } else {
                    cis.skipField(tag);
                }
            }
            return new ImagenRequest(articuloId, chunk, nombreArchivo);
        }
    }

    public static final class ImagenResponse {
        private final boolean exito;
        private final String mensaje;
        private final String urlImagen;

        public ImagenResponse(boolean exito, String mensaje, String urlImagen) {
            this.exito = exito;
            this.mensaje = mensaje != null ? mensaje : "";
            this.urlImagen = urlImagen != null ? urlImagen : "";
        }

        public boolean isExito() {
            return exito;
        }

        public String getMensaje() {
            return mensaje;
        }

        public String getUrlImagen() {
            return urlImagen;
        }

        public byte[] toByteArray() throws IOException {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            CodedOutputStream cos = CodedOutputStream.newInstance(baos);
            if (exito) {
                cos.writeBool(1, true);
            }
            if (!mensaje.isEmpty()) {
                cos.writeString(2, mensaje);
            }
            if (!urlImagen.isEmpty()) {
                cos.writeString(3, urlImagen);
            }
            cos.flush();
            return baos.toByteArray();
        }

        public static ImagenResponse parseFrom(InputStream is) throws IOException {
            CodedInputStream cis = CodedInputStream.newInstance(is);
            boolean exito = false;
            String mensaje = "";
            String urlImagen = "";
            int tag;
            while ((tag = cis.readTag()) != 0) {
                int field = WireFormat.getTagFieldNumber(tag);
                if (field == 1) {
                    exito = cis.readBool();
                } else if (field == 2) {
                    mensaje = cis.readStringRequireUtf8();
                } else if (field == 3) {
                    urlImagen = cis.readStringRequireUtf8();
                } else {
                    cis.skipField(tag);
                }
            }
            return new ImagenResponse(exito, mensaje, urlImagen);
        }
    }

    public static final class DescargaRequest {
        private final String nombreArchivo;

        public DescargaRequest(String nombreArchivo) {
            this.nombreArchivo = nombreArchivo != null ? nombreArchivo : "";
        }

        public String getNombreArchivo() {
            return nombreArchivo;
        }

        public byte[] toByteArray() throws IOException {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            CodedOutputStream cos = CodedOutputStream.newInstance(baos);
            if (!nombreArchivo.isEmpty()) {
                cos.writeString(1, nombreArchivo);
            }
            cos.flush();
            return baos.toByteArray();
        }

        public static DescargaRequest parseFrom(InputStream is) throws IOException {
            CodedInputStream cis = CodedInputStream.newInstance(is);
            String nombre = "";
            int tag;
            while ((tag = cis.readTag()) != 0) {
                if (WireFormat.getTagFieldNumber(tag) == 1) {
                    nombre = cis.readStringRequireUtf8();
                } else {
                    cis.skipField(tag);
                }
            }
            return new DescargaRequest(nombre);
        }
    }

    public static final class DescargaResponse {
        private final byte[] chunk;

        public DescargaResponse(byte[] chunk) {
            this.chunk = chunk != null ? chunk : new byte[0];
        }

        public byte[] getChunk() {
            return chunk;
        }

        public byte[] toByteArray() throws IOException {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            CodedOutputStream cos = CodedOutputStream.newInstance(baos);
            if (chunk.length > 0) {
                cos.writeByteArray(1, chunk);
            }
            cos.flush();
            return baos.toByteArray();
        }

        public static DescargaResponse parseFrom(InputStream is) throws IOException {
            CodedInputStream cis = CodedInputStream.newInstance(is);
            byte[] chunk = new byte[0];
            int tag;
            while ((tag = cis.readTag()) != 0) {
                if (WireFormat.getTagFieldNumber(tag) == 1) {
                    chunk = cis.readByteArray();
                } else {
                    cis.skipField(tag);
                }
            }
            return new DescargaResponse(chunk);
        }
    }

    public static final MethodDescriptor<ImagenRequest, ImagenResponse> METHOD_SUBIR_IMAGEN =
            MethodDescriptor.<ImagenRequest, ImagenResponse>newBuilder()
                    .setType(MethodDescriptor.MethodType.CLIENT_STREAMING)
                    .setFullMethodName(MethodDescriptor.generateFullMethodName(SERVICE_NAME, "SubirImagen"))
                    .setRequestMarshaller(new MethodDescriptor.Marshaller<ImagenRequest>() {
                        @Override
                        public InputStream stream(ImagenRequest value) {
                            try {
                                return new ByteArrayInputStream(value.toByteArray());
                            } catch (IOException e) {
                                throw new RuntimeException(e);
                            }
                        }

                        @Override
                        public ImagenRequest parse(InputStream stream) {
                            try {
                                return ImagenRequest.parseFrom(stream);
                            } catch (IOException e) {
                                throw new RuntimeException(e);
                            }
                        }
                    })
                    .setResponseMarshaller(new MethodDescriptor.Marshaller<ImagenResponse>() {
                        @Override
                        public InputStream stream(ImagenResponse value) {
                            try {
                                return new ByteArrayInputStream(value.toByteArray());
                            } catch (IOException e) {
                                throw new RuntimeException(e);
                            }
                        }

                        @Override
                        public ImagenResponse parse(InputStream stream) {
                            try {
                                return ImagenResponse.parseFrom(stream);
                            } catch (IOException e) {
                                throw new RuntimeException(e);
                            }
                        }
                    })
                    .build();

    public static final MethodDescriptor<DescargaRequest, DescargaResponse> METHOD_DESCARGAR_IMAGEN =
            MethodDescriptor.<DescargaRequest, DescargaResponse>newBuilder()
                    .setType(MethodDescriptor.MethodType.SERVER_STREAMING)
                    .setFullMethodName(MethodDescriptor.generateFullMethodName(SERVICE_NAME, "DescargarImagen"))
                    .setRequestMarshaller(new MethodDescriptor.Marshaller<DescargaRequest>() {
                        @Override
                        public InputStream stream(DescargaRequest value) {
                            try {
                                return new ByteArrayInputStream(value.toByteArray());
                            } catch (IOException e) {
                                throw new RuntimeException(e);
                            }
                        }

                        @Override
                        public DescargaRequest parse(InputStream stream) {
                            try {
                                return DescargaRequest.parseFrom(stream);
                            } catch (IOException e) {
                                throw new RuntimeException(e);
                            }
                        }
                    })
                    .setResponseMarshaller(new MethodDescriptor.Marshaller<DescargaResponse>() {
                        @Override
                        public InputStream stream(DescargaResponse value) {
                            try {
                                return new ByteArrayInputStream(value.toByteArray());
                            } catch (IOException e) {
                                throw new RuntimeException(e);
                            }
                        }

                        @Override
                        public DescargaResponse parse(InputStream stream) {
                            try {
                                return DescargaResponse.parseFrom(stream);
                            } catch (IOException e) {
                                throw new RuntimeException(e);
                            }
                        }
                    })
                    .build();
}
