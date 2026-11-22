package com.example.fakewhatsapp.supabase;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

/**
 * Cliente Phoenix/Realtime de Supabase.
 * Se suscribe a postgres_changes de la tabla mensajes (y perfiles para tipado / última conexión).
 */
public final class RealtimeClient {
    public interface Listener {
        void onMensajeChange(String event, JSONObject row);

        void onPerfilChange(String event, JSONObject row);
    }

    private static final String TAG = "Realtime";
    private final OkHttpClient http = new OkHttpClient.Builder()
            .pingInterval(20, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .build();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final AtomicInteger refs = new AtomicInteger(1);
    private final Map<String, Listener> listeners = new ConcurrentHashMap<>();

    private WebSocket socket;
    private String accessToken;
    private boolean joinedMensajes;
    private boolean joinedPerfiles;
    private final Runnable heartbeat = new Runnable() {
        @Override
        public void run() {
            if (socket != null) {
                send("phoenix", "heartbeat", new JSONObject());
                main.postDelayed(this, 25_000);
            }
        }
    };

    public synchronized void connect(String accessToken) {
        this.accessToken = accessToken;
        if (!SupabaseConfig.enabled()) {
            return;
        }
        disconnectSocket();
        Request request = new Request.Builder().url(SupabaseConfig.realtimeWs()).build();
        socket = http.newWebSocket(request, new WebSocketListener() {
            @Override
            public void onOpen(WebSocket webSocket, Response response) {
                joinedMensajes = false;
                joinedPerfiles = false;
                joinTables();
                main.post(heartbeat);
            }

            @Override
            public void onMessage(WebSocket webSocket, String text) {
                handle(text);
            }

            @Override
            public void onClosing(WebSocket webSocket, int code, String reason) {
                webSocket.close(1000, null);
            }

            @Override
            public void onFailure(WebSocket webSocket, Throwable t, Response response) {
                Log.e(TAG, "ws fail", t);
                main.postDelayed(() -> connect(RealtimeClient.this.accessToken), 3000);
            }
        });
    }

    public void setAccessToken(String token) {
        this.accessToken = token;
    }

    public void addListener(String key, Listener listener) {
        listeners.put(key, listener);
    }

    public void removeListener(String key) {
        listeners.remove(key);
    }

    public synchronized void disconnect() {
        listeners.clear();
        disconnectSocket();
    }

    private void disconnectSocket() {
        main.removeCallbacks(heartbeat);
        if (socket != null) {
            try {
                socket.close(1000, "bye");
            } catch (Exception ignored) {
            }
            socket = null;
        }
        joinedMensajes = false;
        joinedPerfiles = false;
    }

    private void joinTables() {
        join("mensajes");
        join("perfiles");
    }

    private void join(String table) {
        try {
            JSONObject filter = new JSONObject()
                    .put("event", "*")
                    .put("schema", "public")
                    .put("table", table);
            JSONObject config = new JSONObject()
                    .put("broadcast", new JSONObject().put("self", false))
                    .put("presence", new JSONObject().put("key", ""))
                    .put("postgres_changes", new JSONArray().put(filter));
            JSONObject payload = new JSONObject()
                    .put("config", config)
                    .put("access_token", accessToken == null ? "" : accessToken);
            send("realtime:public:" + table, "phx_join", payload);
        } catch (Exception e) {
            Log.e(TAG, "join " + table, e);
        }
    }

    private void send(String topic, String event, JSONObject payload) {
        if (socket == null) {
            return;
        }
        try {
            JSONObject msg = new JSONObject()
                    .put("topic", topic)
                    .put("event", event)
                    .put("payload", payload)
                    .put("ref", String.valueOf(refs.getAndIncrement()));
            socket.send(msg.toString());
        } catch (Exception e) {
            Log.e(TAG, "send", e);
        }
    }

    private void handle(String text) {
        try {
            JSONObject msg = new JSONObject(text);
            String event = msg.optString("event");
            String topic = msg.optString("topic");
            if ("phx_reply".equals(event)) {
                JSONObject payload = msg.optJSONObject("payload");
                if (payload != null && "ok".equals(payload.optString("status"))) {
                    if (topic.contains("mensajes")) {
                        joinedMensajes = true;
                    }
                    if (topic.contains("perfiles")) {
                        joinedPerfiles = true;
                    }
                }
                return;
            }
            if (!"postgres_changes".equals(event)) {
                return;
            }
            JSONObject payload = msg.optJSONObject("payload");
            if (payload == null) {
                return;
            }
            JSONObject data = payload.optJSONObject("data");
            if (data == null) {
                data = payload;
            }
            String table = data.optString("table", topic.contains("perfiles") ? "perfiles" : "mensajes");
            String type = data.optString("type", data.optString("eventType", "INSERT"));
            JSONObject record = data.optJSONObject("record");
            if (record == null) {
                record = data.optJSONObject("new");
            }
            if (record == null) {
                return;
            }
            JSONObject row = record;
            String change = type;
            main.post(() -> {
                for (Listener listener : listeners.values()) {
                    if ("perfiles".equals(table)) {
                        listener.onPerfilChange(change, row);
                    } else {
                        listener.onMensajeChange(change, row);
                    }
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "handle", e);
        }
    }

    public boolean isReady() {
        return joinedMensajes || joinedPerfiles;
    }
}
