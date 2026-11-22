package com.example.fakewhatsapp.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

public final class AvatarStore {
    private AvatarStore() {
    }

    public static String guardar(Context context, Uri uri, String perfilId) throws IOException {
        Bitmap bitmap = decodificar(context, uri, 720);
        if (bitmap == null) {
            throw new IOException("imagen");
        }
        String safe = perfilId == null ? "x" : perfilId.replaceAll("[^a-zA-Z0-9_-]", "");
        File dest = new File(context.getFilesDir(), "perfil_" + safe + ".jpg");
        try (FileOutputStream out = new FileOutputStream(dest)) {
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)) {
                throw new IOException("compress");
            }
        } finally {
            bitmap.recycle();
        }
        return dest.getAbsolutePath();
    }

    private static Bitmap decodificar(Context context, Uri uri, int max) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) {
                return null;
            }
            BitmapFactory.decodeStream(in, null, bounds);
        }
        int sample = 1;
        int mayor = Math.max(bounds.outWidth, bounds.outHeight);
        while (mayor / sample > max * 2) {
            sample *= 2;
        }
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = Math.max(sample, 1);
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) {
                return null;
            }
            return BitmapFactory.decodeStream(in, null, opts);
        }
    }
}
