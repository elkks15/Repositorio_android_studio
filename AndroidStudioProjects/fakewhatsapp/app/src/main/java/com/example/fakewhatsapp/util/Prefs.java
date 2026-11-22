package com.example.fakewhatsapp.util;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.Set;

public final class Prefs {
    private static final String NAME = "wa2_prefs";
    private static final String PINS = "pins";
    private static final String SOUND = "sound";
    private static final String VIBRATE = "vibrate";
    private static final String ENTER_SEND = "enter_send";

    private final SharedPreferences prefs;

    public Prefs(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public Set<String> pins() {
        return new HashSet<>(prefs.getStringSet(PINS, new HashSet<>()));
    }

    public boolean isPinned(String conversacionId) {
        return pins().contains(conversacionId);
    }

    public void togglePin(String conversacionId) {
        Set<String> set = pins();
        if (set.contains(conversacionId)) {
            set.remove(conversacionId);
        } else {
            set.add(conversacionId);
        }
        prefs.edit().putStringSet(PINS, set).apply();
    }

    public boolean soundEnabled() {
        return prefs.getBoolean(SOUND, true);
    }

    public void setSoundEnabled(boolean value) {
        prefs.edit().putBoolean(SOUND, value).apply();
    }

    public boolean vibrateEnabled() {
        return prefs.getBoolean(VIBRATE, true);
    }

    public void setVibrateEnabled(boolean value) {
        prefs.edit().putBoolean(VIBRATE, value).apply();
    }

    public boolean enterToSend() {
        return prefs.getBoolean(ENTER_SEND, false);
    }

    public void setEnterToSend(boolean value) {
        prefs.edit().putBoolean(ENTER_SEND, value).apply();
    }
}
