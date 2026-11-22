package com.example.fakewhatsapp.data;

public final class MessageStatus {
    public static final String ENVIADO = "enviado";
    public static final String RECIBIDO = "recibido";
    public static final String LEIDO = "leido";

    private MessageStatus() {
    }

    public static String normalize(String raw) {
        if (LEIDO.equals(raw) || RECIBIDO.equals(raw) || ENVIADO.equals(raw)) {
            return raw;
        }
        return ENVIADO;
    }

    public static int rank(String estado) {
        switch (normalize(estado)) {
            case LEIDO:
                return 3;
            case RECIBIDO:
                return 2;
            default:
                return 1;
        }
    }

    public static String max(String a, String b) {
        return rank(a) >= rank(b) ? normalize(a) : normalize(b);
    }
}
