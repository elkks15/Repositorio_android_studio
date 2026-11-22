package com.example.fragmentmanager;

import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;
import android.view.View;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

     findViewById(R.id.btnUno).setOnClickListener(new View.OnClickListener() {
         @Override
         public void onClick(View v) {
             getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container, new FragmentoPrimero()).commit();

         }
     });

     findViewById((R.id.btnDos)).setOnClickListener(new View.OnClickListener() {
         @Override
         public void onClick(View v) {
             getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container, new FragmentoSegundo()).commit();
         }
     });


    findViewById((R.id.btnTres)).setOnClickListener(new View.OnClickListener() {
        @Override
        public void onClick(View view) {
            getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container, new FragmentoTercero()).commit();
        }
    });

    }
}