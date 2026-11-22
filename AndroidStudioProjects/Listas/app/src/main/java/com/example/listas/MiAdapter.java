package com.example.listas;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

public class MiAdapter extends RecyclerView.Adapter<MiAdapter.MiHolder> {

    ArrayList<String> titulos;
    ArrayList<String> descripciones;

    public MiAdapter(ArrayList<String> titulos, ArrayList<String> descripciones) {
        this.titulos = titulos;
        this.descripciones = descripciones;
    }

    public static class MiHolder extends RecyclerView.ViewHolder {
        TextView tvTitulo;
        TextView tvDescripcion;

        public MiHolder(@NonNull View itemView) {
            super(itemView);
            tvTitulo = itemView.findViewById(R.id.tvTitulo);
            tvDescripcion = itemView.findViewById(R.id.tvDescripcion);
        }
    }

    @NonNull
    @Override
    public MiHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View vista = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_lista, parent, false);
        return new MiHolder(vista);
    }

    @Override
    public void onBindViewHolder(@NonNull MiHolder holder, int position) {
        holder.tvTitulo.setText(titulos.get(position));
        holder.tvDescripcion.setText(descripciones.get(position));
    }

    @Override
    public int getItemCount() {
        return titulos.size();
    }
}
