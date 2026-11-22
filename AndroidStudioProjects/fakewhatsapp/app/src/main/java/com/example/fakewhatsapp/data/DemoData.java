package com.example.fakewhatsapp.data;

import com.example.fakewhatsapp.auth.PasswordUtil;

import java.util.Locale;
import java.util.UUID;

public final class DemoData {
    private static final String[] BOTS = {
            "ana@demo.com",
            "luis@demo.com",
            "maria@demo.com",
            "carlos@demo.com",
            "sofia@demo.com"
    };

    private static final String[] REPLICAS = {
            "Jaja, estoy en clase",
            "Dame un segundo",
            "Ok, perfecto",
            "¿Nos vemos más tarde?",
            "Sí, claro",
            "No entendí, ¿me lo repites?",
            "Estoy usando WhatsApp 2",
            "Va, te escribo luego",
            "😂😂",
            "Ahorita te digo"
    };

    private DemoData() {
    }

    public static boolean esBot(String correo) {
        if (correo == null) {
            return false;
        }
        for (String bot : BOTS) {
            if (bot.equals(correo)) {
                return true;
            }
        }
        return false;
    }

    public static String respuesta(String texto) {
        String normal = texto.toLowerCase(new Locale("es", "MX"));
        if (normal.contains("hola") || normal.contains("buenas") || normal.contains("que tal") || normal.contains("qué tal")) {
            return "¡Hola! ¿Cómo vas?";
        }
        if (normal.contains("adiós") || normal.contains("adios") || normal.contains("bye") || normal.contains("nos vemos")) {
            return "¡Nos vemos!";
        }
        if (normal.contains("gracias")) {
            return "De nada 😊";
        }
        if (normal.contains("?")) {
            return "Buena pregunta. Luego te cuento con calma.";
        }
        return REPLICAS[Math.floorMod(texto.hashCode(), REPLICAS.length)];
    }

    public static synchronized void seed(AppDatabase db) {
        if (db.perfilDao().contar() > 0) {
            return;
        }
        String hash = PasswordUtil.hash("demo123");
        long ahora = System.currentTimeMillis();
        db.runInTransaction(() -> {
            insert(db, "Ana García", "ana@demo.com", "En la biblioteca", hash, ahora);
            insert(db, "Luis Pérez", "luis@demo.com", "Disponible", hash, ahora);
            insert(db, "María López", "maria@demo.com", "En clase de Android", hash, ahora);
            insert(db, "Carlos Ruiz", "carlos@demo.com", "Hey there", hash, ahora);
            insert(db, "Sofía Torres", "sofia@demo.com", "No puedo hablar ahora", hash, ahora);
        });
    }

    private static void insert(AppDatabase db, String nombre, String correo, String estado, String hash, long ahora) {
        Perfil perfil = new Perfil();
        perfil.id = UUID.randomUUID().toString();
        perfil.nombre = nombre;
        perfil.correo = correo;
        perfil.estado = estado;
        perfil.contrasenaHash = hash;
        perfil.creadoEn = ahora;
        perfil.ultimaConexion = ahora - (3600_000L * (1 + Math.abs(correo.hashCode() % 20)));
        db.perfilDao().insert(perfil);
    }
}
