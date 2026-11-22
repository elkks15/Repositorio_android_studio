package com.example.fakewhatsapp.supabase;

import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

public final class SupabaseApi {
    private static final String TAG = "SupabaseApi";
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private final OkHttpClient http = new OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build();

    public JSONObject authPost(String path, JSONObject body) throws IOException {
        Request request = new Request.Builder()
                .url(SupabaseConfig.auth(path))
                .header("apikey", SupabaseConfig.anonKey())
                .header("Content-Type", "application/json")
                .post(RequestBody.create(body.toString(), JSON))
                .build();
        return asObject(execute(request));
    }

    public JSONObject authGet(String path, String accessToken) throws IOException {
        Request request = new Request.Builder()
                .url(SupabaseConfig.auth(path))
                .header("apikey", SupabaseConfig.anonKey())
                .header("Authorization", "Bearer " + accessToken)
                .get()
                .build();
        return asObject(execute(request));
    }

    public String rest(String method, String pathAndQuery, String accessToken, String body, String prefer)
            throws IOException {
        Request.Builder builder = new Request.Builder()
                .url(SupabaseConfig.rest(pathAndQuery))
                .header("apikey", SupabaseConfig.anonKey())
                .header("Authorization", "Bearer " + accessToken)
                .header("Content-Type", "application/json");
        if (prefer != null) {
            builder.header("Prefer", prefer);
        }
        RequestBody requestBody = body == null ? null : RequestBody.create(body, JSON);
        switch (method) {
            case "GET":
                builder.get();
                break;
            case "POST":
                builder.post(requestBody == null ? RequestBody.create("{}", JSON) : requestBody);
                break;
            case "PATCH":
                builder.patch(requestBody == null ? RequestBody.create("{}", JSON) : requestBody);
                break;
            case "DELETE":
                builder.delete(requestBody);
                break;
            default:
                throw new IllegalArgumentException(method);
        }
        return execute(builder.build());
    }

    public JSONArray restArray(String method, String path, String token, String body, String prefer)
            throws IOException {
        String raw = rest(method, path, token, body, prefer);
        if (raw == null || raw.isEmpty() || "null".equals(raw)) {
            return new JSONArray();
        }
        if (raw.trim().startsWith("[")) {
            try {
                return new JSONArray(raw);
            } catch (Exception e) {
                throw new IOException("JSON array inválido", e);
            }
        }
        try {
            return new JSONArray().put(new JSONObject(raw));
        } catch (Exception e) {
            throw new IOException("JSON inválido", e);
        }
    }

    public JSONObject restObject(String method, String path, String token, String body, String prefer)
            throws IOException {
        JSONArray array = restArray(method, path, token, body, prefer);
        if (array.length() == 0) {
            return null;
        }
        try {
            return array.getJSONObject(0);
        } catch (Exception e) {
            throw new IOException("objeto", e);
        }
    }

    public JSONObject rpc(String name, JSONObject args, String token) throws IOException {
        String raw = rest("POST", "rpc/" + name, token, args.toString(), "return=representation");
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        try {
            String trim = raw.trim();
            if (trim.startsWith("\"")) {
                return new JSONObject().put("value", trim.substring(1, trim.length() - 1));
            }
            if (trim.startsWith("{")) {
                return new JSONObject(trim);
            }
            if (trim.startsWith("[")) {
                JSONArray arr = new JSONArray(trim);
                return arr.length() == 0 ? null : arr.getJSONObject(0);
            }
            return new JSONObject().put("value", trim.replace("\"", ""));
        } catch (Exception e) {
            throw new IOException("rpc " + name, e);
        }
    }

    private String execute(Request request) throws IOException {
        try (Response response = http.newCall(request).execute()) {
            ResponseBody body = response.body();
            String text = body == null ? "" : body.string();
            if (!response.isSuccessful()) {
                Log.e(TAG, response.code() + " " + text);
                throw new IOException(mensajeError(text, response.code()));
            }
            return text;
        }
    }

    private static JSONObject asObject(String raw) throws IOException {
        try {
            return new JSONObject(raw);
        } catch (Exception e) {
            throw new IOException("JSON auth", e);
        }
    }

    private static String mensajeError(String body, int code) {
        try {
            JSONObject json = new JSONObject(body);
            if (json.has("error_description")) {
                return json.optString("error_description");
            }
            if (json.has("msg")) {
                return json.optString("msg");
            }
            if (json.has("message")) {
                return json.optString("message");
            }
            if (json.has("error")) {
                return json.optString("error");
            }
        } catch (Exception ignored) {
        }
        return "Error de red (" + code + ")";
    }
}
