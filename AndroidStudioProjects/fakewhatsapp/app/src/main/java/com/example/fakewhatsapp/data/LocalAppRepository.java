package com.example.fakewhatsapp.data;

import android.content.Context;
import android.database.sqlite.SQLiteConstraintException;
import android.os.Build;
import android.util.Log;

import com.example.fakewhatsapp.auth.JwtUtil;
import com.example.fakewhatsapp.auth.PasswordUtil;
import com.example.fakewhatsapp.auth.SessionManager;
import com.example.fakewhatsapp.util.Tasks;
import com.example.fakewhatsapp.util.Textos;

import java.security.SecureRandom;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Backend local Room (demo en un solo teléfono). */
public class LocalAppRepository {
    public static final String ERROR_SESION = "sesion";
    private static final String TAG = "WhatsApp2Local";
    private static final long CODIGO_MS = 15L * 60 * 1000;

    private final Context context;
    private final SessionManager session;
    private final Map<String, RepoListener> listeners = new ConcurrentHashMap<>();

    public LocalAppRepository(Context context) {
        this.context = context.getApplicationContext();
        this.session = new SessionManager(context);
    }

    public interface SendListener {
        void onSent();

        void onReply();

        void onError(String message);
    }

    public boolean isCloud() {
        return false;
    }

    public void addListener(String key, RepoListener listener) {
        listeners.put(key, listener);
    }

    public void removeListener(String key) {
        listeners.remove(key);
    }

    public void ensureReady(Runnable onReady) {
        Tasks.io(() -> {
            try {
                db();
            } catch (Exception e) {
                Log.e(TAG, "seed", e);
            }
            Tasks.ui(onReady);
        });
    }

    public void restaurar(Callback<Perfil> callback) {
        Tasks.io(() -> {
            try {
                Perfil perfil = actual();
                if (perfil == null) {
                    Tasks.ui(() -> callback.onError(ERROR_SESION));
                    return;
                }
                tocarPresencia(perfil.id);
                Tasks.ui(() -> callback.onSuccess(perfil));
            } catch (Exception e) {
                Log.e(TAG, "restaurar", e);
                Tasks.ui(() -> callback.onError(ERROR_SESION));
            }
        });
    }

    public void entrar(String correo, String password, Callback<Perfil> callback) {
        Tasks.io(() -> {
            try {
                String email = Textos.correo(correo);
                Perfil perfil = db().perfilDao().findByCorreo(email);
                if (perfil == null || !PasswordUtil.verify(password, perfil.contrasenaHash)) {
                    Tasks.ui(() -> callback.onError("Correo o contraseña incorrectos"));
                    return;
                }
                iniciarSesion(perfil);
                tocarPresencia(perfil.id);
                Tasks.ui(() -> callback.onSuccess(perfil));
            } catch (Exception e) {
                Log.e(TAG, "entrar", e);
                Tasks.ui(() -> callback.onError("No se pudo iniciar sesión"));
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
                if (db().perfilDao().findByCorreo(email) != null) {
                    Tasks.ui(() -> callback.onError("Ese correo ya está registrado"));
                    return;
                }
                Perfil perfil = new Perfil();
                perfil.id = UUID.randomUUID().toString();
                perfil.correo = email;
                perfil.contrasenaHash = PasswordUtil.hash(password);
                perfil.nombre = "";
                perfil.estado = "";
                perfil.creadoEn = System.currentTimeMillis();
                perfil.ultimaConexion = perfil.creadoEn;
                db().perfilDao().insert(perfil);
                iniciarSesion(perfil);
                Tasks.ui(() -> callback.onSuccess(perfil));
            } catch (SQLiteConstraintException e) {
                Tasks.ui(() -> callback.onError("Ese correo ya está registrado"));
            } catch (Exception e) {
                Log.e(TAG, "registrar", e);
                Tasks.ui(() -> callback.onError("No se pudo crear la cuenta"));
            }
        });
    }

    public void pedirCodigo(String correo, Callback<String> callback) {
        Tasks.io(() -> {
            try {
                Perfil perfil = db().perfilDao().findByCorreo(Textos.correo(correo));
                if (perfil == null) {
                    Tasks.ui(() -> callback.onError("No hay una cuenta con ese correo"));
                    return;
                }
                int numero = new SecureRandom().nextInt(1_000_000);
                String codigo = String.format(Locale.US, "%06d", numero);
                db().perfilDao().guardarCodigo(perfil.id, PasswordUtil.hash(codigo), System.currentTimeMillis() + CODIGO_MS);
                Tasks.ui(() -> callback.onSuccess(codigo));
            } catch (Exception e) {
                Log.e(TAG, "codigo", e);
                Tasks.ui(() -> callback.onError("No se pudo generar el código"));
            }
        });
    }

