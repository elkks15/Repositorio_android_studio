package com.example.fakewhatsapp.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.fakewhatsapp.App;
import com.example.fakewhatsapp.R;
import com.example.fakewhatsapp.data.Callback;
import com.example.fakewhatsapp.data.Perfil;
import com.example.fakewhatsapp.databinding.ActivityLoginBinding;
import com.example.fakewhatsapp.util.Barras;
import com.example.fakewhatsapp.util.Navegacion;
import com.example.fakewhatsapp.util.Red;
import com.example.fakewhatsapp.util.Textos;

public class LoginActivity extends AppCompatActivity {
    private ActivityLoginBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Barras.iconosClaros(this);
        Barras.altoStatus(binding.status);
        Barras.inferior(binding.sheet);

        binding.entrar.setOnClickListener(v -> entrar());
        binding.crear.setOnClickListener(v -> startActivity(new Intent(this, RegisterActivity.class)));
        binding.olvidar.setOnClickListener(v -> startActivity(new Intent(this, RecoverActivity.class)));
        binding.contrasena.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                entrar();
                return true;
            }
            return false;
        });

        App.repo(this).ensureReady(() -> App.repo(this).restaurar(new Callback<Perfil>() {
            @Override
            public void onSuccess(Perfil perfil) {
                Navegacion.home(LoginActivity.this, perfil);
            }

            @Override
            public void onError(String message) {
                mostrarFormulario();
            }
        }));
    }

    private void mostrarFormulario() {
        binding.progress.setVisibility(View.GONE);
        binding.form.setVisibility(View.VISIBLE);
        boolean cloud = App.repo(this).isCloud();
        if (!Red.hayInternet(this)) {
            binding.network.setText(R.string.red_off);
        } else {
            binding.network.setText(cloud ? R.string.red_ok_cloud : R.string.red_ok_local);
        }
        binding.demoHint.setText(cloud ? R.string.demo_hint_cloud : R.string.demo_hint_local);
    }

    private void entrar() {
        String correo = Textos.de(binding.correo);
        String password = Textos.de(binding.contrasena);
        if (!Textos.correoValido(correo)) {
            error("Escribe un correo válido");
            return;
        }
        if (password.length() < Textos.MIN_PASSWORD) {
            error("La contraseña debe tener al menos 6 caracteres");
            return;
        }
        binding.error.setVisibility(View.GONE);
        binding.entrar.setEnabled(false);
        App.repo(this).entrar(correo, password, new Callback<Perfil>() {
            @Override
            public void onSuccess(Perfil perfil) {
                Navegacion.home(LoginActivity.this, perfil);
            }

            @Override
            public void onError(String message) {
                binding.entrar.setEnabled(true);
                error(message);
            }
        });
    }

    private void error(String message) {
        binding.error.setText(message);
        binding.error.setVisibility(View.VISIBLE);
    }
}
