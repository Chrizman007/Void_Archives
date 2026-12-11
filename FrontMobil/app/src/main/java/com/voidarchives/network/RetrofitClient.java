package com.voidarchives.network;

import android.os.Build;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.voidarchives.exception.ErrorConsumoAPIException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.Socket;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import okhttp3.HttpUrl;
import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class RetrofitClient {

    public static final int DEFAULT_PORT_GATEWAY = 3000;
    public static final int DEFAULT_PORT_GRPC = 50051;
    public static final String DEFAULT_HOST_AWS = "18.191.176.179";

    // Respaldos locales para failover automático (Alternativa de conectividad)
    private static final String HOST_WIFI_ACTUAL = "192.168.1.130";
    private static final String HOST_HOTSPOT = "192.168.137.1";
    private static final String HOST_WIFI_ALT = "192.168.1.51";
    public static final String HOST_USB = "127.0.0.1";

    private static final String IP_AWS_PRINCIPAL = "http://" + DEFAULT_HOST_AWS + ":" + DEFAULT_PORT_GATEWAY + "/";

    public static final String BASE_URL = IP_AWS_PRINCIPAL;

    // Configuración dinámica modificable en tiempo de ejecución sin recompilación
    private static volatile boolean modoManualActivo = false;
    private static volatile String hostManual = DEFAULT_HOST_AWS;
    private static volatile int puertoManual = DEFAULT_PORT_GATEWAY;

    private static volatile String hostActivo = DEFAULT_HOST_AWS;
    private static volatile int puertoActivo = DEFAULT_PORT_GATEWAY;
    private static volatile boolean hostConfirmado = false;
    private static volatile long ultimaRevisionAwsMs = 0L;
    private static final long INTERVALO_REVISION_AWS_MS = 180_000L; // 3 minutos

    private static Retrofit retrofit = null;
    private static OkHttpClient okHttpClientInstance = null;

    /**
     * Aplica en caliente un servidor personalizado (IP/Dominio y Puerto) sin necesidad de recompilar el APK.
     */
    public static synchronized void configurarServidorManual(String nuevoHost, int nuevoPuerto) {
        if (nuevoHost == null || nuevoHost.trim().isEmpty()) {
            return;
        }
        String limpio = limpiarHost(nuevoHost);
        int puertoValido = (nuevoPuerto > 0 && nuevoPuerto <= 65535) ? nuevoPuerto : DEFAULT_PORT_GATEWAY;
        modoManualActivo = true;
        hostManual = limpio;
        puertoManual = puertoValido;
        hostActivo = limpio;
        puertoActivo = puertoValido;
        hostConfirmado = true;
    }

    /**
     * Restaura el modo automático (Prioridad AWS EC2 con failover inteligente a servidor local).
     */
    public static synchronized void restaurarModoAutomatico() {
        modoManualActivo = false;
        hostActivo = DEFAULT_HOST_AWS;
        puertoActivo = DEFAULT_PORT_GATEWAY;
        hostConfirmado = false;
        ultimaRevisionAwsMs = 0L;
    }

    public static String limpiarHost(String entrada) {
        if (entrada == null) {
            return DEFAULT_HOST_AWS;
        }
        String h = entrada.trim();
        if (h.startsWith("http://")) {
            h = h.substring(7);
        } else if (h.startsWith("https://")) {
            h = h.substring(8);
        }
        int slashIdx = h.indexOf('/');
        if (slashIdx >= 0) {
            h = h.substring(0, slashIdx);
        }
        int colonIdx = h.indexOf(':');
        if (colonIdx >= 0) {
            h = h.substring(0, colonIdx);
        }
        return h.trim().isEmpty() ? DEFAULT_HOST_AWS : h.trim();
    }

    public static boolean esModoManualActivo() {
        return modoManualActivo;
    }

    public static String getHostActivo() {
        return hostActivo;
    }

    public static int getPuertoActivo() {
        return puertoActivo;
    }

    public static int getPuertoGrpcActivo() {
        return DEFAULT_PORT_GRPC;
    }

    private static boolean esEmulador() {
        return Build.FINGERPRINT != null && (Build.FINGERPRINT.startsWith("generic")
                || Build.FINGERPRINT.startsWith("unknown")
                || (Build.MODEL != null && (Build.MODEL.contains("google_sdk")
                || Build.MODEL.contains("Emulator")
                || Build.MODEL.contains("Android SDK built for x86")
                || Build.MODEL.contains("sdk_gphone")))
                || (Build.MANUFACTURER != null && Build.MANUFACTURER.contains("Genymotion"))
                || (Build.BRAND != null && Build.DEVICE != null
                && Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic"))
                || "google_sdk".equals(Build.PRODUCT)
                || (Build.PRODUCT != null && Build.PRODUCT.contains("sdk")));
    }

    /**
     * Verifica rápidamente si un host y puerto tienen activo el API Gateway de Void Archives.
     */
    public static boolean verificarGatewayDisponible(String host, int puerto, int timeoutMs) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, puerto), timeoutMs);
        } catch (IOException e) {
            return false;
        }

        HttpURLConnection conn = null;
        try {
            URL url = new URL("http://" + host + ":" + puerto + "/health");
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(timeoutMs);
            conn.setReadTimeout(timeoutMs);
            if (conn.getResponseCode() == 200) {
                try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) {
                        sb.append(line);
                    }
                    return sb.toString().contains("Void Archives") || sb.toString().contains("\"ok\"");
                }
            }
        } catch (IOException ignored) {
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
        return false;
    }

    private static String descubrirServidorEnSubredLocal() {
        List<String> prefijosSubred = new ArrayList<>();
        List<String> ipsPropias = new ArrayList<>();

        try {
            for (NetworkInterface nif : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!nif.isUp() || nif.isLoopback()) continue;
                for (InetAddress addr : Collections.list(nif.getInetAddresses())) {
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                        String ip = addr.getHostAddress();
                        if (ip != null && (ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172."))) {
                            ipsPropias.add(ip);
                            int ultimoPunto = ip.lastIndexOf('.');
                            if (ultimoPunto > 0) {
                                String prefijo = ip.substring(0, ultimoPunto + 1);
                                if (!prefijosSubred.contains(prefijo)) {
                                    prefijosSubred.add(prefijo);
                                }
                            }
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }

        if (prefijosSubred.isEmpty()) {
            return null;
        }

        AtomicReference<String> encontrado = new AtomicReference<>(null);
        ExecutorService pool = Executors.newFixedThreadPool(36);
        List<Callable<Void>> tareas = new ArrayList<>();

        for (String prefijo : prefijosSubred) {
            for (int i = 1; i <= 254; i++) {
                final String ipCandidata = prefijo + i;
                if (ipsPropias.contains(ipCandidata)) continue;
                tareas.add(() -> {
                    if (encontrado.get() == null && verificarGatewayDisponible(ipCandidata, DEFAULT_PORT_GATEWAY, 350)) {
                        encontrado.compareAndSet(null, ipCandidata);
                    }
                    return null;
                });
            }
        }

        try {
            List<Future<Void>> futuros = pool.invokeAll(tareas, 2500, TimeUnit.MILLISECONDS);
            for (Future<Void> f : futuros) {
                if (!f.isDone()) f.cancel(true);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            pool.shutdownNow();
        }

        return encontrado.get();
    }

    private static synchronized String resolverHostOptimo(boolean forzarBusqueda) {
        if (modoManualActivo) {
            hostActivo = hostManual;
            puertoActivo = puertoManual;
            return hostActivo;
        }

        puertoActivo = DEFAULT_PORT_GATEWAY;
        long ahora = System.currentTimeMillis();

        if (!forzarBusqueda && hostConfirmado) {
            if (!DEFAULT_HOST_AWS.equals(hostActivo) && (ahora - ultimaRevisionAwsMs > INTERVALO_REVISION_AWS_MS)) {
                ultimaRevisionAwsMs = ahora;
                if (verificarGatewayDisponible(DEFAULT_HOST_AWS, DEFAULT_PORT_GATEWAY, 1200)) {
                    hostActivo = DEFAULT_HOST_AWS;
                }
            }
            return hostActivo;
        }

        ultimaRevisionAwsMs = ahora;

        // 1. Intentar primero AWS EC2
        if (verificarGatewayDisponible(DEFAULT_HOST_AWS, DEFAULT_PORT_GATEWAY, 1400)) {
            hostActivo = DEFAULT_HOST_AWS;
            hostConfirmado = true;
            return hostActivo;
        }

        // 2. Intentar respaldos locales (Alternativa de conectividad USB / Wi-Fi / Hotspot)
        String[] respaldosConocidos = esEmulador()
                ? new String[]{"10.0.2.2", HOST_WIFI_ACTUAL}
                : new String[]{HOST_USB, HOST_WIFI_ACTUAL, HOST_HOTSPOT, HOST_WIFI_ALT};

        for (String candidato : respaldosConocidos) {
            if (verificarGatewayDisponible(candidato, DEFAULT_PORT_GATEWAY, 650)) {
                hostActivo = candidato;
                hostConfirmado = true;
                return hostActivo;
            }
        }

        // 3. Autodescubrimiento en subred local
        String ipDescubierta = descubrirServidorEnSubredLocal();
        if (ipDescubierta != null) {
            hostActivo = ipDescubierta;
            hostConfirmado = true;
            return hostActivo;
        }

        hostConfirmado = false;
        return hostActivo;
    }

    public static synchronized OkHttpClient getOkHttpClient() {
        if (okHttpClientInstance == null) {
            Interceptor failoverInterceptor = chain -> {
                Request original = chain.request();

                String hostElegido = resolverHostOptimo(false);
                int puertoElegido = puertoActivo;
                HttpUrl urlPrimaria = original.url().newBuilder()
                        .host(hostElegido)
                        .port(puertoElegido)
                        .build();
                Request intentoPrimario = original.newBuilder().url(urlPrimaria).build();

                try {
                    return chain.proceed(intentoPrimario);
                } catch (IOException primerError) {
                    if (modoManualActivo) {
                        throw primerError;
                    }
                    hostConfirmado = false;
                    String hostAlterno = resolverHostOptimo(true);
                    if (!hostAlterno.equals(hostElegido)) {
                        HttpUrl urlAlterna = original.url().newBuilder()
                                .host(hostAlterno)
                                .port(puertoActivo)
                                .build();
                        Request intentoAlterno = original.newBuilder().url(urlAlterna).build();
                        return chain.proceed(intentoAlterno);
                    }
                    throw primerError;
                }
            };

            okHttpClientInstance = new OkHttpClient.Builder()
                    .addInterceptor(failoverInterceptor)
                    .connectTimeout(6, TimeUnit.SECONDS)
                    .readTimeout(30, TimeUnit.SECONDS)
                    .writeTimeout(30, TimeUnit.SECONDS)
                    .build();
        }
        return okHttpClientInstance;
    }

    public static synchronized Retrofit getClient() {
        if (retrofit == null) {
            retrofit = new Retrofit.Builder()
                    .baseUrl(BASE_URL)
                    .client(getOkHttpClient())
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofit;
    }

    public static String getBaseUrlActiva() {
        return "http://" + hostActivo + ":" + puertoActivo + "/";
    }

    public static String getImagenUrl(String imagen) {
        if (imagen == null || imagen.trim().isEmpty() || imagen.equalsIgnoreCase("default.png")) {
            return null;
        }
        String limpia = imagen.trim();
        if (limpia.startsWith("http://") || limpia.startsWith("https://")) {
            return limpia;
        }
        if (limpia.startsWith("/")) {
            limpia = limpia.substring(1);
        }
        return "http://" + hostActivo + ":" + puertoActivo + "/articulos/public/imagenes/" + limpia;
    }

    public static String getVideoUrl(String video) {
        if (video == null || video.trim().isEmpty()) {
            return null;
        }
        String limpia = video.trim();
        if (limpia.startsWith("http://") || limpia.startsWith("https://")) {
            return limpia;
        }
        if (limpia.startsWith("/")) {
            limpia = limpia.substring(1);
        }
        return "http://" + hostActivo + ":" + puertoActivo + "/articulos/public/videos/" + limpia;
    }

    public static <T> void procesarRespuestaError(Response<T> response) throws ErrorConsumoAPIException {
        int codigo = response.code();
        String errorBackend = "ErrorDesconocido";
        String mensaje = "Ocurrió un fallo al comunicarse con el servidor.";

        if (response.errorBody() != null) {
            try {
                String cuerpoError = response.errorBody().string();
                JsonObject jsonObject = new Gson().fromJson(cuerpoError, JsonObject.class);

                if (jsonObject != null) {
                    if (jsonObject.has("error")) {
                        errorBackend = jsonObject.get("error").getAsString();
                    }
                    if (jsonObject.has("message")) {
                        mensaje = jsonObject.get("message").getAsString();
                    }
                }
            } catch (Exception e) {
                mensaje = "Error al decodificar la respuesta del servidor: " + e.getMessage();
            }
        }

        throw new ErrorConsumoAPIException(mensaje, codigo, errorBackend);
    }
}
