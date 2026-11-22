package com.example.fakewhatsapp.supabase;

import com.example.fakewhatsapp.BuildConfig;

public final class SupabaseConfig {
    private SupabaseConfig() {
    }

    public static boolean enabled() {
        return url().length() > 8 && anonKey().length() > 20;
    }

    public static String url() {
        String raw = BuildConfig.SUPABASE_URL == null ? "" : BuildConfig.SUPABASE_URL.trim();
        while (raw.endsWith("/")) {
            raw = raw.substring(0, raw.length() - 1);
        }
        return raw;
    }

    public static String anonKey() {
        return BuildConfig.SUPABASE_ANON_KEY == null ? "" : BuildConfig.SUPABASE_ANON_KEY.trim();
    }

    public static String rest(String path) {
        return url() + "/rest/v1/" + path;
    }

    public static String auth(String path) {
        return url() + "/auth/v1/" + path;
    }

    public static String realtimeWs() {
        String host = url().replace("https://", "wss://").replace("http://", "ws://");
        return host + "/realtime/v1/websocket?apikey=" + anonKey() + "&vsn=1.0.0";
    }
}