    public void restablecer(String correo, String codigo, String password, Callback<Void> callback) {
        Tasks.io(() -> {
            try {
                if (password.length() < Textos.MIN_PASSWORD) {
                    Tasks.ui(() -> callback.onError("La contraseña debe tener al menos 6 caracteres"));
                    return;
                }
                Perfil perfil = db().perfilDao().findByCorreo(Textos.correo(correo));
                if (perfil == null
                        || perfil.codigoRecuperacion == null
                        || perfil.codigoExpira < System.currentTimeMillis()
                        || !PasswordUtil.verify(codigo.trim(), perfil.codigoRecuperacion)) {
                    Tasks.ui(() -> callback.onError("El código no coincide o ya venció"));
                    return;
                }
                db().perfilDao().actualizarContrasena(perfil.id, PasswordUtil.hash(password));
                db().dispositivoDao().desactivarTodos(perfil.id);
                Tasks.ui(() -> callback.onSuccess(null));
            } catch (Exception e) {
                Log.e(TAG, "reset", e);
                Tasks.ui(() -> callback.onError("No se pudo cambiar la contraseña"));
            }
        });
    }

    public void perfilActual(Callback<Perfil> callback) {
        Tasks.io(() -> {
            try {
                Perfil perfil = actual();
                if (perfil == null) {
                    Tasks.ui(() -> callback.onError(ERROR_SESION));
                } else {
                    tocarPresencia(perfil.id);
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
                Perfil perfil = actual();
                if (perfil == null) {
                    Tasks.ui(() -> callback.onError(ERROR_SESION));
                    return;
                }
                perfil.nombre = nombre.trim();
                perfil.estado = estado == null ? "" : estado.trim();
                if (foto != null) {
                    perfil.fotoUri = foto;
                }
                db().perfilDao().update(perfil);
                Tasks.ui(() -> callback.onSuccess(perfil));
            } catch (Exception e) {
                Tasks.ui(() -> callback.onError("No se pudo guardar el perfil"));
            }
        });
    }

    public void chats(String query, Callback<List<ConversacionResumen>> callback) {
        Tasks.io(() -> {
            try {
                Perfil yo = actual();
                if (yo == null) {
                    Tasks.ui(() -> callback.onError(ERROR_SESION));
                    return;
                }
                List<ConversacionResumen> lista = db().conversacionDao().listar(yo.id, Textos.busqueda(query));
                Tasks.ui(() -> callback.onSuccess(lista));
            } catch (Exception e) {
                Tasks.ui(() -> callback.onError("No se pudieron cargar los chats"));
            }
        });
    }

    public void contactos(String query, Callback<List<Perfil>> callback) {
        Tasks.io(() -> {
            try {
                Perfil yo = actual();
                if (yo == null) {
                    Tasks.ui(() -> callback.onError(ERROR_SESION));
                    return;
                }
                List<Perfil> lista = db().perfilDao().buscar(yo.id, Textos.busqueda(query));
                Tasks.ui(() -> callback.onSuccess(lista));
            } catch (Exception e) {
                Tasks.ui(() -> callback.onError("No se pudieron cargar los contactos"));
            }
        });
    }

    public void abrirConversacion(String otroId, Callback<String> callback) {
        Tasks.io(() -> {
            try {
                Perfil yo = actual();
                if (yo == null) {
                    Tasks.ui(() -> callback.onError(ERROR_SESION));
                    return;
                }
                if (otroId == null || otroId.equals(yo.id)) {
                    Tasks.ui(() -> callback.onError("Elige a otra persona"));
                    return;
                }
                String existente = db().conversacionDao().buscarIndividual(yo.id, otroId);
                String id = existente != null ? existente : db().conversacionDao().crearIndividual(yo.id, otroId);
                Tasks.ui(() -> callback.onSuccess(id));
            } catch (Exception e) {
                Tasks.ui(() -> callback.onError("No se pudo abrir el chat"));
            }
        });
    }

    public void mensajes(String conversacionId, Callback<List<Mensaje>> callback) {
        Tasks.io(() -> {
            try {
                Perfil yo = actual();
                if (yo == null) {
                    Tasks.ui(() -> callback.onError(ERROR_SESION));
                    return;
                }
                // Al abrir el chat: recibidos → leídos
                db().mensajeDao().marcarLeidos(conversacionId, yo.id);
                List<Mensaje> lista = db().mensajeDao().listar(conversacionId);
                Tasks.ui(() -> {
                    callback.onSuccess(lista);
                    emitChats();
                });
            } catch (Exception e) {
                Tasks.ui(() -> callback.onError("No se pudieron cargar los mensajes"));
            }
        });
    }

    public void enviar(String conversacionId, String texto, SendListener listener) {
        Tasks.io(() -> {
            try {
                Perfil yo = actual();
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
                long ahora = System.currentTimeMillis();
                Mensaje mensaje = new Mensaje();
                mensaje.id = UUID.randomUUID().toString();
                mensaje.conversacionId = conversacionId;
                mensaje.emisorId = yo.id;
                mensaje.contenido = limpio;
                mensaje.tipo = "texto";
                mensaje.estado = MessageStatus.ENVIADO;
                mensaje.enviadoEn = ahora;
                db().mensajeDao().insert(mensaje);
                db().conversacionDao().tocar(conversacionId, ahora);
                setEscribiendo(conversacionId, false);
                Tasks.ui(() -> {
                    listener.onSent();
                    emitMensajes(conversacionId);
                    emitChats();
                });

                Perfil otro = db().perfilDao().otroDe(conversacionId, yo.id);
                if (otro != null && DemoData.esBot(otro.correo)) {
                    // Entregado
                    Tasks.uiDelayed(() -> Tasks.io(() -> {
                        db().mensajeDao().marcarEstadoDeEmisor(conversacionId, yo.id, MessageStatus.RECIBIDO);
                        Tasks.ui(() -> emitMensajes(conversacionId));
                    }), 400);

                    String respuesta = DemoData.respuesta(mensaje.contenido);
                    long delay = 900 + Math.floorMod(mensaje.contenido.hashCode(), 1100);
                    String emisor = yo.id;
                    String otroId = otro.id;
                    Tasks.uiDelayed(() -> Tasks.io(() -> {
                        try {
                            // El bot "lee" antes de responder
                            db().mensajeDao().marcarLeidosDeEmisor(conversacionId, emisor);
                            Mensaje reply = new Mensaje();
                            reply.id = UUID.randomUUID().toString();
                            reply.conversacionId = conversacionId;
                            reply.emisorId = otroId;
                            reply.contenido = respuesta;
                            reply.tipo = "texto";
                            reply.estado = MessageStatus.ENVIADO;
                            reply.enviadoEn = System.currentTimeMillis();
                            db().mensajeDao().insert(reply);
                            db().conversacionDao().tocar(conversacionId, reply.enviadoEn);
                            db().perfilDao().setUltimaConexion(otroId, reply.enviadoEn);
                            Tasks.ui(() -> {
                                listener.onReply();
                                emitMensajes(conversacionId);
                                emitChats();
                            });
                            Tasks.uiDelayed(() -> Tasks.io(() -> {
                                db().mensajeDao().marcarEstadoDeEmisor(conversacionId, otroId, MessageStatus.RECIBIDO);
                                Tasks.ui(() -> emitMensajes(conversacionId));
                            }), 350);
                        } catch (Exception e) {
                            Log.e(TAG, "reply", e);
                        }
                    }), delay);
                }
            } catch (Exception e) {
                Log.e(TAG, "enviar", e);
                Tasks.ui(() -> listener.onError("No se pudo enviar el mensaje"));
            }
        });
    }

    public void setEscribiendo(String conversacionId, boolean escribiendo) {
        Tasks.io(() -> {
            try {
                Perfil yo = actual();
                if (yo == null) {
                    return;
                }
                db().perfilDao().setEscribiendo(yo.id, escribiendo ? conversacionId : null);
                Perfil actualizado = db().perfilDao().findById(yo.id);
                Tasks.ui(() -> emitPresencia(actualizado));
            } catch (Exception e) {
                Log.e(TAG, "typing", e);
            }
        });
    }

    public void presencia(String perfilId, Callback<Perfil> callback) {
        Tasks.io(() -> {
            try {
                Perfil perfil = db().perfilDao().findById(perfilId);
                if (perfil == null) {
                    Tasks.ui(() -> callback.onError("no"));
                } else {
                    Tasks.ui(() -> callback.onSuccess(perfil));
                }
            } catch (Exception e) {
                Tasks.ui(() -> callback.onError("no"));
            }
        });
    }

    public void reaccionar(String mensajeId, String emoji, Callback<Void> callback) {
        Tasks.io(() -> {
            try {
                if (actual() == null) {
                    Tasks.ui(() -> callback.onError(ERROR_SESION));
                    return;
                }
                Mensaje mensaje = db().mensajeDao().findById(mensajeId);
                if (mensaje == null) {
                    Tasks.ui(() -> callback.onError("Mensaje no encontrado"));
                    return;
                }
                String actualEmoji = mensaje.reaccion == null ? "" : mensaje.reaccion;
                String nueva = emoji != null && emoji.equals(actualEmoji) ? "" : (emoji == null ? "" : emoji);
                db().mensajeDao().setReaccion(mensajeId, nueva);
                Tasks.ui(() -> {
                    callback.onSuccess(null);
                    emitMensajes(mensaje.conversacionId);
                });
            } catch (Exception e) {
                Tasks.ui(() -> callback.onError("No se pudo reaccionar"));
            }
        });
    }

    public void eliminarMensaje(String mensajeId, Callback<Void> callback) {
        Tasks.io(() -> {
            try {
                Perfil yo = actual();
                if (yo == null) {
                    Tasks.ui(() -> callback.onError(ERROR_SESION));
                    return;
                }
                Mensaje mensaje = db().mensajeDao().findById(mensajeId);
                if (mensaje == null) {
                    Tasks.ui(() -> callback.onError("Mensaje no encontrado"));
                    return;
                }
                if (!yo.id.equals(mensaje.emisorId)) {
                    Tasks.ui(() -> callback.onError("Solo puedes borrar tus mensajes"));
                    return;
                }
                db().mensajeDao().softDelete(mensajeId);
                Tasks.ui(() -> {
                    callback.onSuccess(null);
                    emitMensajes(mensaje.conversacionId);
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
                if (actual() == null) {
                    Tasks.ui(() -> callback.onError(ERROR_SESION));
                    return;
                }
                db().conversacionDao().eliminar(id);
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
                JwtUtil.Claims claims = JwtUtil.read(session.token());
                if (claims != null) {
                    db().dispositivoDao().desactivar(claims.deviceId);
                    db().perfilDao().setEscribiendo(claims.perfilId, null);
                    db().perfilDao().setUltimaConexion(claims.perfilId, System.currentTimeMillis());
                }
            } catch (Exception e) {
                Log.e(TAG, "logout", e);
            }
            session.clear();
            Tasks.ui(done);
        });
    }

    private void iniciarSesion(Perfil perfil) {
        Dispositivo dispositivo = new Dispositivo();
        dispositivo.id = UUID.randomUUID().toString();
        dispositivo.perfilId = perfil.id;
        dispositivo.plataforma = Build.MANUFACTURER + " " + Build.MODEL;
        dispositivo.ultimoAcceso = System.currentTimeMillis();
        dispositivo.activo = true;
        db().dispositivoDao().insert(dispositivo);
        String token = JwtUtil.sign(perfil.id, dispositivo.id);
        db().dispositivoDao().guardarToken(dispositivo.id, token, dispositivo.ultimoAcceso);
        session.save(token);
    }

    private void tocarPresencia(String perfilId) {
        db().perfilDao().setUltimaConexion(perfilId, System.currentTimeMillis());
    }

    private Perfil actual() {
        String token = session.token();
        JwtUtil.Claims claims = JwtUtil.verify(token);
        if (claims == null) {
            session.clear();
            return null;
        }
        Dispositivo dispositivo = db().dispositivoDao().findById(claims.deviceId);
        if (dispositivo == null
                || !dispositivo.activo
                || !claims.perfilId.equals(dispositivo.perfilId)
                || !token.equals(dispositivo.tokenJwt)) {
            session.clear();
            return null;
        }
        return db().perfilDao().findById(claims.perfilId);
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
        if (perfil == null) {
            return;
        }
        for (RepoListener listener : listeners.values()) {
            listener.onPerfilPresencia(perfil);
        }
    }

    private AppDatabase db() {
        AppDatabase database = AppDatabase.get(context);
        DemoData.seed(database);
        return database;
    }
}
