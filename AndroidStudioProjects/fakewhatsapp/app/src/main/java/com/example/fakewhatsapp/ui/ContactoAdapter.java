package com.example.fakewhatsapp.ui;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fakewhatsapp.R;
import com.example.fakewhatsapp.data.Perfil;
import com.example.fakewhatsapp.databinding.ItemContactoBinding;
import com.example.fakewhatsapp.util.Avatars;

import java.util.ArrayList;
import java.util.List;

public class ContactoAdapter extends RecyclerView.Adapter<ContactoAdapter.Holder> {
    public interface Listener {
        void onClick(Perfil perfil);
    }

    private final List<Perfil> items = new ArrayList<>();
    private final Listener listener;

    public ContactoAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<Perfil> data) {
        items.clear();
        if (data != null) {
            items.addAll(data);
        }
        notifyDataSetChanged();
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemContactoBinding binding = ItemContactoBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new Holder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Perfil perfil = items.get(position);
        holder.binding.nombre.setText(perfil.visible());
        String estado = perfil.estado == null || perfil.estado.trim().isEmpty()
                ? holder.itemView.getContext().getString(R.string.disponible)
                : perfil.estado;
        holder.binding.estado.setText(estado);
        Avatars.mostrar(holder.binding.letra, holder.binding.foto, perfil.fotoUri, perfil.visible());
        holder.binding.getRoot().setOnClickListener(v -> listener.onClick(perfil));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemContactoBinding binding;

        Holder(ItemContactoBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
