package com.example.fakewhatsapp.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.fakewhatsapp.App;
import com.example.fakewhatsapp.R;
import com.example.fakewhatsapp.data.AppRepository;
import com.example.fakewhatsapp.data.Callback;
import com.example.fakewhatsapp.data.Mensaje;
import com.example.fakewhatsapp.data.Perfil;
import com.example.fakewhatsapp.data.RepoListener;
import com.example.fakewhatsapp.databinding.ActivityChatBinding;
import com.example.fakewhatsapp.util.Avatars;
import com.example.fakewhatsapp.util.Barras;
import com.example.fakewhatsapp.util.Feedback;
import com.example.fakewhatsapp.util.Navegacion;
import com.example.fakewhatsapp.util.Prefs;
import com.example.fakewhatsapp.util.Textos;
import com.example.fakewhatsapp.util.TimeFormat;

import java.util.List;

public class ChatActivity extends AppCompatActivity {
    public static final String EXTRA_ID = "conversacion";
    public static final String EXTRA_OTRO = "otro";
    public static final String EXTRA_TITULO = "titulo";
    public static final String EXTRA_ESTADO = "estado";
    public static final String EXTRA_FOTO = "foto";
    public static final String EXTRA_ULTIMA = "ultima";

    private static final String LISTENER = "chat";
    private static final String[] EMOJIS = {
            "😀", "😂", "😍", "🔥", "👍", "👏", "🎉", "❤️", "🙏", "😎", "🤝", "✨"
    };
    private static final String[] REACCIONES = {"👍", "❤️", "😂", "😮", "😢", "🙏"};

    private ActivityChatBinding binding;
    private MensajeAdapter adapter;
    private Prefs prefs;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private String conversacionId = "";
    private String otroId = "";
    private String titulo = "";
    private String foto = "";
    private String yoId = "";
    private String estadoPersonal = "";
    private long ultimaConexion;
    private boolean listo;
    private boolean escribiendoLocal;
    private boolean searchOpen;
    private int lastCount;

    private final Runnable stopTyping = () -> {
        if (escribiendoLocal) {
            escribiendoLocal = false;
            App.repo(this).setEscribiendo(conversacionId, false);
        }
    };
    private final Runnable pollPresencia = new Runnable() {
        @Override
        public void run() {
            if (!isDestroyed() && listo) {
                refrescarPresencia();
                handler.postDelayed(this, 2000);
            }
        }
    };

    public static Intent crear(Context context, String id, String otroId, String titulo,
                               String estado, String foto, long ultimaConexion) {
        Intent intent = new Intent(context, ChatActivity.class);
        intent.putExtra(EXTRA_ID, id);
        intent.putExtra(EXTRA_OTRO, otroId);
        intent.putExtra(EXTRA_TITULO, titulo);
        intent.putExtra(EXTRA_ESTADO, estado == null ? "" : estado);
        intent.putExtra(EXTRA_FOTO, foto);
        intent.putExtra(EXTRA_ULTIMA, ultimaConexion);
        return intent;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityChatBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        prefs = new Prefs(this);
        Barras.iconosClaros(this);
        Barras.altoStatus(binding.status);
        Barras.inferior(binding.inputBar);

        conversacionId = getIntent().getStringExtra(EXTRA_ID);
        otroId = getIntent().getStringExtra(EXTRA_OTRO);
        titulo = getIntent().getStringExtra(EXTRA_TITULO);
        estadoPersonal = getIntent().getStringExtra(EXTRA_ESTADO);
        foto = getIntent().getStringExtra(EXTRA_FOTO);
        ultimaConexion = getIntent().getLongExtra(EXTRA_ULTIMA, 0);
        binding.nombre.setText(titulo);
        pintarSubtitulo(false);
        Avatars.mostrar(binding.letra, binding.foto, foto, titulo);
        armarEmojis();

        adapter = new MensajeAdapter(this::menuMensaje);
        LinearLayoutManager manager = new LinearLayoutManager(this);
        manager.setStackFromEnd(true);
        binding.mensajes.setLayoutManager(manager);
        binding.mensajes.setAdapter(adapter);

        binding.volver.setOnClickListener(v -> finish());
        binding.abrirPerfil.setOnClickListener(v ->
                startActivity(ContactInfoActivity.crear(this, otroId, conversacionId, titulo, estadoPersonal, foto, ultimaConexion)));
        binding.llamarBtn.setOnClickListener(v ->
                startActivity(FakeCallActivity.crear(this, titulo, foto, false)));
        binding.videoBtn.setOnClickListener(v ->
                startActivity(FakeCallActivity.crear(this, titulo, foto, true)));
        binding.buscarBtn.setOnClickListener(v -> toggleSearch());
        binding.enviar.setOnClickListener(v -> enviar());
        binding.enviar.setEnabled(false);
        binding.enviar.setAlpha(0.4f);

        binding.input.setOnEditorActionListener((v, actionId, event) -> {
            if (!prefs.enterToSend()) {
                return false;
            }
            if (actionId == EditorInfo.IME_ACTION_SEND
                    || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                    && event.getAction() == KeyEvent.ACTION_DOWN)) {
                enviar();
                return true;
            }
            return false;
        });
        if (prefs.enterToSend()) {
            binding.input.setImeOptions(EditorInfo.IME_ACTION_SEND);
            binding.input.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
        }

