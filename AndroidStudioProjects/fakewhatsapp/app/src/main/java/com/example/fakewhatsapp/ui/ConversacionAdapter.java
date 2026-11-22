package com.example.fakewhatsapp.ui;

import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fakewhatsapp.R;
import com.example.fakewhatsapp.data.ConversacionResumen;
import com.example.fakewhatsapp.databinding.ItemConversacionBinding;
import com.example.fakewhatsapp.util.Avatars;
import com.example.fakewhatsapp.util.TimeFormat;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ConversacionAdapter extends RecyclerView.Adapter<ConversacionAdapter.Holder> {
    public interface Listener {
        void onClick(ConversacionResumen item);

        void onLongClick(ConversacionResumen item);
    }

    private final List<ConversacionResumen> items = new ArrayList<>();
    private final Listener listener;
    private Set<String> pins = new HashSet<>();

    public ConversacionAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<ConversacionResumen> data, Set<String> pins) {
        items.clear();
        this.pins = pins == null ? new HashSet<>() : new HashSet<>(pins);
        if (data != null) {
            items.addAll(data);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemConversacionBinding binding = ItemConversacionBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new Holder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        ConversacionResumen item = items.get(position);
        ItemConversacionBinding binding = holder.binding;
        binding.nombre.setText(item.titulo);
        boolean hayMensaje = item.ultimoMensaje != null && !item.ultimoMensaje.isEmpty();
        binding.preview.setText(hayMensaje
                ? item.ultimoMensaje
                : binding.getRoot().getContext().getString(R.string.sin_mensajes));
        binding.preview.setTypeface(null, item.noLeidos > 0 && hayMensaje ? Typeface.BOLD : Typeface.NORMAL);
        binding.hora.setText(item.hora > 0 ? TimeFormat.lista(item.hora) : "");
        int color = ContextCompat.getColor(
                binding.getRoot().getContext(),
                item.noLeidos > 0 ? R.color.wa_green : R.color.wa_secondary);
        binding.hora.setTextColor(color);
        if (item.noLeidos > 0) {
            binding.noLeidos.setVisibility(View.VISIBLE);
            binding.noLeidos.setText(item.noLeidos > 99 ? "99+" : String.valueOf(item.noLeidos));
        } else {
            binding.noLeidos.setVisibility(View.GONE);
        }
        binding.pin.setVisibility(pins.contains(item.conversacionId) ? View.VISIBLE : View.GONE);
        Avatars.mostrar(binding.letra, binding.foto, item.fotoUri, item.titulo);
        binding.getRoot().setOnClickListener(v -> listener.onClick(item));
        binding.getRoot().setOnLongClickListener(v -> {
            listener.onLongClick(item);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemConversacionBinding binding;

        Holder(ItemConversacionBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
