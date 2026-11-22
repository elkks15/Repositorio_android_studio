package com.example.demointent;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

public class MainActivity3 extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main4);
        String mensaje =getIntent().getStringExtra("mensaje");
        TextView texto = findViewById(R.id.Mensaje2);
        texto.setText(mensaje);

        Button regresar = findViewById(R.id.button2);
        regresar.setOnClickListener(v ->{
            Intent intent = new Intent(MainActivity3.this, MainActivity.class);
            startActivity(intent);
        });
    }
}