package com.example.demointent;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import org.w3c.dom.Text;

public class MainActivity2 extends AppCompatActivity {
    Button regresar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main2);
        String mensaje = getIntent().getStringExtra("mensaje");
        TextView texto = findViewById(R.id.txtMensaje);
        texto.setText(mensaje);

        Button regresar = findViewById(R.id.button);
        regresar.setOnClickListener(v ->{
            Intent intent = new Intent(MainActivity2.this, MainActivity.class);
            startActivity(intent);
        });



    }
}