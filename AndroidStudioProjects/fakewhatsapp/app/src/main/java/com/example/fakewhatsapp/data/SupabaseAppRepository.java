package com.example.fakewhatsapp.data;

import android.content.Context;
import android.os.Build;
import android.util.Log;

import com.example.fakewhatsapp.auth.SessionManager;
import com.example.fakewhatsapp.supabase.RealtimeClient;
import com.example.fakewhatsapp.supabase.SupabaseApi;
import com.example.fakewhatsapp.util.Tasks;
import com.example.fakewhatsapp.util.Textos;
import com.example.fakewhatsapp.util.TimeFormat;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Backend Supabase: Auth + PostgreSQL + Realtime (fases 5-8 en la nube). */
public class SupabaseAppRepository {
    public static final String ERROR_SESION = "sesion";
    private static final String TAG = "WhatsApp2Cloud";

    private final Context context;
    private final SessionManager session;
    private final SupabaseApi api = new SupabaseApi();
    private final RealtimeClient realtime = new RealtimeClient();
    private final Map<String, RepoListener> listeners = new ConcurrentHashMap<>();

    public SupabaseAppRepository(Context context) {
        this.context = context.getApplicationContext();
        this.session = new SessionManager(context);
    }

    public interface SendListener {
        void onSent();

        void onReply();

        void onError(String message);
    }

    public boolean isCloud() {
        return true;
    }

    public void addListener(String key, RepoListener listener) {
        listeners.put(key, listener);
        ensureRealtime();
    }

    public void removeListener(String key) {
        listeners.remove(key);
        if (listeners.isEmpty()) {
            realtime.disconnect();
        }
    }

    public void ensureReady(Runnable onReady) {
        Tasks.io(() -> {
            try {
                if (session.token() != null) {
                    refreshIfNeeded();
                    ensureRealtime();
                    tocarPresencia();
                }
            } catch (Exception e) {
                Log.e(TAG, "ready", e);
            }
            Tasks.ui(onReady);
        });
    }

    public void restaurar(Callback<Perfil> callback) {
        Tasks.io(() -> {
            try {
                Perfil perfil = cargarYo();
                if (perfil == null) {
                    Tasks.ui(() -> callback.onError(ERROR_SESION));
                    return;
                }
                ensureRealtime();
                tocarPresencia();
                Tasks.ui(() -> callback.onSuccess(perfil));
            } catch (Exception e) {
                Log.e(TAG, "restaurar", e);
                session.clear();
                Tasks.ui(() -> callback.onError(ERROR_SESION));
            }
        });
    }

    public void entrar(String correo, String password, Callback<Perfil> callback) {
        Tasks.io(() -> {
            try {
                JSONObject body = new JSONObject()
                        .put("email", Textos.correo(correo))
                        .put("password", password);
                JSONObject auth = api.authPost("token?grant_type=password", body);
                guardarAuth(auth);
                ensurePerfil();
                Perfil perfil = cargarYo();
                registrarDispositivo();
                tocarPresencia();
                ensureRealtime();
                Tasks.ui(() -> callback.onSuccess(perfil));
            } catch (Exception e) {
                Log.e(TAG, "entrar", e);
                Tasks.ui(() -> callback.onError(limpiar(e.getMessage(), "Correo o contraseña incorrectos")));
            }
        });
    }

    public void registrar(String correo, String password, Callback<Perfil> callback) {
        Tasks.io(() -> {
            try {
                String email = Textos.correo(correo);
                if (!Textos.correoValido(email) || password.length() < Textos.MIN_PASSWORD) {
                    Tasks.ui(() -> callback.onError("Revisa el correo y la contraseña"));
                    return;
                }
                JSONObject body = new JSONObject()
                        .put("email", email)
                        .put("password", password);
                JSONObject auth = api.authPost("signup", body);
                if (auth.has("access_token")) {
                    guardarAuth(auth);
                } else {
                    // Algunos proyectos exigen confirmar email: intenta login directo
                    auth = api.authPost("token?grant_type=password",
                            new JSONObject().put("email", email).put("password", password));
                    guardarAuth(auth);
                }
                ensurePerfil();
                Perfil perfil = cargarYo();
                registrarDispositivo();
                ensureRealtime();
                Tasks.ui(() -> callback.onSuccess(perfil));
            } catch (Exception e) {
                Log.e(TAG, "registrar", e);
                Tasks.ui(() -> callback.onError(limpiar(e.getMessage(), "No se pudo crear la cuenta")));
            }
        });
    }

