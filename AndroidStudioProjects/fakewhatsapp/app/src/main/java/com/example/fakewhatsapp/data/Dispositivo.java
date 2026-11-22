package com.example.fakewhatsapp.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "dispositivos",
        foreignKeys = @ForeignKey(
                entity = Perfil.class,
                parentColumns = "id",
                childColumns = "perfil_id",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {@Index("perfil_id")}
)
public class Dispositivo {
    @PrimaryKey
    @NonNull
    public String id = "";

    @NonNull
    @ColumnInfo(name = "perfil_id")
    public String perfilId = "";

    @Nullable
    @ColumnInfo(name = "token_jwt")
    public String tokenJwt;

    @NonNull
    public String plataforma = "";

    @ColumnInfo(name = "ultimo_acceso")
    public long ultimoAcceso;

    public boolean activo;
}
