package com.example.ejemploandroir;

import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

public class MainActivity extends AppCompatActivity {
    TextView texto1;
    TextView texto2;
    TextView texto3;
    Button boton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        texto1= findViewById(R.id.TextoCentral);
        texto2= findViewById(R.id.TextoAbajo);
        texto3= findViewById(R.id.editTextoCentral);

        boton = findViewById(R.id.button);
        boton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

             String temp=texto1.getText().toString();
             String temp2=texto3.getText().toString();
             texto1.setText(temp2);
                texto2.setText(temp);
            }
        });


    }
}