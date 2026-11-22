package com.example.fakewhatsapp.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "conversaciones")
public class Conversacion {
    @PrimaryKey
    @NonNull
    public String id = "";

    @NonNull
    public String tipo = "individual";

    @Nullable
    public String titulo;

    @ColumnInfo(name = "creado_en")
    public long creadoEn;

    @ColumnInfo(name = "actualizado_en")
    public long actualizadoEn;
}
