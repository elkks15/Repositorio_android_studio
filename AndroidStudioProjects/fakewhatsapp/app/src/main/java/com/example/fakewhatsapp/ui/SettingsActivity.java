package com.example.fakewhatsapp.ui;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.fakewhatsapp.App;
import com.example.fakewhatsapp.R;
import com.example.fakewhatsapp.databinding.ActivitySettingsBinding;
import com.example.fakewhatsapp.util.Barras;
import com.example.fakewhatsapp.util.Prefs;

public class SettingsActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        ActivitySettingsBinding binding = ActivitySettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Barras.iconosClaros(this);
        Barras.altoStatus(binding.status);
        Barras.inferior(binding.sheet);

        Prefs prefs = new Prefs(this);
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.switchSonido.setChecked(prefs.soundEnabled());
        binding.switchVibrar.setChecked(prefs.vibrateEnabled());
        binding.switchEnter.setChecked(prefs.enterToSend());
        binding.modo.setText(App.repo(this).isCloud() ? R.string.modo_cloud : R.string.modo_local);

        binding.switchSonido.setOnCheckedChangeListener((b, checked) -> prefs.setSoundEnabled(checked));
        binding.switchVibrar.setOnCheckedChangeListener((b, checked) -> prefs.setVibrateEnabled(checked));
        binding.switchEnter.setOnCheckedChangeListener((b, checked) -> prefs.setEnterToSend(checked));
    }
}
