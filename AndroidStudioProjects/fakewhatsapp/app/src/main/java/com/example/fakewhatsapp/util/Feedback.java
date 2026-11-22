package com.example.fakewhatsapp.util;

import android.content.Context;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;

public final class Feedback {
    private Feedback() {
    }

    public static void enviado(Context context) {
        Prefs prefs = new Prefs(context);
        if (prefs.vibrateEnabled()) {
            vibrar(context, 18);
        }
        if (prefs.soundEnabled()) {
            tono(ToneGenerator.TONE_PROP_ACK, 60);
        }
    }

    public static void recibido(Context context) {
        Prefs prefs = new Prefs(context);
        if (prefs.vibrateEnabled()) {
            vibrar(context, 30);
        }
        if (prefs.soundEnabled()) {
            tono(ToneGenerator.TONE_PROP_BEEP, 90);
        }
    }

    public static void reaccion(Context context) {
        Prefs prefs = new Prefs(context);
        if (prefs.vibrateEnabled()) {
            vibrar(context, 12);
        }
    }

    private static void vibrar(Context context, long ms) {
        try {
            Vibrator vibrator;
            if (Build.VERSION.SDK_INT >= 31) {
                VibratorManager manager = (VibratorManager) context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
                vibrator = manager == null ? null : manager.getDefaultVibrator();
            } else {
                vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
            }
            if (vibrator == null || !vibrator.hasVibrator()) {
                return;
            }
            if (Build.VERSION.SDK_INT >= 26) {
                vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                vibrator.vibrate(ms);
            }
        } catch (Exception ignored) {
        }
    }

    private static void tono(int tone, int durationMs) {
        try {
            ToneGenerator generator = new ToneGenerator(AudioManager.STREAM_NOTIFICATION, 60);
            generator.startTone(tone, durationMs);
            Tasks.uiDelayed(generator::release, durationMs + 40);
        } catch (Exception ignored) {
        }
    }
}
