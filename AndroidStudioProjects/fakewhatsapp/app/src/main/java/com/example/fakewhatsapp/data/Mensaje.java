package com.example.fakewhatsapp.data;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "mensajes",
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
                        childColumns = "emisor_id",
                        onDelete = ForeignKey.CASCADE
                )
        },
        indices = {
                @Index("conversacion_id"),
                @Index("emisor_id")
        }
)
public class Mensaje {
    @PrimaryKey
    @NonNull
    public String id = "";

    @NonNull
    @ColumnInfo(name = "conversacion_id")
    public String conversacionId = "";

    @NonNull
    @ColumnInfo(name = "emisor_id")
    public String emisorId = "";

    @NonNull
    public String contenido = "";

    @NonNull
    public String tipo = "texto";

    /** enviado | recibido | leido */
    @NonNull
    public String estado = MessageStatus.ENVIADO;

    @ColumnInfo(name = "enviado_en")
    public long enviadoEn;

    /** Emoji de reacción, o vacío. */
    @NonNull
    public String reaccion = "";

    public boolean eliminado;
}