    public void pedirCodigo(String correo, Callback<String> callback) {
        Tasks.io(() -> {
            try {
                JSONObject body = new JSONObject().put("email", Textos.correo(correo));
                api.authPost("recover", body);
                Tasks.ui(() -> callback.onSuccess("EMAIL"));
            } catch (Exception e) {
                Tasks.ui(() -> callback.onError(limpiar(e.getMessage(), "No se pudo enviar el correo")));
            }
        });
    }

    public void restablecer(String correo, String codigo, String password, Callback<Void> callback) {
        Tasks.io(() -> {
            try {
                JSONObject body = new JSONObject()
                        .put("email", Textos.correo(correo))
                        .put("token", codigo.trim())
                        .put("type", "recovery");
                JSONObject auth = api.authPost("verify", body);
                guardarAuth(auth);
                actualizarPassword(password);
                Tasks.ui(() -> callback.onSuccess(null));
            } catch (Exception e) {
                Tasks.ui(() -> callback.onError(
                        "Con Supabase la recuperación llega por correo. Usa el código OTP del email."));
            }
        });
    }

    private void actualizarPassword(String password) throws Exception {
        JSONObject body = new JSONObject().put("password", password);
        okhttp3.OkHttpClient client = new okhttp3.OkHttpClient();
        okhttp3.Request request = new okhttp3.Request.Builder()
                .url(com.example.fakewhatsapp.supabase.SupabaseConfig.auth("user"))
                .header("apikey", com.example.fakewhatsapp.supabase.SupabaseConfig.anonKey())
                .header("Authorization", "Bearer " + token())
                .header("Content-Type", "application/json")
                .method("PUT", okhttp3.RequestBody.create(body.toString(),
                        okhttp3.MediaType.get("application/json")))
                .build();
        try (okhttp3.Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new java.io.IOException("password");
            }
        }
    }

    public void perfilActual(Callback<Perfil> callback) {
        Tasks.io(() -> {
            try {
                Perfil perfil = cargarYo();
                if (perfil == null) {
                    Tasks.ui(() -> callback.onError(ERROR_SESION));
                } else {
                    tocarPresencia();
                    Tasks.ui(() -> callback.onSuccess(perfil));
                }
            } catch (Exception e) {
                Tasks.ui(() -> callback.onError(ERROR_SESION));
            }
        });
    }

    public void guardarPerfil(String nombre, String estado, String foto, Callback<Perfil> callback) {
        Tasks.io(() -> {
            try {
                String uid = userId();
                if (uid == null) {
                    Tasks.ui(() -> callback.onError(ERROR_SESION));
                    return;
                }
                JSONObject body = new JSONObject()
                        .put("nombre", nombre.trim())
                        .put("estado", estado == null ? "" : estado.trim());
                if (foto != null) {
                    body.put("foto_url", foto);
                }
                api.rest("PATCH", "perfiles?id=eq." + uid, token(), body.toString(), "return=representation");
                Perfil perfil = cargarYo();
                Tasks.ui(() -> callback.onSuccess(perfil));
            } catch (Exception e) {
                Tasks.ui(() -> callback.onError(limpiar(e.getMessage(), "No se pudo guardar el perfil")));
            }
        });
    }

    public void chats(String query, Callback<List<ConversacionResumen>> callback) {
        Tasks.io(() -> {
            try {
                String yo = userId();
                if (yo == null) {
                    Tasks.ui(() -> callback.onError(ERROR_SESION));
                    return;
                }
                JSONArray miembros = api.restArray("GET",
                        "conversaciones_miembros?perfil_id=eq." + yo + "&select=conversacion_id",
                        token(), null, null);
                List<ConversacionResumen> out = new ArrayList<>();
                String q = Textos.busqueda(query).toLowerCase(Locale.ROOT);
                for (int i = 0; i < miembros.length(); i++) {
                    String convId = miembros.getJSONObject(i).getString("conversacion_id");
                    ConversacionResumen row = resumenDe(convId, yo);
                    if (row == null) {
                        continue;
                    }
                    if (!q.isEmpty()) {
                        String haystack = (row.titulo + " " + nullToEmpty(row.ultimoMensaje)).toLowerCase(Locale.ROOT);
                        if (!haystack.contains(q)) {
                            continue;
                        }
                    }
                    out.add(row);
                }
                Collections.sort(out, (a, b) -> Long.compare(b.hora, a.hora));
                Tasks.ui(() -> callback.onSuccess(out));
            } catch (Exception e) {
                Log.e(TAG, "chats", e);
                Tasks.ui(() -> callback.onError(limpiar(e.getMessage(), "No se pudieron cargar los chats")));
            }
        });
    }

    public void contactos(String query, Callback<List<Perfil>> callback) {
        Tasks.io(() -> {
            try {
                String yo = userId();
                if (yo == null) {
                    Tasks.ui(() -> callback.onError(ERROR_SESION));
                    return;
                }
                JSONArray rows = api.restArray("GET",
                        "perfiles?id=neq." + yo + "&select=*&order=nombre.asc",
                        token(), null, null);
                String q = Textos.busqueda(query).toLowerCase(Locale.ROOT);
                List<Perfil> out = new ArrayList<>();
                for (int i = 0; i < rows.length(); i++) {
                    Perfil p = parsePerfil(rows.getJSONObject(i));
                    if (!q.isEmpty()) {
                        String hay = (p.nombre + " " + p.correo).toLowerCase(Locale.ROOT);
                        if (!hay.contains(q)) {
                            continue;
                        }
                    }
                    out.add(p);
                }
                Tasks.ui(() -> callback.onSuccess(out));
            } catch (Exception e) {
                Tasks.ui(() -> callback.onError(limpiar(e.getMessage(), "No se pudieron cargar los contactos")));
            }
        });
    }

    public void abrirConversacion(String otroId, Callback<String> callback) {
        Tasks.io(() -> {
            try {
                if (userId() == null) {
                    Tasks.ui(() -> callback.onError(ERROR_SESION));
                    return;
                }
                String raw = api.rest("POST", "rpc/abrir_conversacion", token(),
                        new JSONObject().put("otro", otroId).toString(), null);
                String id = raw == null ? "" : raw.trim().replace("\"", "");
                if (id.isEmpty() || "null".equals(id)) {
                    id = crearIndividualManual(otroId);
                }
                String finalId = id;
                Tasks.ui(() -> callback.onSuccess(finalId));
            } catch (Exception e) {
                Log.e(TAG, "abrir", e);
                try {
                    String id = crearIndividualManual(otroId);
                    Tasks.ui(() -> callback.onSuccess(id));
                } catch (Exception e2) {
                    Tasks.ui(() -> callback.onError("No se pudo abrir el chat"));
                }
            }
        });
    }

    public void mensajes(String conversacionId, Callback<List<Mensaje>> callback) {
        Tasks.io(() -> {
            try {
                String yo = userId();
                if (yo == null) {
                    Tasks.ui(() -> callback.onError(ERROR_SESION));
                    return;
                }
                // Al abrir: marcar recibidos/leídos de otros
                JSONObject patch = new JSONObject().put("estado", MessageStatus.LEIDO);
                api.rest("PATCH",
                        "mensajes?conversacion_id=eq." + conversacionId
                                + "&emisor_id=neq." + yo
                                + "&estado=neq." + MessageStatus.LEIDO,
                        token(), patch.toString(), null);

                // Los míos pasan a recibido si el otro ya entró (best-effort al cargar)
                JSONArray rows = api.restArray("GET",
                        "mensajes?conversacion_id=eq." + conversacionId
                                + "&eliminado=eq.false&select=*&order=enviado_en.asc",
                        token(), null, null);
                List<Mensaje> lista = new ArrayList<>();
                for (int i = 0; i < rows.length(); i++) {
                    lista.add(parseMensaje(rows.getJSONObject(i)));
                }
                Tasks.ui(() -> {
                    callback.onSuccess(lista);
                    emitChats();
                });
            } catch (Exception e) {
                Tasks.ui(() -> callback.onError(limpiar(e.getMessage(), "No se pudieron cargar los mensajes")));
            }
        });
    }

    public void enviar(String conversacionId, String texto, SendListener listener) {
        Tasks.io(() -> {
            try {
                String yo = userId();
                if (yo == null) {
                    Tasks.ui(() -> listener.onError(ERROR_SESION));
                    return;
                }
                String limpio = texto == null ? "" : texto.trim();
                if (limpio.isEmpty()) {
                    return;
                }
                if (limpio.length() > 2000) {
                    limpio = limpio.substring(0, 2000);
                }
                setEscribiendoSync(conversacionId, false);
                JSONObject body = new JSONObject()
                        .put("id", UUID.randomUUID().toString())
                        .put("conversacion_id", conversacionId)
                        .put("emisor_id", yo)
                        .put("contenido", limpio)
                        .put("tipo", "texto")
                        .put("estado", MessageStatus.ENVIADO);
                api.rest("POST", "mensajes", token(), body.toString(), "return=minimal");
                api.rest("PATCH", "conversaciones?id=eq." + conversacionId, token(),
                        new JSONObject().put("actualizado_en", nowIso()).toString(), null);
                Tasks.ui(() -> {
                    listener.onSent();
                    emitMensajes(conversacionId);
                    emitChats();
                });
            } catch (Exception e) {
                Log.e(TAG, "enviar", e);
                Tasks.ui(() -> listener.onError(limpiar(e.getMessage(), "No se pudo enviar el mensaje")));
            }
        });
    }

    public void setEscribiendo(String conversacionId, boolean escribiendo) {
        Tasks.io(() -> {
            try {
                setEscribiendoSync(conversacionId, escribiendo);
            } catch (Exception e) {
                Log.e(TAG, "typing", e);
            }
        });
    }

    public void presencia(String perfilId, Callback<Perfil> callback) {
        Tasks.io(() -> {
            try {
                JSONObject row = api.restObject("GET", "perfiles?id=eq." + perfilId + "&select=*",
                        token(), null, null);
                if (row == null) {
                    Tasks.ui(() -> callback.onError("no"));
                } else {
                    Perfil p = parsePerfil(row);
                    Tasks.ui(() -> callback.onSuccess(p));
                }
            } catch (Exception e) {
                Tasks.ui(() -> callback.onError("no"));
            }
        });
    }

    public void reaccionar(String mensajeId, String emoji, Callback<Void> callback) {
        Tasks.io(() -> {
            try {
                if (userId() == null) {
                    Tasks.ui(() -> callback.onError(ERROR_SESION));
                    return;
                }
                JSONObject row = api.restObject("GET", "mensajes?id=eq." + mensajeId + "&select=*",
                        token(), null, null);
                if (row == null) {
                    Tasks.ui(() -> callback.onError("Mensaje no encontrado"));
                    return;
                }
                String actualEmoji = row.optString("reaccion", "");
                String nueva = emoji != null && emoji.equals(actualEmoji) ? "" : (emoji == null ? "" : emoji);
                api.rest("PATCH", "mensajes?id=eq." + mensajeId, token(),
                        new JSONObject().put("reaccion", nueva).toString(), null);
                String conv = row.optString("conversacion_id");
                Tasks.ui(() -> {
                    callback.onSuccess(null);
                    emitMensajes(conv);
                });
            } catch (Exception e) {
                Tasks.ui(() -> callback.onError("No se pudo reaccionar"));
            }
        });
    }

    public void eliminarMensaje(String mensajeId, Callback<Void> callback) {
        Tasks.io(() -> {
            try {
                String yo = userId();
                if (yo == null) {
                    Tasks.ui(() -> callback.onError(ERROR_SESION));
                    return;
                }
                JSONObject row = api.restObject("GET", "mensajes?id=eq." + mensajeId + "&select=*",
                        token(), null, null);
                if (row == null) {
                    Tasks.ui(() -> callback.onError("Mensaje no encontrado"));
                    return;
                }
                if (!yo.equals(row.optString("emisor_id"))) {
                    Tasks.ui(() -> callback.onError("Solo puedes borrar tus mensajes"));
                    return;
                }
                JSONObject body = new JSONObject()
                        .put("eliminado", true)
                        .put("contenido", "")
                        .put("reaccion", "");
                api.rest("PATCH", "mensajes?id=eq." + mensajeId, token(), body.toString(), null);
                String conv = row.optString("conversacion_id");
                Tasks.ui(() -> {
                    callback.onSuccess(null);
                    emitMensajes(conv);
                    emitChats();
                });
            } catch (Exception e) {
                Tasks.ui(() -> callback.onError("No se pudo borrar el mensaje"));
            }
        });
    }

    public void eliminarConversacion(String id, Callback<Void> callback) {
        Tasks.io(() -> {
            try {
                api.rest("DELETE", "conversaciones?id=eq." + id, token(), null, null);
                Tasks.ui(() -> {
                    callback.onSuccess(null);
                    emitChats();
                });
            } catch (Exception e) {
                Tasks.ui(() -> callback.onError("No se pudo borrar el chat"));
            }
        });
    }

    public void cerrarSesion(Runnable done) {
        Tasks.io(() -> {
            try {
                setEscribiendoSync(null, false);
                tocarPresencia();
                if (session.token() != null) {
                    try {
                        api.authPost("logout", new JSONObject());
                    } catch (Exception ignored) {
                    }
                }
            } catch (Exception e) {
                Log.e(TAG, "logout", e);
            }
            realtime.disconnect();
            session.clear();
            Tasks.ui(done);
        });
    }

    private void setEscribiendoSync(String conversacionId, boolean escribiendo) throws Exception {
        String uid = userId();
        if (uid == null) {
            return;
        }
        JSONObject body = new JSONObject();
        if (escribiendo && conversacionId != null) {
            body.put("escribiendo_conversacion_id", conversacionId);
        } else {
            body.put("escribiendo_conversacion_id", JSONObject.NULL);
        }
        api.rest("PATCH", "perfiles?id=eq." + uid, token(), body.toString(), null);
    }

    private void ensureRealtime() {
        String access = token();
        if (access == null) {
            return;
        }
        realtime.setAccessToken(access);
        realtime.addListener("repo", new RealtimeClient.Listener() {
            @Override
            public void onMensajeChange(String event, JSONObject row) {
                String conv = row.optString("conversacion_id");
                // Si me llega un mensaje de otro, márcalo recibido
                Tasks.io(() -> {
                    try {
                        String yo = userId();
                        if (yo != null && !yo.equals(row.optString("emisor_id"))) {
                            String estado = row.optString("estado", MessageStatus.ENVIADO);
                            if (MessageStatus.ENVIADO.equals(estado) || estado.isEmpty()) {
                                api.rest("PATCH", "mensajes?id=eq." + row.optString("id"),
                                        token(),
                                        new JSONObject().put("estado", MessageStatus.RECIBIDO).toString(),
                                        null);
                            }
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "ack", e);
                    }
                    Tasks.ui(() -> {
                        emitMensajes(conv);
                        emitChats();
                    });
                });
            }

            @Override
            public void onPerfilChange(String event, JSONObject row) {
                Perfil p = parsePerfil(row);
                emitPresencia(p);
                emitChats();
            }
        });
        realtime.connect(access);
    }

    private ConversacionResumen resumenDe(String convId, String yo) throws Exception {
        JSONArray miembros = api.restArray("GET",
                "conversaciones_miembros?conversacion_id=eq." + convId + "&select=perfil_id",
                token(), null, null);
        String otroId = null;
        for (int i = 0; i < miembros.length(); i++) {
            String pid = miembros.getJSONObject(i).getString("perfil_id");
            if (!yo.equals(pid)) {
                otroId = pid;
                break;
            }
        }
        if (otroId == null) {
            return null;
        }
        JSONObject perfil = api.restObject("GET", "perfiles?id=eq." + otroId + "&select=*", token(), null, null);
        if (perfil == null) {
            return null;
        }
        JSONArray last = api.restArray("GET",
                "mensajes?conversacion_id=eq." + convId
                        + "&eliminado=eq.false&select=*&order=enviado_en.desc&limit=1",
                token(), null, null);
        JSONArray unread = api.restArray("GET",
                "mensajes?conversacion_id=eq." + convId
                        + "&emisor_id=neq." + yo
                        + "&estado=neq.leido&eliminado=eq.false&select=id",
                token(), null, null);
        ConversacionResumen r = new ConversacionResumen();
        r.conversacionId = convId;
        r.otroPerfilId = otroId;
        Perfil p = parsePerfil(perfil);
        r.titulo = p.visible();
        r.fotoUri = p.fotoUri;
        r.estado = p.estado;
        r.ultimaConexion = p.ultimaConexion;
        if (last.length() > 0) {
            Mensaje m = parseMensaje(last.getJSONObject(0));
            r.ultimoMensaje = m.contenido;
            r.hora = m.enviadoEn;
        }
        r.noLeidos = unread.length();
        return r;
    }

    private String crearIndividualManual(String otroId) throws Exception {
        String yo = userId();
        // buscar existente
        JSONArray mis = api.restArray("GET",
                "conversaciones_miembros?perfil_id=eq." + yo + "&select=conversacion_id",
                token(), null, null);
        for (int i = 0; i < mis.length(); i++) {
            String cid = mis.getJSONObject(i).getString("conversacion_id");
            JSONArray otros = api.restArray("GET",
                    "conversaciones_miembros?conversacion_id=eq." + cid + "&perfil_id=eq." + otroId + "&select=id",
                    token(), null, null);
            if (otros.length() > 0) {
                return cid;
            }
        }
        String cid = UUID.randomUUID().toString();
        api.rest("POST", "conversaciones", token(),
                new JSONObject().put("id", cid).put("tipo", "individual").toString(),
                "return=minimal");
        api.rest("POST", "conversaciones_miembros", token(),
                new JSONObject().put("conversacion_id", cid).put("perfil_id", yo).toString(),
                "return=minimal");
        api.rest("POST", "conversaciones_miembros", token(),
                new JSONObject().put("conversacion_id", cid).put("perfil_id", otroId).toString(),
                "return=minimal");
        return cid;
    }

    private void ensurePerfil() throws Exception {
        String uid = userId();
        JSONObject existing = api.restObject("GET", "perfiles?id=eq." + uid + "&select=id", token(), null, null);
        if (existing != null) {
            return;
        }
        JSONObject user = api.authGet("user", token());
        String email = user.optString("email", "");
        JSONObject body = new JSONObject()
                .put("id", uid)
                .put("correo", email.toLowerCase(Locale.ROOT))
                .put("nombre", "")
                .put("estado", "");
        api.rest("POST", "perfiles", token(), body.toString(), "return=minimal");
    }

    private void registrarDispositivo() {
        try {
            JSONObject body = new JSONObject()
                    .put("perfil_id", userId())
                    .put("token_jwt", token())
                    .put("plataforma", Build.MANUFACTURER + " " + Build.MODEL)
                    .put("activo", true);
            api.rest("POST", "dispositivos", token(), body.toString(), "return=minimal");
        } catch (Exception e) {
            Log.e(TAG, "device", e);
        }
    }

    private void tocarPresencia() {
        try {
            String uid = userId();
            if (uid == null) {
                return;
            }
            api.rest("PATCH", "perfiles?id=eq." + uid, token(),
                    new JSONObject().put("ultima_conexion", nowIso()).toString(), null);
        } catch (Exception e) {
            Log.e(TAG, "presence", e);
        }
    }

    private void refreshIfNeeded() {
        // lightweight: auth get user validates token
        try {
            if (token() != null) {
                api.authGet("user", token());
            }
        } catch (Exception e) {
            String refresh = session.refresh();
            if (refresh == null) {
                session.clear();
                return;
            }
            try {
                JSONObject body = new JSONObject().put("refresh_token", refresh);
                JSONObject auth = api.authPost("token?grant_type=refresh_token", body);
                guardarAuth(auth);
            } catch (Exception e2) {
                session.clear();
            }
        }
    }

    private void guardarAuth(JSONObject auth) throws Exception {
        String access = auth.getString("access_token");
        String refresh = auth.optString("refresh_token", session.refresh());
        JSONObject user = auth.optJSONObject("user");
        String uid;
        if (user != null) {
            uid = user.getString("id");
        } else {
            uid = api.authGet("user", access).getString("id");
        }
        session.saveCloud(access, refresh, uid);
    }

    private Perfil cargarYo() throws Exception {
        refreshIfNeeded();
        String uid = userId();
        if (uid == null || token() == null) {
            return null;
        }
        ensurePerfil();
        JSONObject row = api.restObject("GET", "perfiles?id=eq." + uid + "&select=*", token(), null, null);
        return row == null ? null : parsePerfil(row);
    }

    private Perfil parsePerfil(JSONObject row) {
        Perfil p = new Perfil();
        p.id = row.optString("id");
        p.correo = row.optString("correo");
        p.nombre = row.optString("nombre");
        p.fotoUri = row.isNull("foto_url") ? null : row.optString("foto_url", null);
        p.estado = row.optString("estado", "");
        p.ultimaConexion = TimeFormat.parseIso(row.optString("ultima_conexion", ""));
        p.escribiendoConversacionId = row.isNull("escribiendo_conversacion_id")
                ? null
                : row.optString("escribiendo_conversacion_id", null);
        p.creadoEn = TimeFormat.parseIso(row.optString("creado_en", ""));
        return p;
    }

    private Mensaje parseMensaje(JSONObject row) {
        Mensaje m = new Mensaje();
        m.id = row.optString("id");
        m.conversacionId = row.optString("conversacion_id");
        m.emisorId = row.optString("emisor_id");
        m.contenido = row.optString("contenido");
        m.tipo = row.optString("tipo", "texto");
        m.estado = MessageStatus.normalize(row.optString("estado", MessageStatus.ENVIADO));
        m.enviadoEn = TimeFormat.parseIso(row.optString("enviado_en", ""));
        m.reaccion = row.optString("reaccion", "");
        m.eliminado = row.optBoolean("eliminado", false);
        return m;
    }

    private String token() {
        return session.token();
    }

    private String userId() {
        return session.userId();
    }

    private static String nowIso() {
        return new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
                .format(new java.util.Date(System.currentTimeMillis()));
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }

    private static String limpiar(String msg, String fallback) {
        if (msg == null || msg.trim().isEmpty()) {
            return fallback;
        }
        if (msg.toLowerCase(Locale.ROOT).contains("invalid login")) {
            return "Correo o contraseña incorrectos";
        }
        return msg;
    }

    private void emitMensajes(String conversacionId) {
        for (RepoListener listener : listeners.values()) {
            listener.onMensajesCambiaron(conversacionId);
        }
    }

    private void emitChats() {
        for (RepoListener listener : listeners.values()) {
            listener.onChatsCambiaron();
        }
    }

    private void emitPresencia(Perfil perfil) {
        for (RepoListener listener : listeners.values()) {
            listener.onPerfilPresencia(perfil);
        }
    }
}
