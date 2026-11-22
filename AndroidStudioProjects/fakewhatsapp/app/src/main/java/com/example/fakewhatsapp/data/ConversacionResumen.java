package com.example.fakewhatsapp.data;

import androidx.annotation.Nullable;

/** Fila de la lista de chats. No es una tabla: sale de un JOIN. */
public class ConversacionResumen {
    public String conversacionId = "";
    public String otroPerfilId = "";
    public String titulo = "";
    @Nullable
    public String fotoUri;
    public String estado = "";
    public long ultimaConexion;
    @Nullable
    public String ultimoMensaje;
    public long hora;
    public int noLeidos;
}
