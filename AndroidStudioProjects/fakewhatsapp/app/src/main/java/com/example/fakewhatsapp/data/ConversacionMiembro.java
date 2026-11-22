package com.example.fakewhatsapp.data;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "conversaciones_miembros",
        foreignKeys = {
                @ForeignKey(
                        entity = Conversacion.class,
                        parentColumns = "id",
                        childColumns = "conversacion_id",
                        onDelete = ForeignKey.CASCADE
                ),
                @ForeignKey(
                        entity = Perfil.class,
                        parentColumns = "id",
                        childColumns = "perfil_id",
                        onDelete = ForeignKey.CASCADE
                )
        },
        indices = {
                @Index(value = {"conversacion_id", "perfil_id"}, unique = true),
                @Index("perfil_id")
        }
)
public class ConversacionMiembro {
    @PrimaryKey
    @NonNull
    public String id = "";

    @NonNull
    @ColumnInfo(name = "conversacion_id")
    public String conversacionId = "";

    @NonNull
    @ColumnInfo(name = "perfil_id")
    public String perfilId = "";

    @NonNull
    public String rol = "miembro";

    @ColumnInfo(name = "unido_en")
    public long unidoEn;
}
