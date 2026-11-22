package com.example.fakewhatsapp.util;

import android.widget.EditText;

import java.util.Locale;

public final class Textos {
    public static final int MIN_PASSWORD = 6;

    private Textos() {
    }

    public static String de(EditText editText) {
        if (editText.getText() == null) {
            return "";
        }
        return editText.getText().toString();
    }

    public static String correo(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.trim().toLowerCase(Locale.ROOT);
    }

    public static boolean correoValido(String raw) {
        return correo(raw).matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    }

    public static String busqueda(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.trim().replace("%", "").replace("_", "");
    }
}
