package com.example.fakewhatsapp.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.fakewhatsapp.R;
import com.example.fakewhatsapp.databinding.ActivityFakeCallBinding;
import com.example.fakewhatsapp.util.Avatars;
import com.example.fakewhatsapp.util.Barras;
import com.example.fakewhatsapp.util.Feedback;

public class FakeCallActivity extends AppCompatActivity {
    private static final String EXTRA_NOMBRE = "nombre";
    private static final String EXTRA_FOTO = "foto";
    private static final String EXTRA_VIDEO = "video";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private int seconds;
    private boolean conectado;

    public static Intent crear(Context context, String nombre, String foto, boolean video) {
        Intent intent = new Intent(context, FakeCallActivity.class);
        intent.putExtra(EXTRA_NOMBRE, nombre);
        intent.putExtra(EXTRA_FOTO, foto);
        intent.putExtra(EXTRA_VIDEO, video);
        return intent;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        ActivityFakeCallBinding binding = ActivityFakeCallBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Barras.iconosClaros(this);
        Barras.altoStatus(binding.status);

        String nombre = getIntent().getStringExtra(EXTRA_NOMBRE);
        String foto = getIntent().getStringExtra(EXTRA_FOTO);
        boolean video = getIntent().getBooleanExtra(EXTRA_VIDEO, false);
        binding.nombre.setText(nombre);
        binding.tipo.setText(video ? R.string.llamada_video : R.string.llamada_audio);
        Avatars.mostrar(binding.letra, binding.foto, foto, nombre);
        Feedback.enviado(this);

        binding.colgar.setOnClickListener(v -> finish());

        handler.postDelayed(() -> {
            if (isDestroyed()) {
                return;
            }
            conectado = true;
            tick(binding);
            handler.post(new Runnable() {
                @Override
                public void run() {
                    if (isDestroyed() || !conectado) {
                        return;
                    }
                    seconds++;
                    tick(binding);
                    handler.postDelayed(this, 1000);
                }
            });
        }, 1600);
    }

    private void tick(ActivityFakeCallBinding binding) {
        binding.cronometro.setText(getString(R.string.en_llamada, seconds / 60, seconds % 60));
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
