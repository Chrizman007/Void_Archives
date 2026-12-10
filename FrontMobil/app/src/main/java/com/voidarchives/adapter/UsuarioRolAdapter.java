package com.voidarchives.adapter;


import java.util.Locale;
import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.voidarchives.R;
import com.voidarchives.model.UsuarioDTO;

import java.util.ArrayList;
import java.util.List;

public class UsuarioRolAdapter extends RecyclerView.Adapter<UsuarioRolAdapter.UsuarioViewHolder> {

    public interface OnAsignarRolListener {
        void onAsignarRol(UsuarioDTO usuario, String nuevoRolSeleccionado);
    }

    private static final String[] ROLES = {"lector", "desarrollador", "administrador"};

    private final Context context;
    private List<UsuarioDTO> usuarios = new ArrayList<>();
    private final OnAsignarRolListener listener;

    public UsuarioRolAdapter(Context context, OnAsignarRolListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setUsuarios(List<UsuarioDTO> nuevosUsuarios) {
        this.usuarios = nuevosUsuarios != null ? nuevosUsuarios : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public UsuarioViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_usuario_rol, parent, false);
        return new UsuarioViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull UsuarioViewHolder holder, int position) {
        UsuarioDTO u = usuarios.get(position);

        String nombre = u.getNombre() != null ? u.getNombre() : "Vasija Sin Nombre";
        String correo = u.getCorreo() != null ? u.getCorreo() : "sin_correo@voidarchives.com";
        String rolActual = u.getRol() != null ? u.getRol().toLowerCase(Locale.ROOT) : "lector";

        holder.tvUsuarioRolNombre.setText(nombre);
        holder.tvUsuarioRolCorreo.setText("Correo: " + correo);
        holder.tvUsuarioRolActualBadge.setText("ROL: " + rolActual.toUpperCase(Locale.ROOT));

        int colorRol;
        if ("administrador".equalsIgnoreCase(rolActual)) {
            colorRol = ContextCompat.getColor(context, R.color.acento_oro);
        } else if ("desarrollador".equalsIgnoreCase(rolActual)) {
            colorRol = ContextCompat.getColor(context, R.color.acento_verde);
        } else {
            colorRol = ContextCompat.getColor(context, R.color.acento_alma);
        }
        holder.tvUsuarioRolActualBadge.setTextColor(colorRol);

        ArrayAdapter<String> spinnerAdapter = crearAdapterOscuro();
        holder.spNuevoRolUsuario.setAdapter(spinnerAdapter);

        for (int i = 0; i < ROLES.length; i++) {
            if (ROLES[i].equalsIgnoreCase(rolActual)) {
                holder.spNuevoRolUsuario.setSelection(i);
                break;
            }
        }

        holder.btnAsignarRolUsuario.setOnClickListener(v -> {
            String rolSeleccionado = holder.spNuevoRolUsuario.getSelectedItem().toString();
            if (listener != null) {
                listener.onAsignarRol(u, rolSeleccionado);
            }
        });
    }

    private ArrayAdapter<String> crearAdapterOscuro() {
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(context, android.R.layout.simple_spinner_item, ROLES) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                View v = super.getView(position, convertView, parent);
                if (v instanceof TextView) {
                    ((TextView) v).setTextColor(Color.parseColor("#E6E8EE"));
                    ((TextView) v).setTextSize(13f);
                }
                return v;
            }

            @Override
            public View getDropDownView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                View v = super.getDropDownView(position, convertView, parent);
                v.setBackgroundColor(Color.parseColor("#141824"));
                if (v instanceof TextView) {
                    TextView tv = (TextView) v;
                    tv.setTextColor(Color.parseColor("#E6E8EE"));
                    tv.setPadding(24, 20, 24, 20);
                }
                return v;
            }
        };
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        return adapter;
    }

    @Override
    public int getItemCount() {
        return usuarios.size();
    }

    static class UsuarioViewHolder extends RecyclerView.ViewHolder {
        TextView tvUsuarioRolNombre;
        TextView tvUsuarioRolActualBadge;
        TextView tvUsuarioRolCorreo;
        Spinner spNuevoRolUsuario;
        Button btnAsignarRolUsuario;

        UsuarioViewHolder(@NonNull View itemView) {
            super(itemView);
            tvUsuarioRolNombre = itemView.findViewById(R.id.tvUsuarioRolNombre);
            tvUsuarioRolActualBadge = itemView.findViewById(R.id.tvUsuarioRolActualBadge);
            tvUsuarioRolCorreo = itemView.findViewById(R.id.tvUsuarioRolCorreo);
            spNuevoRolUsuario = itemView.findViewById(R.id.spNuevoRolUsuario);
            btnAsignarRolUsuario = itemView.findViewById(R.id.btnAsignarRolUsuario);
        }
    }
}
