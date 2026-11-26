package com.pedrox.controlpagos;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.pedrox.controlpagos.adapters.CategoriaAdapter;

import java.util.ArrayList;

public class TabCategoriasFragment extends Fragment {

    public interface Host {
        CategoriaAdapter.OnCategoriaActionListener getCategoriaListener();
        void onCategoriaAdapterCreado(CategoriaAdapter adapter, EditText etNuevaCategoria);
        void onAgregarCategoria(String nombre);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_tab_categorias, container, false);

        RecyclerView rvCategorias     = v.findViewById(R.id.rvCategorias);
        EditText     etNuevaCategoria = v.findViewById(R.id.etNuevaCategoria);

        rvCategorias.setLayoutManager(new LinearLayoutManager(getContext()));

        CategoriaAdapter adapter = new CategoriaAdapter(new ArrayList<>());

        Host host = getParentHost();
        if (host != null) {
            adapter.setListener(host.getCategoriaListener());
            host.onCategoriaAdapterCreado(adapter, etNuevaCategoria);
        }

        rvCategorias.setAdapter(adapter);

        v.findViewById(R.id.btnAgregarCategoria).setOnClickListener(btn -> {
            String nombre = etNuevaCategoria.getText().toString().trim();
            if (nombre.isEmpty()) {
                Toast.makeText(getContext(), "Escribe un nombre para la categoría", Toast.LENGTH_SHORT).show();
                return;
            }
            Host h = getParentHost();
            if (h != null) h.onAgregarCategoria(nombre);
        });

        return v;
    }

    @Nullable
    private Host getParentHost() {
        Fragment parent = getParentFragment();
        if (parent instanceof Host) return (Host) parent;
        return null;
    }
}