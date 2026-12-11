package com.voidarchives;

import com.voidarchives.model.ArticuloDTO;
import com.voidarchives.negocio.ArticuloNegocio;
import com.voidarchives.negocio.AuthNegocio;
import com.voidarchives.negocio.ComentarioNegocio;
import com.voidarchives.network.RetrofitClient;
import com.voidarchives.network.grpc.MediaGrpcContract;

import org.junit.After;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

/**
 * Pruebas unitarias JUnit del Cliente Móvil Android (3 Capas + REST + gRPC Protobuf + Configuración Dinámica).
 */
public class ExampleUnitTest {

    @After
    public void resetConfig() {
        RetrofitClient.restaurarModoAutomatico();
    }

    @Test
    public void gatewayBaseUrl_apuntaAPuerto3000YPuertoGrpc50051() {
        assertNotNull(RetrofitClient.BASE_URL);
        assertTrue(RetrofitClient.BASE_URL.startsWith("http://"));
        assertTrue(RetrofitClient.BASE_URL.endsWith(":3000/"));
        assertEquals(50051, RetrofitClient.getPuertoGrpcActivo());
    }

    @Test
    public void configuracionDinamicaSinRecompilar_cambiaHostYPuertoEnCaliente() {
        RetrofitClient.configurarServidorManual("http://192.168.1.200:4000/api", 4500);
        assertTrue(RetrofitClient.esModoManualActivo());
        assertEquals("192.168.1.200", RetrofitClient.getHostActivo());
        assertEquals(4500, RetrofitClient.getPuertoActivo());
        assertEquals("http://192.168.1.200:4500/", RetrofitClient.getBaseUrlActiva());
        assertEquals(
                "http://192.168.1.200:4500/articulos/public/imagenes/hornet.png",
                RetrofitClient.getImagenUrl("hornet.png")
        );

        RetrofitClient.restaurarModoAutomatico();
        assertFalse(RetrofitClient.esModoManualActivo());
        assertEquals(RetrofitClient.DEFAULT_HOST_AWS, RetrofitClient.getHostActivo());
        assertEquals(RetrofitClient.DEFAULT_PORT_GATEWAY, RetrofitClient.getPuertoActivo());
    }

    @Test
    public void capaNegocio_validaReglasDeAutenticacionArticulosYComentarios() {
        assertNotNull(AuthNegocio.validarDatosLogin("", "123"));
        assertNotNull(AuthNegocio.validarDatosLogin("correo_invalido", "123456"));
        assertNull(AuthNegocio.validarDatosLogin("admin@voidarchives.com", "Password123!"));
        assertTrue(AuthNegocio.esAdministrador("ADMINISTRADOR"));
        assertTrue(AuthNegocio.esDesarrollador("desarrollador"));

        assertNotNull(ArticuloNegocio.validarCamposArticulo("", "desc", "cont"));
        assertNull(ArticuloNegocio.validarCamposArticulo("Caballero", "Vasija", "Crónica"));

        assertNotNull(ComentarioNegocio.validarContenidoComentario("   "));
        assertNull(ComentarioNegocio.validarContenidoComentario("Comentario válido en Hallownest"));

        ArticuloDTO pub = new ArticuloDTO();
        pub.setTitulo("Hornet");
        pub.setCategoria("Personajes");
        pub.setEstado("Publicado");
        pub.setVistas(15);

        ArticuloDTO arch = new ArticuloDTO();
        arch.setTitulo("Secreto Archivado");
        arch.setCategoria("Lore");
        arch.setEstado("Archivado");

        List<ArticuloDTO> filtrados = ArticuloNegocio.filtrarYOrdenarPublicados(
                Arrays.asList(pub, arch),
                "Personajes",
                "horn"
        );
        assertEquals(1, filtrados.size());
        assertEquals("Hornet", filtrados.get(0).getTitulo());
    }

    @Test
    public void contratoProtobufGrpc_serializaYDeserializaMensajesBinariosExactos() throws Exception {
        byte[] rawBytes = "CHUNK_BINARIO_GRPC".getBytes(StandardCharsets.UTF_8);
        MediaGrpcContract.ImagenRequest req = new MediaGrpcContract.ImagenRequest("6b0bbc93c40689f3b1256197", rawBytes, "reliquia.png");
        byte[] wire = req.toByteArray();
        MediaGrpcContract.ImagenRequest parsed = MediaGrpcContract.ImagenRequest.parseFrom(new ByteArrayInputStream(wire));

        assertEquals("6b0bbc93c40689f3b1256197", parsed.getArticuloId());
        assertEquals("reliquia.png", parsed.getNombreArchivo());
        assertArrayEquals(rawBytes, parsed.getChunk());

        MediaGrpcContract.ImagenResponse resp = new MediaGrpcContract.ImagenResponse(true, "Archivo guardado.", "reliquia.png");
        MediaGrpcContract.ImagenResponse parsedResp = MediaGrpcContract.ImagenResponse.parseFrom(
                new ByteArrayInputStream(resp.toByteArray())
        );
        assertTrue(parsedResp.isExito());
        assertEquals("reliquia.png", parsedResp.getUrlImagen());
    }

    @Test
    public void getImagenYVideoUrl_construyeRutasMultimediaCorrectas() {
        assertNull(RetrofitClient.getImagenUrl(null));
        assertNull(RetrofitClient.getImagenUrl("default.png"));
        assertTrue(RetrofitClient.getImagenUrl("caballero.png").endsWith(":3000/articulos/public/imagenes/caballero.png"));
        assertTrue(RetrofitClient.getVideoUrl("/demo_combate.mp4").endsWith(":3000/articulos/public/videos/demo_combate.mp4"));
    }
}
