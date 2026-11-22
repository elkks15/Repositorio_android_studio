package com.example.fakewhatsapp.ui;

import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.fakewhatsapp.App;
import com.example.fakewhatsapp.R;
import com.example.fakewhatsapp.data.Callback;
import com.example.fakewhatsapp.data.Perfil;
import com.example.fakewhatsapp.databinding.ActivityRegisterBinding;
import com.example.fakewhatsapp.util.Barras;
import com.example.fakewhatsapp.util.Navegacion;
import com.example.fakewhatsapp.util.Textos;

public class RegisterActivity extends AppCompatActivity {
    private ActivityRegisterBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Barras.iconosClaros(this);
        Barras.altoStatus(binding.status);
        Barras.inferior(binding.sheet);

        binding.cuentaHint.setText(App.repo(this).isCloud()
                ? R.string.cuenta_cloud
                : R.string.cuenta_local);
        binding.registrar.setOnClickListener(v -> registrar());
        binding.yaTengo.setOnClickListener(v -> finish());
    }

    private void registrar() {
        String correo = Textos.de(binding.correo);
        String password = Textos.de(binding.contrasena);
        String confirmar = Textos.de(binding.confirmar);
        if (!Textos.correoValido(correo)) {
            error("Escribe un correo válido");
            return;
        }
        if (password.length() < Textos.MIN_PASSWORD) {
            error("La contraseña debe tener al menos 6 caracteres");
            return;
        }
        if (!password.equals(confirmar)) {
            error("Las contraseñas no coinciden");
            return;
        }
        binding.error.setVisibility(View.GONE);
        binding.registrar.setEnabled(false);
        App.repo(this).registrar(correo, password, new Callback<Perfil>() {
            @Override
            public void onSuccess(Perfil perfil) {
                Navegacion.home(RegisterActivity.this, perfil);
            }

            @Override
            public void onError(String message) {
                binding.registrar.setEnabled(true);
                error(message);
            }
        });
    }

    private void error(String message) {
        binding.error.setText(message);
        binding.error.setVisibility(View.VISIBLE);
    }
}
