package com.example.fakewhatsapp.auth;

import android.content.Context;
import android.content.SharedPreferences;

public final class SessionManager {
    private static final String PREFS = "sesion";
    private static final String TOKEN = "jwt";
    private static final String REFRESH = "refresh";
    private static final String USER_ID = "user_id";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void save(String token) {
        prefs.edit().putString(TOKEN, token).apply();
    }

    public void saveCloud(String accessToken, String refreshToken, String userId) {
        prefs.edit()
                .putString(TOKEN, accessToken)
                .putString(REFRESH, refreshToken)
                .putString(USER_ID, userId)
                .apply();
    }

    public String token() {
        return prefs.getString(TOKEN, null);
    }

    public String refresh() {
        return prefs.getString(REFRESH, null);
    }

    public String userId() {
        return prefs.getString(USER_ID, null);
    }

    public void clear() {
        prefs.edit().clear().apply();
    }
}
