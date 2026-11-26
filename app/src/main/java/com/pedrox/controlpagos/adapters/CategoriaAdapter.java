package com.pedrox.controlpagos.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.pedrox.controlpagos.R;
import com.pedrox.controlpagos.models.Categoria;

import java.util.List;

public class CategoriaAdapter extends RecyclerView.Adapter<CategoriaAdapter.CategoriaViewHolder> {

    public interface OnCategoriaActionListener {
        void onEditar(Categoria categoria, int position);
        void onEliminar(Categoria categoria, int position);
    }

    private final List<Categoria> lista;
    private OnCategoriaActionListener listener;

    public CategoriaAdapter(List<Categoria> lista) {
        this.lista = lista;
    }

    public void setListener(OnCategoriaActionListener listener) {
        this.listener = listener;
    }

    public void update(List<Categoria> nuevas) {
        lista.clear();
        lista.addAll(nuevas);
        notifyDataSetChanged();
    }

    public void add(Categoria c) {
        lista.add(c);
        notifyItemInserted(lista.size() - 1);
    }

    public void update(int position, Categoria c) {
        lista.set(position, c);
        notifyItemChanged(position);
    }

    public void remove(int position) {
        lista.remove(position);
        notifyItemRemoved(position);
    }

    /** Devuelve la lista actual — útil para poblar el Spinner de productos. */
    public List<Categoria> getLista() { return lista; }

    @NonNull
    @Override
    public CategoriaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_categoria, parent, false);
        return new CategoriaViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull CategoriaViewHolder h, int position) {
        Categoria cat = lista.get(position);
        h.tvNombre.setText(cat.getNombre());
        int cant = cat.getCantidadProductos();
        h.tvCantidad.setText(cant > 0 ? cant + " producto" + (cant != 1 ? "s" : "") : "Sin productos");

        h.btnEditar.setOnClickListener(v -> {
            if (listener != null) listener.onEditar(cat, h.getAdapterPosition());
        });
        h.btnEliminar.setOnClickListener(v -> {
            if (listener != null) listener.onEliminar(cat, h.getAdapterPosition());
        });
    }

    @Override
    public int getItemCount() { return lista.size(); }

    static class CategoriaViewHolder extends RecyclerView.ViewHolder {
        TextView tvNombre, tvCantidad;
        MaterialButton btnEditar, btnEliminar;

        CategoriaViewHolder(@NonNull View v) {
            super(v);
            tvNombre    = v.findViewById(R.id.tvNombreCategoria);
            tvCantidad  = v.findViewById(R.id.tvCantidadProductos);
            btnEditar   = v.findViewById(R.id.btnEditarCategoria);
            btnEliminar = v.findViewById(R.id.btnEliminarCategoria);
        }
    }
}
