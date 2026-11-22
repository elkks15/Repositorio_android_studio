package com.example.demointent;

import androidx.appcompat.app.AppCompatActivity;


import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;


public class MainActivity extends AppCompatActivity {
    Button botonPrimera;
    Button botonSegunda;
    Button botonTercera;
    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        Button botonPrimera = findViewById(R.id.botonPrimera);
        Button botonSegunda = findViewById(R.id.botonSegunda);
        Button botonTercera = findViewById(R.id.botonTercera);
        botonPrimera.setOnClickListener(v ->{
            Intent intent = new Intent(MainActivity.this, MainActivity2.class);
            intent.putExtra("mensaje", "hola desde el boton 1");
            startActivity(intent);
        });
        botonSegunda.setOnClickListener(v ->{
            Intent intent = new Intent(MainActivity.this, MainActivity3.class);
            intent.putExtra("mensaje", "hola desde el boton 2");
            startActivity(intent);
        });
        botonTercera.setOnClickListener(v ->{
            Intent intent = new Intent(MainActivity.this, MainActivity4.class);
            intent.putExtra("mensaje", "hola desde el boton 3");
            startActivity(intent);
        });





    }
}