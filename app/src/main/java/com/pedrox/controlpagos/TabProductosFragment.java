package com.pedrox.controlpagos;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.pedrox.controlpagos.adapters.CategoriaAdapter;
import com.pedrox.controlpagos.adapters.ProductoAdapter;
import com.pedrox.controlpagos.models.Categoria;
import com.pedrox.controlpagos.models.Producto;

import java.util.ArrayList;
import java.util.List;

public class TabProductosFragment extends Fragment {

    public interface Host {
        ProductoAdapter        getProductoAdapter();
        List<Producto>         getListaCompleta();
        List<Categoria>        getListaCategorias();
        ProductoAdapter.OnProductoActionListener getProductoListener();
        void onProductoAdapterCreado(ProductoAdapter adapter, EditText etBuscar);
    }

    private LinearLayout llFiltros;
    private int categoriaSeleccionada = 0;  // 0 = todos

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_tab_productos_lista, container, false);

        RecyclerView rvProductos = v.findViewById(R.id.rvProductos);
        EditText     etBuscar    = v.findViewById(R.id.etBuscarProducto);
        llFiltros                = v.findViewById(R.id.llFiltrosCategorias);

        rvProductos.setLayoutManager(new LinearLayoutManager(getContext()));

        ProductoAdapter adapter = new ProductoAdapter(new ArrayList<>());

        Host host = getParentHost();
        if (host != null) {
            adapter.setListener(host.getProductoListener());
            host.onProductoAdapterCreado(adapter, etBuscar);
        }

        rvProductos.setAdapter(adapter);

        // Búsqueda por texto
        etBuscar.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int i, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int i, int b, int c) {}
            @Override
            public void afterTextChanged(Editable s) {
                Host h = getParentHost();
                if (h != null)
                    adapter.filtrar(s.toString(), h.getListaCompleta());
            }
        });

        return v;
    }

    /**
     * Llamado por ProductosFragment después de cargar las categorías
     * para inflar los chips de filtro en el HorizontalScrollView.
     */
    public void actualizarChipsCategorias(List<Categoria> categorias, ProductoAdapter adapter, List<Producto> listaCompleta) {
        if (llFiltros == null || getContext() == null) return;
        llFiltros.removeAllViews();

        // Chip "Todos"
        llFiltros.addView(crearChip("Todos", 0, true, adapter, listaCompleta));

        for (Categoria c : categorias) {
            llFiltros.addView(crearChip(c.getNombre(), c.getId(), false, adapter, listaCompleta));
        }
    }

    private TextView crearChip(String label, int catId, boolean activo,
                               ProductoAdapter adapter, List<Producto> listaCompleta) {
        TextView chip = new TextView(requireContext());
        int px8  = dp(8);
        int px4  = dp(4);
        int px6  = dp(6);
        chip.setText(label);
        chip.setTextSize(14f);
        chip.setPadding(px8, px8, px8, px8);
        chip.setBackground(requireContext().getDrawable(
                activo ? R.drawable.bg_chip_categoria_active : R.drawable.bg_chip_categoria));
        chip.setTextColor(requireContext().getColor(
                activo ? R.color.colorPrimary : android.R.color.darker_gray));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(px6);
        chip.setLayoutParams(lp);

        chip.setOnClickListener(view -> {
            categoriaSeleccionada = catId;
            // Resetear estilos de todos los chips
            for (int i = 0; i < llFiltros.getChildCount(); i++) {
                TextView c = (TextView) llFiltros.getChildAt(i);
                c.setBackground(requireContext().getDrawable(R.drawable.bg_chip_categoria));
                c.setTextColor(requireContext().getColor(android.R.color.darker_gray));
            }
            // Activar el seleccionado
            chip.setBackground(requireContext().getDrawable(R.drawable.bg_chip_categoria_active));
            chip.setTextColor(requireContext().getColor(R.color.colorPrimary));
            // Filtrar
            adapter.filtrarCategoria(catId, listaCompleta);
        });

        return chip;
    }

    private int dp(int dp) {
        return Math.round(dp * requireContext().getResources().getDisplayMetrics().density);
    }

    @Nullable
    private Host getParentHost() {
        Fragment parent = getParentFragment();
        if (parent instanceof Host) return (Host) parent;
        return null;
    }
}