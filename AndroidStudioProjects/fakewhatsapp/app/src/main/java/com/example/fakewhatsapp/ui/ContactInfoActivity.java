package com.example.fakewhatsapp.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.fakewhatsapp.App;
import com.example.fakewhatsapp.R;
import com.example.fakewhatsapp.data.Callback;
import com.example.fakewhatsapp.data.Perfil;
import com.example.fakewhatsapp.databinding.ActivityContactInfoBinding;
import com.example.fakewhatsapp.util.Avatars;
import com.example.fakewhatsapp.util.Barras;
import com.example.fakewhatsapp.util.TimeFormat;

public class ContactInfoActivity extends AppCompatActivity {
    private static final String EXTRA_ID = "id";
    private static final String EXTRA_CONV = "conv";
    private static final String EXTRA_NOMBRE = "nombre";
    private static final String EXTRA_ESTADO = "estado";
    private static final String EXTRA_FOTO = "foto";
    private static final String EXTRA_ULTIMA = "ultima";

    public static Intent crear(Context context, String perfilId, String conversacionId,
                               String nombre, String estado, String foto, long ultima) {
        Intent intent = new Intent(context, ContactInfoActivity.class);
        intent.putExtra(EXTRA_ID, perfilId);
        intent.putExtra(EXTRA_CONV, conversacionId);
        intent.putExtra(EXTRA_NOMBRE, nombre);
        intent.putExtra(EXTRA_ESTADO, estado);
        intent.putExtra(EXTRA_FOTO, foto);
        intent.putExtra(EXTRA_ULTIMA, ultima);
        return intent;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        ActivityContactInfoBinding binding = ActivityContactInfoBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Barras.iconosClaros(this);
        Barras.altoStatus(binding.status);
        Barras.inferior(binding.scroll);

        String id = getIntent().getStringExtra(EXTRA_ID);
        String nombre = getIntent().getStringExtra(EXTRA_NOMBRE);
        String estado = getIntent().getStringExtra(EXTRA_ESTADO);
        String foto = getIntent().getStringExtra(EXTRA_FOTO);
        long ultima = getIntent().getLongExtra(EXTRA_ULTIMA, 0);

        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.nombre.setText(nombre);
        binding.estado.setText(estado == null || estado.isEmpty()
                ? getString(R.string.disponible)
                : estado);
        binding.presencia.setText(TimeFormat.ultimaConexion(this, ultima));
        Avatars.mostrar(binding.letra, binding.foto, foto, nombre);

        binding.llamar.setOnClickListener(v ->
                startActivity(FakeCallActivity.crear(this, nombre, foto, false)));
        binding.video.setOnClickListener(v ->
                startActivity(FakeCallActivity.crear(this, nombre, foto, true)));

        if (id != null) {
            App.repo(this).presencia(id, new Callback<Perfil>() {
                @Override
                public void onSuccess(Perfil perfil) {
                    binding.nombre.setText(perfil.visible());
                    binding.correo.setText(perfil.correo);
                    binding.estado.setText(perfil.estado == null || perfil.estado.isEmpty()
                            ? getString(R.string.disponible)
                            : perfil.estado);
                    binding.presencia.setText(TimeFormat.ultimaConexion(ContactInfoActivity.this, perfil.ultimaConexion));
                    Avatars.mostrar(binding.letra, binding.foto, perfil.fotoUri, perfil.visible());
                }

                @Override
                public void onError(String message) {
                    binding.correo.setText("");
                }
            });
        }
    }
}
