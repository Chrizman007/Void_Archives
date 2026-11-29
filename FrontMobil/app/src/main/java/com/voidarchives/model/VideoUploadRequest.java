package com.voidarchives.model;

import com.google.gson.annotations.SerializedName;

public class VideoUploadRequest {

    @SerializedName("nombreArchivo")
    private String nombreArchivo;

    @SerializedName("videoBase64")
    private String videoBase64;

    public VideoUploadRequest(String nombreArchivo, String videoBase64) {
        this.nombreArchivo = nombreArchivo;
        this.videoBase64 = videoBase64;
    }

    public String getNombreArchivo() {
        return nombreArchivo;
    }

    public void setNombreArchivo(String nombreArchivo) {
        this.nombreArchivo = nombreArchivo;
    }

    public String getVideoBase64() {
        return videoBase64;
    }

    public void setVideoBase64(String videoBase64) {
        this.videoBase64 = videoBase64;
    }
}
