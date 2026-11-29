package com.voidarchives.model;

import com.google.gson.annotations.SerializedName;

public class CambiarRolRequest {

    @SerializedName("rol")
    private String rol;

    public CambiarRolRequest(String rol) {
        this.rol = rol;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }
}
