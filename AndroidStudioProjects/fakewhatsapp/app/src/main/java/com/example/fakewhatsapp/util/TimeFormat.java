package com.example.fakewhatsapp.util;

import android.content.Context;

import com.example.fakewhatsapp.R;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public final class TimeFormat {
    private static final Locale ES = new Locale("es", "MX");

    private TimeFormat() {
    }

    public static String hora(long millis) {
        return new SimpleDateFormat("HH:mm", ES).format(new Date(millis));
    }

    public static String lista(long millis) {
        Calendar now = Calendar.getInstance();
        Calendar then = Calendar.getInstance();
        then.setTimeInMillis(millis);
        if (mismoDia(now, then)) {
            return hora(millis);
        }
        if (now.get(Calendar.YEAR) == then.get(Calendar.YEAR)) {
            return new SimpleDateFormat("d MMM", ES).format(then.getTime());
        }
        return new SimpleDateFormat("dd/MM/yy", ES).format(then.getTime());
    }

    public static String claveDia(long millis) {
        return new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date(millis));
    }

    public static String etiquetaDia(Context context, long millis) {
        Calendar today = Calendar.getInstance();
        Calendar then = Calendar.getInstance();
        then.setTimeInMillis(millis);
        if (mismoDia(today, then)) {
            return context.getString(R.string.hoy);
        }
        Calendar yesterday = Calendar.getInstance();
        yesterday.add(Calendar.DAY_OF_YEAR, -1);
        if (mismoDia(yesterday, then)) {
            return context.getString(R.string.ayer);
        }
        return new SimpleDateFormat("d 'de' MMMM", ES).format(then.getTime());
    }

    public static String ultimaConexion(Context context, long millis) {
        if (millis <= 0) {
            return context.getString(R.string.ultima_desconocida);
        }
        long diff = System.currentTimeMillis() - millis;
        if (diff < 90_000) {
            return context.getString(R.string.en_linea);
        }
        if (diff < 3_600_000) {
            int min = Math.max(1, (int) (diff / 60_000));
            return context.getString(R.string.ultima_minutos, min);
        }
        Calendar today = Calendar.getInstance();
        Calendar then = Calendar.getInstance();
        then.setTimeInMillis(millis);
        if (mismoDia(today, then)) {
            return context.getString(R.string.ultima_hoy, hora(millis));
        }
        Calendar yesterday = Calendar.getInstance();
        yesterday.add(Calendar.DAY_OF_YEAR, -1);
        if (mismoDia(yesterday, then)) {
            return context.getString(R.string.ultima_ayer, hora(millis));
        }
        return context.getString(R.string.ultima_fecha,
                new SimpleDateFormat("d MMM HH:mm", ES).format(then.getTime()));
    }

    public static long parseIso(String iso) {
        if (iso == null || iso.isEmpty()) {
            return 0;
        }
        try {
            String normalized = iso.trim();
            if (normalized.endsWith("Z")) {
                normalized = normalized.substring(0, normalized.length() - 1) + "+0000";
            } else if (normalized.length() > 5
                    && (normalized.charAt(normalized.length() - 5) == '+'
                    || normalized.charAt(normalized.length() - 5) == '-')) {
                // already +0000 style from some clients
            } else if (normalized.length() > 6
                    && (normalized.charAt(normalized.length() - 6) == '+'
                    || normalized.charAt(normalized.length() - 6) == '-')) {
                normalized = normalized.substring(0, normalized.length() - 3)
                        + normalized.substring(normalized.length() - 2);
            }
            if (normalized.contains(".")) {
                int dot = normalized.indexOf('.');
                int plus = Math.max(normalized.indexOf('+', dot), normalized.indexOf('-', dot + 1));
                if (plus > dot) {
                    String frac = normalized.substring(dot + 1, plus);
                    if (frac.length() > 3) {
                        frac = frac.substring(0, 3);
                    }
                    normalized = normalized.substring(0, dot + 1) + frac + normalized.substring(plus);
                }
            }
            return new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ", Locale.US)
                    .parse(normalized)
                    .getTime();
        } catch (Exception e) {
            try {
                String basic = iso.trim().replace("Z", "+0000");
                if (basic.length() >= 25 && basic.charAt(19) == '+') {
                    // yyyy-MM-dd'T'HH:mm:ss+0000
                    return new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US).parse(basic).getTime();
                }
                if (basic.contains(".")) {
                    basic = basic.substring(0, 19) + "+0000";
                }
                return new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US).parse(basic).getTime();
            } catch (Exception ignored) {
                return 0;
            }
        }
    }

    private static boolean mismoDia(Calendar a, Calendar b) {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
                && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR);
    }
}
