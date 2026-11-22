package com.example.fakewhatsapp.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.fakewhatsapp.App;
import com.example.fakewhatsapp.R;
import com.example.fakewhatsapp.data.Callback;
import com.example.fakewhatsapp.databinding.ActivityRecoverBinding;
import com.example.fakewhatsapp.util.Barras;
import com.example.fakewhatsapp.util.Textos;

public class RecoverActivity extends AppCompatActivity {
    private ActivityRecoverBinding binding;
    private boolean cloud;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityRecoverBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Barras.iconosClaros(this);
        Barras.altoStatus(binding.status);
        Barras.inferior(binding.sheet);

        cloud = App.repo(this).isCloud();
        if (cloud) {
            binding.pedir.setText(R.string.action_pedir_cloud);
        }

        binding.pedir.setOnClickListener(v -> pedir());
        binding.restablecer.setOnClickListener(v -> restablecer());
    }

    private void pedir() {
        String correo = Textos.de(binding.correo);
        if (!Textos.correoValido(correo)) {
            error("Escribe un correo válido");
            return;
        }
        binding.error.setVisibility(View.GONE);
        binding.pedir.setEnabled(false);
        App.repo(this).pedirCodigo(correo, new Callback<String>() {
            @Override
            public void onSuccess(String codigo) {
                binding.pedir.setEnabled(true);
                binding.paso.setVisibility(View.VISIBLE);
                if ("EMAIL".equals(codigo) || cloud) {
                    binding.codigoTexto.setText(R.string.codigo_email_ok);
                } else {
                    binding.codigoTexto.setText(getString(R.string.codigo_es, codigo));
                }
            }

            @Override
            public void onError(String message) {
                binding.pedir.setEnabled(true);
                error(message);
            }
        });
    }

    private void restablecer() {
        String correo = Textos.de(binding.correo);
        String codigo = Textos.de(binding.codigo);
        String nueva = Textos.de(binding.nueva);
        String confirmar = Textos.de(binding.confirmar);
        if (codigo.trim().isEmpty()) {
            error(cloud ? "Pega el código del correo" : "El código tiene 6 dígitos");
            return;
        }
        if (!cloud && codigo.trim().length() != 6) {
            error("El código tiene 6 dígitos");
            return;
        }
        if (nueva.length() < Textos.MIN_PASSWORD) {
            error("La contraseña debe tener al menos 6 caracteres");
            return;
        }
        if (!nueva.equals(confirmar)) {
            error("Las contraseñas no coinciden");
            return;
        }
        binding.error.setVisibility(View.GONE);
        binding.restablecer.setEnabled(false);
        App.repo(this).restablecer(correo, codigo, nueva, new Callback<Void>() {
            @Override
            public void onSuccess(Void value) {
                Toast.makeText(RecoverActivity.this, R.string.pass_ok, Toast.LENGTH_LONG).show();
                finish();
            }

            @Override
            public void onError(String message) {
                binding.restablecer.setEnabled(true);
                error(message);
            }
        });
    }

    private void error(String message) {
        binding.error.setText(message);
        binding.error.setVisibility(View.VISIBLE);
    }
}
