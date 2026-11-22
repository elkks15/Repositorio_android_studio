package com.example.fakewhatsapp.data;

import android.content.Context;

import com.example.fakewhatsapp.supabase.SupabaseConfig;

import java.util.List;

/**
 * Fachada: Supabase (PostgreSQL + Realtime) si hay claves en local.properties;
 * si no, Room local para probar en un solo teléfono.
 */
public class AppRepository {
    public static final String ERROR_SESION = "sesion";

    private final boolean cloud;
    private final LocalAppRepository local;
    private final SupabaseAppRepository remote;

    public AppRepository(Context context) {
        cloud = SupabaseConfig.enabled();
        if (cloud) {
            local = null;
            remote = new SupabaseAppRepository(context);
        } else {
            local = new LocalAppRepository(context);
            remote = null;
        }
    }

    public interface SendListener {
        void onSent();

        void onReply();

        void onError(String message);
    }

    public boolean isCloud() {
        return cloud;
    }

    public void addListener(String key, RepoListener listener) {
        if (cloud) {
            remote.addListener(key, listener);
        } else {
            local.addListener(key, listener);
        }
    }

    public void removeListener(String key) {
        if (cloud) {
            remote.removeListener(key);
        } else {
            local.removeListener(key);
        }
    }

    public void ensureReady(Runnable onReady) {
        if (cloud) {
            remote.ensureReady(onReady);
        } else {
            local.ensureReady(onReady);
        }
    }

    public void restaurar(Callback<Perfil> callback) {
        if (cloud) {
            remote.restaurar(callback);
        } else {
            local.restaurar(callback);
        }
    }

    public void entrar(String correo, String password, Callback<Perfil> callback) {
        if (cloud) {
            remote.entrar(correo, password, callback);
        } else {
            local.entrar(correo, password, callback);
        }
    }

    public void registrar(String correo, String password, Callback<Perfil> callback) {
        if (cloud) {
            remote.registrar(correo, password, callback);
        } else {
            local.registrar(correo, password, callback);
        }
    }

    public void pedirCodigo(String correo, Callback<String> callback) {
        if (cloud) {
            remote.pedirCodigo(correo, callback);
        } else {
            local.pedirCodigo(correo, callback);
        }
    }

    public void restablecer(String correo, String codigo, String password, Callback<Void> callback) {
        if (cloud) {
            remote.restablecer(correo, codigo, password, callback);
        } else {
            local.restablecer(correo, codigo, password, callback);
        }
    }

    public void perfilActual(Callback<Perfil> callback) {
        if (cloud) {
            remote.perfilActual(callback);
        } else {
            local.perfilActual(callback);
        }
    }

    public void guardarPerfil(String nombre, String estado, String foto, Callback<Perfil> callback) {
        if (cloud) {
            remote.guardarPerfil(nombre, estado, foto, callback);
        } else {
            local.guardarPerfil(nombre, estado, foto, callback);
        }
    }

    public void chats(String query, Callback<List<ConversacionResumen>> callback) {
        if (cloud) {
            remote.chats(query, callback);
        } else {
            local.chats(query, callback);
        }
    }

    public void contactos(String query, Callback<List<Perfil>> callback) {
        if (cloud) {
            remote.contactos(query, callback);
        } else {
            local.contactos(query, callback);
        }
    }

    public void abrirConversacion(String otroId, Callback<String> callback) {
        if (cloud) {
            remote.abrirConversacion(otroId, callback);
        } else {
            local.abrirConversacion(otroId, callback);
        }
    }

    public void mensajes(String conversacionId, Callback<List<Mensaje>> callback) {
        if (cloud) {
            remote.mensajes(conversacionId, callback);
        } else {
            local.mensajes(conversacionId, callback);
        }
    }

    public void enviar(String conversacionId, String texto, SendListener listener) {
        LocalAppRepository.SendListener localListener = new LocalAppRepository.SendListener() {
            @Override
            public void onSent() {
                listener.onSent();
            }

            @Override
            public void onReply() {
                listener.onReply();
            }

            @Override
            public void onError(String message) {
                listener.onError(message);
            }
        };
        if (cloud) {
            remote.enviar(conversacionId, texto, new SupabaseAppRepository.SendListener() {
                @Override
                public void onSent() {
                    listener.onSent();
                }

                @Override
                public void onReply() {
                    listener.onReply();
                }

                @Override
                public void onError(String message) {
                    listener.onError(message);
                }
            });
        } else {
            local.enviar(conversacionId, texto, localListener);
        }
    }

    public void setEscribiendo(String conversacionId, boolean escribiendo) {
        if (cloud) {
            remote.setEscribiendo(conversacionId, escribiendo);
        } else {
            local.setEscribiendo(conversacionId, escribiendo);
        }
    }

    public void presencia(String perfilId, Callback<Perfil> callback) {
        if (cloud) {
            remote.presencia(perfilId, callback);
        } else {
            local.presencia(perfilId, callback);
        }
    }

    public void reaccionar(String mensajeId, String emoji, Callback<Void> callback) {
        if (cloud) {
            remote.reaccionar(mensajeId, emoji, callback);
        } else {
            local.reaccionar(mensajeId, emoji, callback);
        }
    }

    public void eliminarMensaje(String mensajeId, Callback<Void> callback) {
        if (cloud) {
            remote.eliminarMensaje(mensajeId, callback);
        } else {
            local.eliminarMensaje(mensajeId, callback);
        }
    }

    public void eliminarConversacion(String id, Callback<Void> callback) {
        if (cloud) {
            remote.eliminarConversacion(id, callback);
        } else {
            local.eliminarConversacion(id, callback);
        }
    }

    public void cerrarSesion(Runnable done) {
        if (cloud) {
            remote.cerrarSesion(done);
        } else {
            local.cerrarSesion(done);
        }
    }
}
