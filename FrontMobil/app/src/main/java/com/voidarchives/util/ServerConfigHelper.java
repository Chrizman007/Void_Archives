package com.voidarchives.util;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.voidarchives.R;
import com.voidarchives.network.RetrofitClient;

import java.util.concurrent.Executors;

/**
 * Permite modificar la IP/Dominio y Puerto del servidor API Gateway en tiempo de ejecución
 * sin recompilar el cliente móvil, persistiendo la configuración en SharedPreferences.
 */
public class ServerConfigHelper {

    private static final String PREFS_NAME = "VoidArchivesServerConfigPrefs";
    private static final String KEY_MODO_MANUAL = "modo_manual";
    private static final String KEY_HOST = "server_host";
    private static final String KEY_PORT = "server_port";

    public static void inicializarDesdePreferencias(Context context) {
        if (context == null) {
            return;
        }
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        boolean manual = prefs.getBoolean(KEY_MODO_MANUAL, false);
        if (manual) {
            String host = prefs.getString(KEY_HOST, RetrofitClient.DEFAULT_HOST_AWS);
            int port = prefs.getInt(KEY_PORT, RetrofitClient.DEFAULT_PORT_GATEWAY);
            RetrofitClient.configurarServidorManual(host, port);
        }
    }

    public static void guardarServidorManual(Context context, String host, int port) {
        String limpio = RetrofitClient.limpiarHost(host);
        int puertoValido = (port > 0 && port <= 65535) ? port : RetrofitClient.DEFAULT_PORT_GATEWAY;
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit()
                .putBoolean(KEY_MODO_MANUAL, true)
                .putString(KEY_HOST, limpio)
                .putInt(KEY_PORT, puertoValido)
                .apply();
        RetrofitClient.configurarServidorManual(limpio, puertoValido);
    }

    public static void restaurarAutomatico(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit()
                .putBoolean(KEY_MODO_MANUAL, false)
                .apply();
        RetrofitClient.restaurarModoAutomatico();
    }

    public static void mostrarDialogoConfiguracion(Activity activity, Runnable onActualizado) {
        int pad = (int) (20 * activity.getResources().getDisplayMetrics().density);

        LinearLayout container = new LinearLayout(activity);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(pad, pad / 2, pad, pad / 4);

        TextView tvEstadoActual = new TextView(activity);
        String modoStr = RetrofitClient.esModoManualActivo() ? "MANUAL FIJO" : "AUTOMÁTICO (AWS + Failover Local)";
        String textoActual = "Modo actual: " + modoStr + "\nEndpoint activo: " + RetrofitClient.getBaseUrlActiva();
        tvEstadoActual.setText(textoActual);
        tvEstadoActual.setTextSize(12f);
        container.addView(tvEstadoActual);

        EditText etHost = new EditText(activity);
        etHost.setHint("IP o Dominio (ej. 18.191.176.179)");
        etHost.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        etHost.setText(RetrofitClient.getHostActivo());
        container.addView(etHost);

        EditText etPuerto = new EditText(activity);
        etPuerto.setHint("Puerto API Gateway (ej. 3000)");
        etPuerto.setInputType(InputType.TYPE_CLASS_NUMBER);
        etPuerto.setText(String.valueOf(RetrofitClient.getPuertoActivo()));
        container.addView(etPuerto);

        LinearLayout filaPresets = new LinearLayout(activity);
        filaPresets.setOrientation(LinearLayout.HORIZONTAL);

        Button btnPresetAws = new Button(activity);
        btnPresetAws.setText("AWS Nube");
        btnPresetAws.setTextSize(11f);
        btnPresetAws.setOnClickListener(v -> {
            etHost.setText(RetrofitClient.DEFAULT_HOST_AWS);
            etPuerto.setText(String.valueOf(RetrofitClient.DEFAULT_PORT_GATEWAY));
        });

        Button btnPresetUsb = new Button(activity);
        btnPresetUsb.setText("Local / USB");
        btnPresetUsb.setTextSize(11f);
        btnPresetUsb.setOnClickListener(v -> {
            etHost.setText(RetrofitClient.HOST_USB);
            etPuerto.setText(String.valueOf(RetrofitClient.DEFAULT_PORT_GATEWAY));
        });

        Button btnProbar = new Button(activity);
        btnProbar.setText("Probar /health");
        btnProbar.setTextSize(11f);

        filaPresets.addView(btnPresetAws);
        filaPresets.addView(btnPresetUsb);
        filaPresets.addView(btnProbar);
        container.addView(filaPresets);

        TextView tvResultadoPrueba = new TextView(activity);
        tvResultadoPrueba.setTextSize(12f);
        tvResultadoPrueba.setPadding(0, pad / 3, 0, 0);
        container.addView(tvResultadoPrueba);

        btnProbar.setOnClickListener(v -> {
            String hostProbar = RetrofitClient.limpiarHost(etHost.getText().toString());
            int puertoProbar = parsePuerto(etPuerto.getText().toString());
            tvResultadoPrueba.setText("Verificando conexión con http://" + hostProbar + ":" + puertoProbar + "/health ...");
            tvResultadoPrueba.setTextColor(ContextCompat.getColor(activity, R.color.texto_gris));
            btnProbar.setEnabled(false);

            Executors.newSingleThreadExecutor().execute(() -> {
                long t0 = System.currentTimeMillis();
                boolean disponible = RetrofitClient.verificarGatewayDisponible(hostProbar, puertoProbar, 2500);
                long ms = System.currentTimeMillis() - t0;
                activity.runOnUiThread(() -> {
                    btnProbar.setEnabled(true);
                    if (disponible) {
                        tvResultadoPrueba.setText("✓ Conexión exitosa (200 OK en " + ms + " ms)");
                    } else {
                        tvResultadoPrueba.setText("✗ Sin respuesta en " + hostProbar + ":" + puertoProbar);
                    }
                });
            });
        });

        new AlertDialog.Builder(activity)
                .setTitle("Configurar Conexión de Servidor")
                .setView(container)
                .setPositiveButton("Guardar IP/Puerto", (dialog, which) -> {
                    String nuevoHost = etHost.getText().toString().trim();
                    int nuevoPuerto = parsePuerto(etPuerto.getText().toString());
                    if (nuevoHost.isEmpty()) {
                        Toast.makeText(activity, "Ingresa una IP o dominio válido.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    guardarServidorManual(activity, nuevoHost, nuevoPuerto);
                    Toast.makeText(activity, "Conectado a: " + RetrofitClient.getBaseUrlActiva(), Toast.LENGTH_SHORT).show();
                    if (onActualizado != null) {
                        onActualizado.run();
                    }
                })
                .setNeutralButton("Modo Automático", (dialog, which) -> {
                    restaurarAutomatico(activity);
                    Toast.makeText(activity, "Modo automático activado (AWS + Failover Local)", Toast.LENGTH_SHORT).show();
                    if (onActualizado != null) {
                        onActualizado.run();
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private static int parsePuerto(String valor) {
        try {
            int p = Integer.parseInt(valor.trim());
            return (p > 0 && p <= 65535) ? p : RetrofitClient.DEFAULT_PORT_GATEWAY;
        } catch (Exception e) {
            return RetrofitClient.DEFAULT_PORT_GATEWAY;
        }
    }
}
