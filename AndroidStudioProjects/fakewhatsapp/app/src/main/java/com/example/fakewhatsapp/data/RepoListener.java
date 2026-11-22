package com.example.fakewhatsapp.data;

/** Eventos en vivo para actualizar RecyclerViews (Realtime o simulación local). */
public interface RepoListener {
    void onMensajesCambiaron(String conversacionId);

    void onChatsCambiaron();

    void onPerfilPresencia(Perfil perfil);
}
