package com.example.fakewhatsapp.data;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

/**
 * Base local (SQLite / Room). Con Supabase configurado, el origen de verdad
 * es PostgreSQL; esta DB queda como modo offline / demo en un solo teléfono.
 *
 * perfiles 1---* dispositivos
 * perfiles 1---* conversaciones_miembros *---1 conversaciones
 * conversaciones 1---* mensajes *---1 perfiles (emisor)
 */
@Database(
        entities = {
                Perfil.class,
                Dispositivo.class,
                Conversacion.class,
                ConversacionMiembro.class,
                Mensaje.class
        },
        version = 3,
        exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {
    public abstract PerfilDao perfilDao();

    public abstract DispositivoDao dispositivoDao();

    public abstract ConversacionDao conversacionDao();

    public abstract MensajeDao mensajeDao();

    private static volatile AppDatabase instance;

    public static AppDatabase get(Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AppDatabase.class,
                                    "whatsapp2.db")
                            .fallbackToDestructiveMigration(true)
                            .build();
                }
            }
        }
        return instance;
    }
}
