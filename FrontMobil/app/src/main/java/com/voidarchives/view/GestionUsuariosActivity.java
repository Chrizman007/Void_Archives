package com.voidarchives.view;


import java.util.Locale;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.voidarchives.R;
import com.voidarchives.adapter.UsuarioRolAdapter;
import com.voidarchives.exception.ErrorConsumoAPIException;
import com.voidarchives.model.CambiarRolRequest;
import com.voidarchives.model.UsuarioDTO;
import com.voidarchives.model.UsuarioRolResponse;
import com.voidarchives.model.UsuariosListResponse;
import com.voidarchives.network.AuthClient;
import com.voidarchives.network.RetrofitClient;
import com.voidarchives.util.SessionManager;
import com.voidarchives.util.WindowInsetsHelper;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class GestionUsuariosActivity extends AppCompatActivity {

    private SessionManager sessionManager;
    private EditText etBuscadorUsuarios;
    private RecyclerView rvGestionUsuarios;
    private ProgressBar progressGestionUsuarios;
    private TextView tvEmptyGestionUsuarios;

    private UsuarioRolAdapter adapter;
    private List<UsuarioDTO> listaUsuariosCache = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gestion_usuarios);
        WindowInsetsHelper.aplicarMargenesSeguros(this);

        sessionManager = new SessionManager(this);
        inicializarVistas();
        configurarBuscador();
        cargarUsuariosDesdeServidor();
    }

    private void inicializarVistas() {
        Button btnVolverGestionUsuarios = findViewById(R.id.btnVolverGestionUsuarios);
        etBuscadorUsuarios = findViewById(R.id.etBuscadorUsuarios);
        rvGestionUsuarios = findViewById(R.id.rvGestionUsuarios);
        progressGestionUsuarios = findViewById(R.id.progressGestionUsuarios);
        tvEmptyGestionUsuarios = findViewById(R.id.tvEmptyGestionUsuarios);

        btnVolverGestionUsuarios.setOnClickListener(v -> finish());

        rvGestionUsuarios.setLayoutManager(new LinearLayoutManager(this));
        adapter = new UsuarioRolAdapter(this, this::procesarSolicitudCambioRol);
        rvGestionUsuarios.setAdapter(adapter);
    }

    private void configurarBuscador() {
        etBuscadorUsuarios.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filtrarUsuarios();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void cargarUsuariosDesdeServidor() {
        progressGestionUsuarios.setVisibility(View.VISIBLE);
        tvEmptyGestionUsuarios.setVisibility(View.GONE);

        AuthClient client = RetrofitClient.getClient().create(AuthClient.class);
        client.obtenerUsuarios(sessionManager.getBearerToken()).enqueue(new Callback<UsuariosListResponse>() {
            @Override
            public void onResponse(@NonNull Call<UsuariosListResponse> call, @NonNull Response<UsuariosListResponse> response) {
                progressGestionUsuarios.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null && response.body().getUsuarios() != null) {
                    listaUsuariosCache = response.body().getUsuarios();
                    filtrarUsuarios();
                } else {
                    manejarErrorRespuestaAuth(response);
                }
            }

            @Override
            public void onFailure(@NonNull Call<UsuariosListResponse> call, @NonNull Throwable t) {
                progressGestionUsuarios.setVisibility(View.GONE);
                Toast.makeText(
                        GestionUsuariosActivity.this,
                        "Fallo de conexión con el servicio de usuarios: " + t.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    private void filtrarUsuarios() {
        String query = etBuscadorUsuarios.getText() != null
                ? etBuscadorUsuarios.getText().toString().trim().toLowerCase(Locale.ROOT)
                : "";

        List<UsuarioDTO> filtrados = new ArrayList<>();
        for (UsuarioDTO u : listaUsuariosCache) {
            if (!query.isEmpty()) {
                String nom = u.getNombre() != null ? u.getNombre().toLowerCase(Locale.ROOT) : "";
                String cor = u.getCorreo() != null ? u.getCorreo().toLowerCase(Locale.ROOT) : "";
                String rol = u.getRol() != null ? u.getRol().toLowerCase(Locale.ROOT) : "";
                if (!nom.contains(query) && !cor.contains(query) && !rol.contains(query)) {
                    continue;
                }
            }
            filtrados.add(u);
        }

        adapter.setUsuarios(filtrados);
        tvEmptyGestionUsuarios.setVisibility(filtrados.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void procesarSolicitudCambioRol(UsuarioDTO usuario, String nuevoRol) {
        String rolActual = usuario.getRol() != null ? usuario.getRol().toLowerCase(Locale.ROOT) : "lector";

        // CU13 - FA01: Selección de rol idéntico
        if (rolActual.equalsIgnoreCase(nuevoRol)) {
            Toast.makeText(
                    this,
                    "No existen cambios por procesar: \"" + usuario.getNombre() + "\" ya posee el rol " + nuevoRol.toUpperCase(Locale.ROOT) + ".",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Confirmar Asignación de Rol (CU13)")
                .setMessage("¿Deseas cambiar el rol de \"" + usuario.getNombre() + "\" (" + usuario.getCorreo() + ") de ["
                        + rolActual.toUpperCase(Locale.ROOT) + "] a [" + nuevoRol.toUpperCase(Locale.ROOT) + "]?")
                .setPositiveButton("Confirmar", (dialog, which) -> ejecutarAsignacionRolREST(usuario, nuevoRol))
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void ejecutarAsignacionRolREST(UsuarioDTO usuario, String nuevoRol) {
        if (usuario.getId() == null) return;

        progressGestionUsuarios.setVisibility(View.VISIBLE);

        AuthClient client = RetrofitClient.getClient().create(AuthClient.class);
        CambiarRolRequest request = new CambiarRolRequest(nuevoRol);

        client.asignarRolUsuario(sessionManager.getBearerToken(), usuario.getId(), request)
                .enqueue(new Callback<UsuarioRolResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<UsuarioRolResponse> call, @NonNull Response<UsuarioRolResponse> response) {
                        progressGestionUsuarios.setVisibility(View.GONE);
                        if (response.isSuccessful()) {
                            Toast.makeText(
                                    GestionUsuariosActivity.this,
                                    "Rol actualizado a [" + nuevoRol.toUpperCase(Locale.ROOT) + "] para " + usuario.getNombre(),
                                    Toast.LENGTH_LONG
                            ).show();
                            cargarUsuariosDesdeServidor();
                        } else {
                            manejarErrorRespuestaAuth(response);
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<UsuarioRolResponse> call, @NonNull Throwable t) {
                        progressGestionUsuarios.setVisibility(View.GONE);
                        Toast.makeText(
                                GestionUsuariosActivity.this,
                                "Fallo de red al asignar rol: " + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    private <T> void manejarErrorRespuestaAuth(Response<T> response) {
        // CU13 - EX01: Token de sesión expirado o inválido (HTTP 401)
        if (response.code() == 401) {
            Toast.makeText(
                    this,
                    "La sesión ha expirado. Por favor autentícate nuevamente.",
                    Toast.LENGTH_LONG
            ).show();
            sessionManager.cerrarSesion();
            Intent intent = new Intent(this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return;
        }

        try {
            RetrofitClient.procesarRespuestaError(response);
        } catch (ErrorConsumoAPIException ex) {
            // Incluye EX02 (404 UsuarioNoEncontradoException) y Regla de negocio (403 OperacionRolProhibidaException)
            Toast.makeText(this, ex.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
