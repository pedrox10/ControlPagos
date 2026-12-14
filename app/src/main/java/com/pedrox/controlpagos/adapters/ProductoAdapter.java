package com.pedrox.controlpagos.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.pedrox.controlpagos.R;
import com.pedrox.controlpagos.models.Producto;

import java.util.ArrayList;
import java.util.List;

public class ProductoAdapter extends RecyclerView.Adapter<ProductoAdapter.ViewHolder> {

    public interface OnProductoActionListener {
        void onEditar(Producto producto, int position);
        void onEliminar(Producto producto, int position);
    }

    private List<Producto> lista = new ArrayList<>();
    private OnProductoActionListener listener;

    // Filtros activos
    private String queryTexto      = "";
    private int    filtroCategoria = 0;   // 0 = todos

    public ProductoAdapter(List<Producto> lista) {
        this.lista = lista != null ? lista : new ArrayList<>();
    }

    public void setListener(OnProductoActionListener l) { this.listener = l; }

    // ── Filtros ───────────────────────────────────────────────────

    public void filtrar(String query, List<Producto> listaCompleta) {
        this.queryTexto = query != null ? query.trim().toLowerCase() : "";
        aplicarFiltros(listaCompleta);
    }

    public void filtrarCategoria(int categoriaId, List<Producto> listaCompleta) {
        this.filtroCategoria = categoriaId;
        aplicarFiltros(listaCompleta);
    }

    private void aplicarFiltros(List<Producto> listaCompleta) {
        List<Producto> resultado = new ArrayList<>();
        for (Producto p : listaCompleta) {
            boolean pasaTexto = queryTexto.isEmpty()
                    || (p.getNombre() != null && p.getNombre().toLowerCase().contains(queryTexto));
            boolean pasaCat   = filtroCategoria == 0
                    || (p.getCategoria() != null && p.getCategoria().getId() == filtroCategoria);
            if (pasaTexto && pasaCat) resultado.add(p);
        }
        lista = resultado;
        notifyDataSetChanged();
    }

    // ── Mutations ─────────────────────────────────────────────────

    public void updateProductos(List<Producto> nuevaLista) {
        lista = nuevaLista != null ? nuevaLista : new ArrayList<>();
        notifyDataSetChanged();
    }

    public void addProducto(Producto p) {
        lista.add(p);
        notifyItemInserted(lista.size() - 1);
    }

    public void updateProducto(int position, Producto p) {
        if (position >= 0 && position < lista.size()) {
            lista.set(position, p);
            notifyItemChanged(position);
        }
    }

    public void removeProducto(int position) {
        if (position >= 0 && position < lista.size()) {
            lista.remove(position);
            notifyItemRemoved(position);
        }
    }

    // ── RecyclerView ──────────────────────────────────────────────

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_producto, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        Producto p = lista.get(position);

        h.tvNombre.setText(p.getNombre());

        // Precio
        if (p.getPrecio() > 0) {
            h.tvPrecio.setText(String.format("%.1f Bs.", p.getPrecio()));
        } else {
            h.tvPrecio.setText("—");
        }

        // Chip categoría (visible solo si tiene)
        if (p.getCategoria() != null && p.getCategoria().getNombre() != null) {
            h.tvCategoria.setText(p.getCategoria().getNombre());
            h.tvCategoria.setVisibility(View.VISIBLE);
        } else {
            h.tvCategoria.setVisibility(View.GONE);
        }

        // Indicador de imagen
        String url = p.getFotoUrl();
        boolean tieneImagen = url != null && !url.isEmpty();
        h.tvTieneImagen.setText(tieneImagen ? "📷" : "—");
        h.tvTieneImagen.setTextColor(h.tvTieneImagen.getContext().getColor(
                tieneImagen ? R.color.colorInfo : android.R.color.darker_gray));

        // Habilitado — punto verde / gris
        h.tvActivo.setText("●");
        h.tvActivo.setTextSize(18);
        h.tvActivo.setTextColor(h.tvActivo.getContext().getColor(
                p.getHabilitado() == 1 ? R.color.colorSuccess : android.R.color.darker_gray));

        // En catálogo — punto azul / gris
        h.tvEnCatalogo.setText("●");
        h.tvEnCatalogo.setTextSize(18);
        h.tvEnCatalogo.setTextColor(h.tvEnCatalogo.getContext().getColor(
                p.getEnCatalogo() == 1 ? R.color.colorInfo : android.R.color.darker_gray));

        h.btnEditar.setOnClickListener(v -> {
            if (listener != null) listener.onEditar(p, h.getAdapterPosition());
        });
        h.btnEliminar.setOnClickListener(v -> {
            if (listener != null) listener.onEliminar(p, h.getAdapterPosition());
        });
    }

    @Override
    public int getItemCount() { return lista.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView       tvNombre, tvPrecio, tvCategoria, tvTieneImagen, tvActivo, tvEnCatalogo;
        MaterialButton btnEditar, btnEliminar;

        ViewHolder(@NonNull View v) {
            super(v);
            tvNombre      = v.findViewById(R.id.tvNombreProducto);
            tvPrecio      = v.findViewById(R.id.tvPrecio);
            tvCategoria   = v.findViewById(R.id.tvCategoria);
            tvTieneImagen = v.findViewById(R.id.tvTieneImagen);
            tvActivo      = v.findViewById(R.id.tvActivo);
            tvEnCatalogo  = v.findViewById(R.id.tvEnCatalogo);
            btnEditar     = v.findViewById(R.id.btnEditar);
            btnEliminar   = v.findViewById(R.id.btnEliminar);
        }
    }
}