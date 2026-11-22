package com.example.fakewhatsapp.util;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.GradientDrawable;
import android.util.LruCache;
import android.widget.ImageView;
import android.widget.TextView;

import java.io.File;
import java.util.Locale;

public final class Avatars {
    private static final int[] COLORES = {
            0xFF075E54, 0xFF128C7E, 0xFF0B6E4F, 0xFF1A73E8,
            0xFF6C63FF, 0xFFE07A3D, 0xFF0E8A7D, 0xFF546E7A
    };

    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(20 * 1024) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return value.getByteCount() / 1024;
        }
    };

    private Avatars() {
    }

    public static void invalidar(String ruta) {
        if (ruta != null) {
            CACHE.remove(ruta);
        }
    }

    public static void mostrar(TextView letra, ImageView foto, String ruta, String nombre) {
        String visible = nombre == null || nombre.trim().isEmpty() ? "?" : nombre.trim();
        letra.setText(visible.substring(0, 1).toUpperCase(new Locale("es", "MX")));
        GradientDrawable fondo = new GradientDrawable();
        fondo.setShape(GradientDrawable.OVAL);
        fondo.setColor(COLORES[Math.floorMod(visible.hashCode(), COLORES.length)]);
        letra.setBackground(fondo);

        if (ruta == null || ruta.isEmpty() || !new File(ruta).exists()) {
            foto.setImageDrawable(null);
            foto.setTag(null);
            return;
        }
        foto.setTag(ruta);
        Bitmap cached = CACHE.get(ruta);
        if (cached != null && !cached.isRecycled()) {
            foto.setImageBitmap(cached);
            return;
        }
        foto.setImageDrawable(null);
        Tasks.io(() -> {
            Bitmap bitmap = decodificar(ruta, 256);
            if (bitmap == null) {
                return;
            }
            CACHE.put(ruta, bitmap);
            Tasks.ui(() -> {
                if (ruta.equals(foto.getTag()) && !bitmap.isRecycled()) {
                    foto.setImageBitmap(bitmap);
                }
            });
        });
    }

    private static Bitmap decodificar(String ruta, int sizePx) {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(ruta, bounds);
        int sample = 1;
        int mayor = Math.max(bounds.outWidth, bounds.outHeight);
        while (mayor / sample > sizePx * 2) {
            sample *= 2;
        }
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = Math.max(sample, 1);
        return BitmapFactory.decodeFile(ruta, opts);
    }
}