        binding.input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                boolean hay = s != null && !s.toString().trim().isEmpty();
                binding.enviar.setEnabled(hay && listo);
                binding.enviar.setAlpha(hay ? 1f : 0.4f);
                if (!listo) {
                    return;
                }
                if (hay) {
                    if (!escribiendoLocal) {
                        escribiendoLocal = true;
                        App.repo(ChatActivity.this).setEscribiendo(conversacionId, true);
                    }
                    handler.removeCallbacks(stopTyping);
                    handler.postDelayed(stopTyping, 1200);
                } else {
                    handler.removeCallbacks(stopTyping);
                    stopTyping.run();
                }
            }
        });
        binding.buscarChat.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                adapter.setHighlight(s == null ? "" : s.toString());
                int matches = adapter.countMatches();
                binding.buscarCount.setText(getString(R.string.coincidencias, matches));
                int pos = adapter.firstMatchPosition();
                if (pos >= 0) {
                    binding.mensajes.scrollToPosition(pos);
                }
            }
        });
        if (savedInstanceState != null) {
            binding.input.setText(savedInstanceState.getString("draft"));
        }

        App.repo(this).addListener(LISTENER, new RepoListener() {
            @Override
            public void onMensajesCambiaron(String id) {
                if (conversacionId != null && conversacionId.equals(id) && listo) {
                    recargar(false);
                }
            }

            @Override
            public void onChatsCambiaron() {
            }

            @Override
            public void onPerfilPresencia(Perfil perfil) {
                if (perfil == null || otroId == null || !otroId.equals(perfil.id)) {
                    return;
                }
                ultimaConexion = perfil.ultimaConexion;
                estadoPersonal = perfil.estado;
                boolean typing = conversacionId != null
                        && conversacionId.equals(perfil.escribiendoConversacionId);
                pintarSubtitulo(typing);
            }
        });

        App.repo(this).perfilActual(new Callback<Perfil>() {
            @Override
            public void onSuccess(Perfil perfil) {
                yoId = perfil.id;
                listo = true;
                boolean hay = !Textos.de(binding.input).trim().isEmpty();
                binding.enviar.setEnabled(hay);
                recargar(true);
                refrescarPresencia();
                handler.post(pollPresencia);
            }

            @Override
            public void onError(String message) {
                Navegacion.login(ChatActivity.this);
            }
        });
    }

    private void armarEmojis() {
        binding.emojis.removeAllViews();
        for (String emoji : EMOJIS) {
            TextView chip = new TextView(this);
            chip.setText(emoji);
            chip.setTextSize(22f);
            chip.setPadding(18, 8, 18, 8);
            chip.setOnClickListener(v -> {
                int start = Math.max(binding.input.getSelectionStart(), 0);
                int end = Math.max(binding.input.getSelectionEnd(), 0);
                binding.input.getText().replace(Math.min(start, end), Math.max(start, end), emoji);
            });
            binding.emojis.addView(chip);
        }
    }

    private void toggleSearch() {
        searchOpen = !searchOpen;
        binding.searchBar.setVisibility(searchOpen ? View.VISIBLE : View.GONE);
        if (!searchOpen) {
            binding.buscarChat.setText("");
            adapter.setHighlight("");
        } else {
            binding.buscarChat.requestFocus();
        }
    }

    private void menuMensaje(Mensaje mensaje) {
        String[] opciones = {
                getString(R.string.reaccionar),
                getString(android.R.string.copy),
                getString(R.string.borrar_mensaje)
        };
        new AlertDialog.Builder(this)
                .setItems(opciones, (d, which) -> {
                    if (which == 0) {
                        elegirReaccion(mensaje);
                    } else if (which == 1) {
                        ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                        if (clipboard != null) {
                            clipboard.setPrimaryClip(ClipData.newPlainText("mensaje", mensaje.contenido));
                            Toast.makeText(this, R.string.mensaje_copiado, Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        App.repo(this).eliminarMensaje(mensaje.id, new Callback<Void>() {
                            @Override
                            public void onSuccess(Void value) {
                                Toast.makeText(ChatActivity.this, R.string.mensaje_borrado, Toast.LENGTH_SHORT).show();
                            }

                            @Override
                            public void onError(String message) {
                                Toast.makeText(ChatActivity.this, message, Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
                })
                .show();
    }

    private void elegirReaccion(Mensaje mensaje) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.reaccionar)
                .setItems(REACCIONES, (d, which) -> {
                    Feedback.reaccion(this);
                    App.repo(this).reaccionar(mensaje.id, REACCIONES[which], new Callback<Void>() {
                        @Override
                        public void onSuccess(Void value) {
                        }

                        @Override
                        public void onError(String message) {
                            Toast.makeText(ChatActivity.this, message, Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (listo) {
            recargar(false);
            refrescarPresencia();
            handler.removeCallbacks(pollPresencia);
            handler.post(pollPresencia);
        }
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(stopTyping);
        handler.removeCallbacks(pollPresencia);
        if (escribiendoLocal) {
            escribiendoLocal = false;
            App.repo(this).setEscribiendo(conversacionId, false);
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(pollPresencia);
        App.repo(this).removeListener(LISTENER);
        super.onDestroy();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("draft", Textos.de(binding.input));
    }

    private void pintarSubtitulo(boolean typing) {
        if (typing) {
            binding.estado.setText(R.string.escribiendo);
            return;
        }
        String presencia = TimeFormat.ultimaConexion(this, ultimaConexion);
        if (estadoPersonal != null && !estadoPersonal.trim().isEmpty()
                && !getString(R.string.en_linea).equals(presencia)) {
            binding.estado.setText(presencia + " · " + estadoPersonal.trim());
        } else {
            binding.estado.setText(presencia);
        }
    }

    private void refrescarPresencia() {
        if (otroId == null || otroId.isEmpty()) {
            return;
        }
        App.repo(this).presencia(otroId, new Callback<Perfil>() {
            @Override
            public void onSuccess(Perfil perfil) {
                if (isDestroyed()) {
                    return;
                }
                ultimaConexion = perfil.ultimaConexion;
                estadoPersonal = perfil.estado;
                boolean typing = conversacionId != null
                        && conversacionId.equals(perfil.escribiendoConversacionId);
                pintarSubtitulo(typing);
            }

            @Override
            public void onError(String message) {
            }
        });
    }

    private void recargar(boolean scrollSiempre) {
        App.repo(this).mensajes(conversacionId, new Callback<List<Mensaje>>() {
            @Override
            public void onSuccess(List<Mensaje> lista) {
                if (isDestroyed()) {
                    return;
                }
                int size = lista == null ? 0 : lista.size();
                if (lastCount > 0 && size > lastCount) {
                    Mensaje ultimo = lista.get(size - 1);
                    if (!yoId.equals(ultimo.emisorId)) {
                        Feedback.recibido(ChatActivity.this);
                    }
                }
                lastCount = size;
                adapter.submit(lista, yoId);
                if (!Textos.de(binding.buscarChat).isEmpty()) {
                    adapter.setHighlight(Textos.de(binding.buscarChat));
                }
                if (adapter.getItemCount() > 0 && scrollSiempre) {
                    binding.mensajes.scrollToPosition(adapter.getItemCount() - 1);
                }
            }

            @Override
            public void onError(String message) {
                if (!isDestroyed() && AppRepository.ERROR_SESION.equals(message)) {
                    Navegacion.login(ChatActivity.this);
                }
            }
        });
    }

    private void enviar() {
        String texto = Textos.de(binding.input);
        if (texto.trim().isEmpty() || !listo) {
            return;
        }
        binding.input.setText("");
        handler.removeCallbacks(stopTyping);
        escribiendoLocal = false;
        App.repo(this).setEscribiendo(conversacionId, false);
        Feedback.enviado(this);
        App.repo(this).enviar(conversacionId, texto, new AppRepository.SendListener() {
            @Override
            public void onSent() {
                if (!isDestroyed()) {
                    recargar(true);
                }
            }

            @Override
            public void onReply() {
                if (!isDestroyed()) {
                    Feedback.recibido(ChatActivity.this);
                    recargar(true);
                }
            }

            @Override
            public void onError(String message) {
                if (!isDestroyed() && AppRepository.ERROR_SESION.equals(message)) {
                    Navegacion.login(ChatActivity.this);
                }
            }
        });
    }
}
