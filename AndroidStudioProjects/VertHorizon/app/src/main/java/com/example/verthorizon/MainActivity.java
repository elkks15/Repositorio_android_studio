package com.example.verthorizon;

import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MainActivity extends AppCompatActivity {

        private static final String Tag= "Ciclo de vida";
        private static final String Clave_texto="texto_capturado";
        private EditText eNombre;
        private TextView tvResultado;
        private void aviso(String metodo){
            Log.d(Tag, metodo);
            Toast.makeText(this, metodo, Toast.LENGTH_SHORT).show();
        }
    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(Clave_texto, eNombre.getText().toString());
    }
    @Override
    protected void onRestoreInstanceState(Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);
        String texto = savedInstanceState.getString(Clave_texto, "");
        eNombre.setText(texto);
        if (!texto.isEmpty()) {
            tvResultado.setText("capturaste: " + texto);
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        aviso("onCreate");

         eNombre=findViewById(R.id.etNombre);
        Button btnMostrar =findViewById(R.id.btnMostrar);
         tvResultado =findViewById(R.id.tvResultado);

        btnMostrar.setOnClickListener(view -> {
            String texto = eNombre.getText().toString().trim();
            if (texto.isEmpty()){
                tvResultado.setText("Escribe algo primero");
            }else{
                tvResultado.setText("capturaste: "+ texto);
            }
        });
        }

    @Override
    protected void onStart(){
        super.onStart();
        aviso("onStart");
    }
    @Override
    protected void onResume(){
        super.onResume();
        aviso("onResume");
    }
    @Override
    protected void onStop(){
        super.onStop();
        aviso("onStop");
    }
    @Override
    protected void onPause(){
        super.onPause();
        aviso("onPause");
    }

    @Override
    protected void onDestroy(){
        super.onDestroy();
        aviso("onDestroy");
    }




}