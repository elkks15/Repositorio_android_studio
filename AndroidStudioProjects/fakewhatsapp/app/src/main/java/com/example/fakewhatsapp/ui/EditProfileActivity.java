package com.example.fakewhatsapp.ui;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.fakewhatsapp.App;
import com.example.fakewhatsapp.R;
import com.example.fakewhatsapp.data.AppRepository;
import com.example.fakewhatsapp.data.Callback;
import com.example.fakewhatsapp.data.Perfil;
import com.example.fakewhatsapp.databinding.ActivityEditProfileBinding;
import com.example.fakewhatsapp.util.AvatarStore;
import com.example.fakewhatsapp.util.Avatars;
import com.example.fakewhatsapp.util.Barras;
import com.example.fakewhatsapp.util.Navegacion;
import com.example.fakewhatsapp.util.Textos;

import java.io.IOException;

public class EditProfileActivity extends AppCompatActivity {
    public static final String EXTRA_PRIMERO = "primero";

    private ActivityEditProfileBinding binding;
    private Perfil perfil;
    private String fotoPendiente;
    private boolean primero;
    private boolean camposListos;

    private final ActivityResultLauncher<PickVisualMediaRequest> fotoPicker =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), this::onFoto);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityEditProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Barras.iconosClaros(this);
        Barras.altoStatus(binding.status);
        Barras.inferior(binding.scroll);

        primero = getIntent().getBooleanExtra(EXTRA_PRIMERO, false);
        binding.ahoraNo.setVisibility(primero ? View.VISIBLE : View.GONE);
        if (savedInstanceState != null) {
            fotoPendiente = savedInstanceState.getString("foto");
        }

        binding.toolbar.setNavigationOnClickListener(v -> salir());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                salir();
            }
        });
        binding.avatar.setOnClickListener(v -> {
            if (perfil == null) {
                return;
            }
            fotoPicker.launch(new PickVisualMediaRequest.Builder()
                    .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                    .build());
        });
        binding.guardar.setOnClickListener(v -> guardar());
        binding.ahoraNo.setOnClickListener(v -> Navegacion.main(this));

        App.repo(this).perfilActual(new Callback<Perfil>() {
            @Override
            public void onSuccess(Perfil value) {
                perfil = value;
                binding.correo.setText(value.correo);
                if (savedInstanceState == null) {
                    binding.nombre.setText(value.nombre);
                    binding.estado.setText(value.estado);
                }
                camposListos = true;
                mostrarFoto();
            }

            @Override
            public void onError(String message) {
                if (AppRepository.ERROR_SESION.equals(message)) {
                    Navegacion.login(EditProfileActivity.this);
                }
            }
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("foto", fotoPendiente);
    }

    private void onFoto(Uri uri) {
        if (uri == null || perfil == null) {
            return;
        }
        try {
            fotoPendiente = AvatarStore.guardar(this, uri, perfil.id);
            Avatars.invalidar(fotoPendiente);
            mostrarFoto();
        } catch (IOException e) {
            Toast.makeText(this, R.string.error_foto, Toast.LENGTH_SHORT).show();
        }
    }

    private void mostrarFoto() {
        if (perfil == null) {
            return;
        }
        String ruta = fotoPendiente != null ? fotoPendiente : perfil.fotoUri;
        String nombre = Textos.de(binding.nombre);
        if (nombre.trim().isEmpty()) {
            nombre = perfil.visible();
        }
        Avatars.mostrar(binding.letra, binding.foto, ruta, nombre);
    }

    private void guardar() {
        if (!camposListos || perfil == null) {
            return;
        }
        String nombre = Textos.de(binding.nombre).trim();
        String estado = Textos.de(binding.estado).trim();
        if (nombre.length() < 2) {
            binding.nombreLayout.setError("Escribe tu nombre");
            return;
        }
        binding.nombreLayout.setError(null);
        binding.error.setVisibility(View.GONE);
        binding.guardar.setEnabled(false);
        App.repo(this).guardarPerfil(nombre, estado, fotoPendiente, new Callback<Perfil>() {
            @Override
            public void onSuccess(Perfil value) {
                if (primero) {
                    Navegacion.main(EditProfileActivity.this);
                } else {
                    finish();
                }
            }

            @Override
            public void onError(String message) {
                binding.guardar.setEnabled(true);
                if (AppRepository.ERROR_SESION.equals(message)) {
                    Navegacion.login(EditProfileActivity.this);
                    return;
                }
                binding.error.setText(message);
                binding.error.setVisibility(View.VISIBLE);
            }
        });
    }

    private void salir() {
        if (primero) {
            Navegacion.main(this);
        } else {
            finish();
        }
    }
}
