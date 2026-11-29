package com.voidarchives.model;

import com.google.gson.annotations.SerializedName;

public class UsuarioRolResponse {

    @SerializedName("message")
    private String message;

    @SerializedName("usuario")
    private UsuarioDTO usuario;

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public UsuarioDTO getUsuario() {
        return usuario;
    }

    public void setUsuario(UsuarioDTO usuario) {
        this.usuario = usuario;
    }
}
