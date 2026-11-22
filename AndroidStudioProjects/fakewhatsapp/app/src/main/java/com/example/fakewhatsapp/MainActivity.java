package com.example.fakewhatsapp;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.fakewhatsapp.data.AppRepository;
import com.example.fakewhatsapp.data.Callback;
import com.example.fakewhatsapp.data.ConversacionResumen;
import com.example.fakewhatsapp.data.Perfil;
import com.example.fakewhatsapp.data.RepoListener;
import com.example.fakewhatsapp.databinding.ActivityMainBinding;
import com.example.fakewhatsapp.ui.ChatActivity;
import com.example.fakewhatsapp.ui.ContactoAdapter;
import com.example.fakewhatsapp.ui.ConversacionAdapter;
import com.example.fakewhatsapp.ui.EditProfileActivity;
import com.example.fakewhatsapp.ui.SettingsActivity;
import com.example.fakewhatsapp.util.Barras;
import com.example.fakewhatsapp.util.Navegacion;
import com.example.fakewhatsapp.util.Prefs;
import com.google.android.material.tabs.TabLayout;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

public class MainActivity extends AppCompatActivity {
    private static final String LISTENER = "main";

    private ActivityMainBinding binding;
    private ConversacionAdapter chats;
    private ContactoAdapter contactos;
    private Prefs prefs;
    private boolean listo;
    private boolean abriendo;
    private int ticketChats;
    private int ticketContactos;
    private String query = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Barras.iconosClaros(this);
        Barras.altoStatus(binding.status);
        Barras.inferior(binding.root);
        prefs = new Prefs(this);

        chats = new ConversacionAdapter(new ConversacionAdapter.Listener() {
            @Override
            public void onClick(ConversacionResumen item) {
                abrirChat(item);
            }

            @Override
            public void onLongClick(ConversacionResumen item) {
                menuChat(item);
            }
        });
        contactos = new ContactoAdapter(this::elegirContacto);
        binding.listaChats.setLayoutManager(new androidx.recyclerview.widget.LinearLayoutManager(this));
        binding.listaContactos.setLayoutManager(new androidx.recyclerview.widget.LinearLayoutManager(this));
        binding.listaChats.setAdapter(chats);
        binding.listaContactos.setAdapter(contactos);

