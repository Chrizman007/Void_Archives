package com.voidarchives.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class UsuariosListResponse {

    @SerializedName("total")
    private int total;

    @SerializedName("usuarios")
    private List<UsuarioDTO> usuarios;

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }

    public List<UsuarioDTO> getUsuarios() {
        return usuarios;
    }

    public void setUsuarios(List<UsuarioDTO> usuarios) {
        this.usuarios = usuarios;
    }
}
