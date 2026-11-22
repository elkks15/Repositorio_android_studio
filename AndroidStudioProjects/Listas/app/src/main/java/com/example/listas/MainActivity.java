package com.example.listas;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        RecyclerView recycler = findViewById(R.id.miRecycler);
        recycler.setLayoutManager(new LinearLayoutManager(this));

        ArrayList<String> titulos = new ArrayList<>();
        ArrayList<String> descripciones = new ArrayList<>();

        titulos.add("Holder");
        descripciones.add("Guarda las vistas de cada fila");

        titulos.add("Adapter");
        descripciones.add("Une los datos con las filas");

        titulos.add("Posicionamiento");
        descripciones.add("LinearLayoutManager vertical");

        MiAdapter adapter = new MiAdapter(titulos, descripciones);
        recycler.setAdapter(adapter);
    }
}