        binding.toolbar.inflateMenu(R.menu.menu_main);
        binding.toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_settings) {
                startActivity(new android.content.Intent(this, SettingsActivity.class));
                return true;
            }
            if (item.getItemId() == R.id.action_profile) {
                startActivity(new android.content.Intent(this, EditProfileActivity.class));
                return true;
            }
            if (item.getItemId() == R.id.action_logout) {
                confirmarSalida();
                return true;
            }
            return false;
        });

        binding.tabs.addTab(binding.tabs.newTab().setText(R.string.tab_chats));
        binding.tabs.addTab(binding.tabs.newTab().setText(R.string.tab_contactos));
        binding.tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                mostrarPestana();
                if (listo) {
                    cargar();
                }
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
        binding.fab.setOnClickListener(v -> {
            TabLayout.Tab contactosTab = binding.tabs.getTabAt(1);
            if (contactosTab != null) {
                contactosTab.select();
            }
        });
        binding.buscar.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                query = s == null ? "" : s.toString();
                if (listo) {
                    cargar();
                }
            }
        });
        if (savedInstanceState != null) {
            query = savedInstanceState.getString("query", "");
            binding.buscar.setText(query);
            int tab = savedInstanceState.getInt("tab", 0);
            TabLayout.Tab selected = binding.tabs.getTabAt(tab);
            if (selected != null) {
                selected.select();
            }
        }

        App.repo(this).addListener(LISTENER, new RepoListener() {
            @Override
            public void onMensajesCambiaron(String conversacionId) {
                if (listo && enChats()) {
                    cargar();
                }
            }

            @Override
            public void onChatsCambiaron() {
                if (listo) {
                    cargar();
                }
            }

            @Override
            public void onPerfilPresencia(Perfil perfil) {
                if (listo && enChats()) {
                    cargar();
                }
            }
        });

        App.repo(this).perfilActual(new Callback<Perfil>() {
            @Override
            public void onSuccess(Perfil perfil) {
                listo = true;
                String modo = App.repo(MainActivity.this).isCloud() ? " · nube" : " · local";
                binding.toolbar.setSubtitle(perfil.visible() + modo);
                cargar();
            }

            @Override
            public void onError(String message) {
                Navegacion.login(MainActivity.this);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (listo) {
            cargar();
        }
    }

    @Override
    protected void onDestroy() {
        App.repo(this).removeListener(LISTENER);
        super.onDestroy();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("query", query);
        outState.putInt("tab", binding.tabs.getSelectedTabPosition());
    }

    private boolean enChats() {
        return binding.tabs.getSelectedTabPosition() == 0;
    }

    private void cargar() {
        if (enChats()) {
            int ticket = ++ticketChats;
            App.repo(this).chats(query, new Callback<List<ConversacionResumen>>() {
                @Override
                public void onSuccess(List<ConversacionResumen> lista) {
                    if (ticket != ticketChats || !enChats()) {
                        return;
                    }
                    List<ConversacionResumen> ordenada = ordenarPins(lista);
                    chats.submit(ordenada, prefs.pins());
                    int unread = 0;
                    for (ConversacionResumen row : ordenada) {
                        unread += row.noLeidos;
                    }
                    TabLayout.Tab tab = binding.tabs.getTabAt(0);
                    if (tab != null) {
                        tab.setText(unread > 0
                                ? getString(R.string.tab_chats) + " (" + unread + ")"
                                : getString(R.string.tab_chats));
                    }
                    pintarVacio(ordenada.isEmpty(), query.trim().isEmpty()
                            ? getString(R.string.empty_chats)
                            : getString(R.string.empty_buscar));
                }

                @Override
                public void onError(String message) {
                    if (AppRepository.ERROR_SESION.equals(message)) {
                        Navegacion.login(MainActivity.this);
                    }
                }
            });
        } else {
            int ticket = ++ticketContactos;
            App.repo(this).contactos(query, new Callback<List<Perfil>>() {
                @Override
                public void onSuccess(List<Perfil> lista) {
                    if (ticket != ticketContactos || enChats()) {
                        return;
                    }
                    contactos.submit(lista);
                    pintarVacio(lista.isEmpty(), query.trim().isEmpty()
                            ? getString(R.string.empty_contactos)
                            : getString(R.string.empty_buscar));
                }

                @Override
                public void onError(String message) {
                    if (AppRepository.ERROR_SESION.equals(message)) {
                        Navegacion.login(MainActivity.this);
                    }
                }
            });
        }
    }

    private void mostrarPestana() {
        boolean chatsVisibles = enChats();
        binding.listaChats.setVisibility(chatsVisibles ? View.VISIBLE : View.GONE);
        binding.listaContactos.setVisibility(chatsVisibles ? View.GONE : View.VISIBLE);
        if (chatsVisibles) {
            binding.fab.show();
        } else {
            binding.fab.hide();
        }
    }

    private void pintarVacio(boolean vacio, String texto) {
        binding.vacio.setText(texto);
        binding.vacio.setVisibility(vacio ? View.VISIBLE : View.GONE);
        if (enChats()) {
            binding.listaChats.setVisibility(vacio ? View.GONE : View.VISIBLE);
        } else {
            binding.listaContactos.setVisibility(vacio ? View.GONE : View.VISIBLE);
        }
    }

    private void elegirContacto(Perfil perfil) {
        if (abriendo) {
            return;
        }
        abriendo = true;
        App.repo(this).abrirConversacion(perfil.id, new Callback<String>() {
            @Override
            public void onSuccess(String id) {
                abriendo = false;
                ConversacionResumen fake = new ConversacionResumen();
                fake.conversacionId = id;
                fake.otroPerfilId = perfil.id;
                fake.titulo = perfil.visible();
                fake.estado = perfil.estado;
                fake.fotoUri = perfil.fotoUri;
                fake.ultimaConexion = perfil.ultimaConexion;
                abrirChat(fake);
            }

            @Override
            public void onError(String message) {
                abriendo = false;
                if (AppRepository.ERROR_SESION.equals(message)) {
                    Navegacion.login(MainActivity.this);
                }
            }
        });
    }

    private void abrirChat(ConversacionResumen item) {
        startActivity(ChatActivity.crear(
                this,
                item.conversacionId,
                item.otroPerfilId,
                item.titulo,
                item.estado,
                item.fotoUri,
                item.ultimaConexion));
    }

    private List<ConversacionResumen> ordenarPins(List<ConversacionResumen> lista) {
        Set<String> pins = prefs.pins();
        List<ConversacionResumen> copy = new ArrayList<>(lista == null ? Collections.emptyList() : lista);
        Collections.sort(copy, (a, b) -> {
            boolean pa = pins.contains(a.conversacionId);
            boolean pb = pins.contains(b.conversacionId);
            if (pa != pb) {
                return pa ? -1 : 1;
            }
            return Long.compare(b.hora, a.hora);
        });
        return copy;
    }

    private void menuChat(ConversacionResumen item) {
        boolean pinned = prefs.isPinned(item.conversacionId);
        String[] opciones = {
                pinned ? getString(R.string.desfijar) : getString(R.string.fijar),
                getString(R.string.eliminar_chat)
        };
        new AlertDialog.Builder(this)
                .setTitle(item.titulo)
                .setItems(opciones, (dialog, which) -> {
                    if (which == 0) {
                        prefs.togglePin(item.conversacionId);
                        cargar();
                    } else {
                        confirmarBorrado(item);
                    }
                })
                .show();
    }

    private void confirmarBorrado(ConversacionResumen item) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.eliminar_chat)
                .setMessage(getString(R.string.confirmar_eliminar, item.titulo))
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.eliminar_chat, (dialog, which) ->
                        App.repo(this).eliminarConversacion(item.conversacionId, new Callback<Void>() {
                            @Override
                            public void onSuccess(Void value) {
                                cargar();
                            }

                            @Override
                            public void onError(String message) {
                                if (AppRepository.ERROR_SESION.equals(message)) {
                                    Navegacion.login(MainActivity.this);
                                }
                            }
                        }))
                .show();
    }

    private void confirmarSalida() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.action_logout)
                .setMessage(R.string.confirmar_logout)
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.action_logout, (dialog, which) ->
                        App.repo(this).cerrarSesion(() -> Navegacion.login(MainActivity.this)))
                .show();
    }
}
