package com.voidarchives;

import com.voidarchives.network.RetrofitClient;

import org.junit.After;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Pruebas unitarias locales ejecutadas en el pipeline CI/CD (GitHub Actions).
 */
public class ExampleUnitTest {

    @After
    public void resetConfig() {
        RetrofitClient.restaurarModoAutomatico();
    }

    @Test
    public void gatewayBaseUrl_apuntaAPuerto3000() {
        assertNotNull(RetrofitClient.BASE_URL);
        assertTrue(RetrofitClient.BASE_URL.startsWith("http://"));
        assertTrue(RetrofitClient.BASE_URL.endsWith(":3000/"));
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
    public void getImagenUrl_manejaImagenesNulasYPorDefecto() {
        assertNull(RetrofitClient.getImagenUrl(null));
        assertNull(RetrofitClient.getImagenUrl("   "));
        assertNull(RetrofitClient.getImagenUrl("default.png"));
    }

    @Test
    public void getImagenUrl_construyeRutaPublicaCorrecta() {
        String urlRelativa = RetrofitClient.getImagenUrl("caballero.png");
        assertNotNull(urlRelativa);
        assertTrue(urlRelativa.endsWith(":3000/articulos/public/imagenes/caballero.png"));

        String urlExterna = "https://cdn.voidarchives.com/hornet.jpg";
        assertEquals(urlExterna, RetrofitClient.getImagenUrl(urlExterna));
    }

    @Test
    public void getVideoUrl_construyeRutaDeVideoMp4Correcta() {
        assertNull(RetrofitClient.getVideoUrl(null));
        assertNull(RetrofitClient.getVideoUrl(""));

        String urlVideo = RetrofitClient.getVideoUrl("/demo_combate.mp4");
        assertNotNull(urlVideo);
        assertTrue(urlVideo.endsWith(":3000/articulos/public/videos/demo_combate.mp4"));
    }
}
