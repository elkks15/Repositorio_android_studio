package com.example.fakewhatsapp.ui;

import android.graphics.Color;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fakewhatsapp.R;
import com.example.fakewhatsapp.data.Mensaje;
import com.example.fakewhatsapp.data.MessageStatus;
import com.example.fakewhatsapp.databinding.ItemFechaBinding;
import com.example.fakewhatsapp.databinding.ItemMensajeBinding;
import com.example.fakewhatsapp.util.TimeFormat;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MensajeAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    public interface Listener {
        void onLongPress(Mensaje mensaje);
    }

    private static final int FECHA = 0;
    private static final int MENSAJE = 1;

    private final List<Row> rows = new ArrayList<>();
    private final Listener listener;
    private String yoId = "";
    private String highlight = "";

    public MensajeAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<Mensaje> mensajes, String yoId) {
        this.yoId = yoId == null ? "" : yoId;
        rows.clear();
        String ultimo = "";
        if (mensajes != null) {
            for (Mensaje mensaje : mensajes) {
                String clave = TimeFormat.claveDia(mensaje.enviadoEn);
                if (!clave.equals(ultimo)) {
                    rows.add(Row.fecha(mensaje.enviadoEn));
                    ultimo = clave;
                }
                rows.add(Row.mensaje(mensaje));
            }
        }
        notifyDataSetChanged();
    }

    public void setHighlight(String query) {
        highlight = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        notifyDataSetChanged();
    }

    public int countMatches() {
        if (highlight.isEmpty()) {
            return 0;
        }
        int n = 0;
        for (Row row : rows) {
            if (!row.fecha && row.mensaje.contenido.toLowerCase(Locale.ROOT).contains(highlight)) {
                n++;
            }
        }
        return n;
    }

    public int firstMatchPosition() {
        if (highlight.isEmpty()) {
            return -1;
        }
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            if (!row.fecha && row.mensaje.contenido.toLowerCase(Locale.ROOT).contains(highlight)) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public int getItemViewType(int position) {
        return rows.get(position).fecha ? FECHA : MENSAJE;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == FECHA) {
            return new FechaHolder(ItemFechaBinding.inflate(inflater, parent, false));
        }
        return new MensajeHolder(ItemMensajeBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Row row = rows.get(position);
        if (holder instanceof FechaHolder) {
            FechaHolder fecha = (FechaHolder) holder;
            fecha.binding.etiqueta.setText(TimeFormat.etiquetaDia(fecha.itemView.getContext(), row.millis));
            return;
        }
        MensajeHolder mensajeHolder = (MensajeHolder) holder;
        Mensaje mensaje = row.mensaje;
        boolean enviado = yoId.equals(mensaje.emisorId);
        ItemMensajeBinding binding = mensajeHolder.binding;
        binding.fila.setGravity(enviado ? Gravity.END : Gravity.START);
        FrameLayout wrap = (FrameLayout) binding.burbuja.getParent();
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) wrap.getLayoutParams();
        lp.gravity = enviado ? Gravity.END : Gravity.START;
        wrap.setLayoutParams(lp);

        binding.burbuja.setBackgroundResource(enviado
                ? R.drawable.bg_burbuja_enviada
                : R.drawable.bg_burbuja_recibida);
        binding.texto.setText(mensaje.contenido);
        binding.hora.setText(TimeFormat.hora(mensaje.enviadoEn));

        boolean match = !highlight.isEmpty()
                && mensaje.contenido.toLowerCase(Locale.ROOT).contains(highlight);
        binding.burbuja.setAlpha(match || highlight.isEmpty() ? 1f : 0.45f);
        if (match) {
            binding.texto.setBackgroundColor(Color.parseColor("#33F7C948"));
        } else {
            binding.texto.setBackgroundColor(Color.TRANSPARENT);
        }

        if (enviado) {
            binding.palomitas.setVisibility(View.VISIBLE);
            String estado = MessageStatus.normalize(mensaje.estado);
            if (MessageStatus.LEIDO.equals(estado)) {
                binding.palomitas.setText("✓✓");
                binding.palomitas.setTextColor(ContextCompat.getColor(
                        binding.getRoot().getContext(), R.color.wa_tick_read));
            } else if (MessageStatus.RECIBIDO.equals(estado)) {
                binding.palomitas.setText("✓✓");
                binding.palomitas.setTextColor(ContextCompat.getColor(
                        binding.getRoot().getContext(), R.color.wa_tick));
            } else {
                binding.palomitas.setText("✓");
                binding.palomitas.setTextColor(ContextCompat.getColor(
                        binding.getRoot().getContext(), R.color.wa_tick));
            }
        } else {
            binding.palomitas.setVisibility(View.GONE);
        }

        if (mensaje.reaccion != null && !mensaje.reaccion.isEmpty()) {
            binding.reaccion.setVisibility(View.VISIBLE);
            binding.reaccion.setText(mensaje.reaccion);
        } else {
            binding.reaccion.setVisibility(View.GONE);
        }

        binding.fila.setOnLongClickListener(v -> {
            listener.onLongPress(mensaje);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    private static final class Row {
        final boolean fecha;
        final long millis;
        final Mensaje mensaje;

        private Row(boolean fecha, long millis, Mensaje mensaje) {
            this.fecha = fecha;
            this.millis = millis;
            this.mensaje = mensaje;
        }

        static Row fecha(long millis) {
            return new Row(true, millis, null);
        }

        static Row mensaje(Mensaje mensaje) {
            return new Row(false, mensaje.enviadoEn, mensaje);
        }
    }

    static class FechaHolder extends RecyclerView.ViewHolder {
        final ItemFechaBinding binding;

        FechaHolder(ItemFechaBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }

    static class MensajeHolder extends RecyclerView.ViewHolder {
        final ItemMensajeBinding binding;

        MensajeHolder(ItemMensajeBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
