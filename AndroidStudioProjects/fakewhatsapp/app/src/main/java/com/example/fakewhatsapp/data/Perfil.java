package com.example.fakewhatsapp.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "perfiles",
        indices = {@Index(value = "correo", unique = true)}
)
public class Perfil {
    @PrimaryKey
    @NonNull
    public String id = "";

    @NonNull
    public String correo = "";

    @NonNull
    @ColumnInfo(name = "contrasena_hash")
    public String contrasenaHash = "";

    @NonNull
    public String nombre = "";

    @Nullable
    @ColumnInfo(name = "foto_uri")
    public String fotoUri;

    @NonNull
    public String estado = "";

    @ColumnInfo(name = "ultima_conexion")
    public long ultimaConexion;

    @Nullable
    @ColumnInfo(name = "escribiendo_conversacion_id")
    public String escribiendoConversacionId;

    @ColumnInfo(name = "creado_en")
    public long creadoEn;

    @Nullable
    @ColumnInfo(name = "codigo_recuperacion")
    public String codigoRecuperacion;

    @ColumnInfo(name = "codigo_expira")
    public long codigoExpira;

    @NonNull
    public String visible() {
        if (!nombre.trim().isEmpty()) {
            return nombre.trim();
        }
        return correo;
    }
}
