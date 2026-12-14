package com.pedrox.controlpagos;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.bumptech.glide.request.RequestOptions;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.jimmyworks.easyhttp.EasyHttp;
import com.jimmyworks.easyhttp.builder.BodyRequestBuilder;
import com.jimmyworks.easyhttp.builder.RequestBuilder;
import com.jimmyworks.easyhttp.exception.HttpException;
import com.jimmyworks.easyhttp.listener.JsonResponseListener;
import com.jimmyworks.easyhttp.listener.StringResponseListener;
import com.pedrox.controlpagos.adapters.CategoriaAdapter;
import com.pedrox.controlpagos.adapters.ProductoAdapter;
import com.pedrox.controlpagos.models.Categoria;
import com.pedrox.controlpagos.models.Producto;
import com.pedrox.controlpagos.models.TiendaConfig;
import com.pedrox.controlpagos.responses.CategoriaRespuesta;
import com.pedrox.controlpagos.responses.ProductoRespuesta;
import com.pedrox.controlpagos.responses.RespuestaLista;
import com.pedrox.controlpagos.responses.TiendaConfigRespuesta;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

import okhttp3.Headers;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class ProductosFragment extends Fragment
        implements ProductoAdapter.OnProductoActionListener,
        CategoriaAdapter.OnCategoriaActionListener,
        TabProductosFragment.Host,
        TabCategoriasFragment.Host {

    private static final String TAG          = "ProductosFragment";
    private static final int    MAX_IMG_PX   = 400;
    private static final int    JPEG_QUALITY = 78;

    // ── Vistas principales ────────────────────────────────────────
    private TabLayout            tabLayout;
    private ViewPager2           viewPager;
    private FloatingActionButton fabAdd;

    // Tab Productos
    private ProductoAdapter productoAdapter;
    private EditText        etBuscar;
    private List<Producto>  listaCompleta = new ArrayList<>();

    // Tab Categorías
    private CategoriaAdapter categoriaAdapter;
    private EditText         etNuevaCategoria;

    // Lista maestra de categorías (cargada independientemente del tab)
    private final List<Categoria> listaCategorias = new ArrayList<>();

    // Dialog imagen
    private ImageView ivFotoDialog;
    private Bitmap    imagenBitmap;

    // ── Launcher galería ─────────────────────────────────────────
    private final ActivityResultLauncher<Intent> galeriaLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null)
                    procesarImagen(result.getData().getData());
            });

    // ── onCreateView ──────────────────────────────────────────────
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_admin_productos, container, false);

        tabLayout = v.findViewById(R.id.tabLayoutProductos);
        viewPager = v.findViewById(R.id.viewPagerProductos);
        fabAdd    = v.findViewById(R.id.fabAddProducto);
        ImageButton btnConfigTienda = v.findViewById(R.id.btnConfigTienda);

        configurarViewPager();
        configurarTabs();

        fabAdd.setOnClickListener(view -> mostrarDialogProducto(null, -1));
        btnConfigTienda.setOnClickListener(view -> mostrarModalTienda());

        return v;
    }

    // ── ViewPager2 + Tabs ─────────────────────────────────────────
    private void configurarViewPager() {
        viewPager.setUserInputEnabled(false);   // sin cambio de tab al deslizar; solo con las pestañas
        viewPager.setAdapter(new androidx.viewpager2.adapter.FragmentStateAdapter(this) {
            @NonNull
            @Override
            public Fragment createFragment(int position) {
                return position == 0 ? new TabProductosFragment() : new TabCategoriasFragment();
            }
            @Override
            public int getItemCount() { return 2; }
        });
        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                fabAdd.setVisibility(position == 0 ? View.VISIBLE : View.GONE);
            }
        });
    }

    private void configurarTabs() {
        new TabLayoutMediator(tabLayout, viewPager, (tab, position) ->
                tab.setText(position == 0 ? "Productos" : "Categorías")
        ).attach();
    }

    // ══════════════════════════════════════════════════════════════
    //  TabProductosFragment.Host
    // ══════════════════════════════════════════════════════════════
    @Override
    public ProductoAdapter getProductoAdapter() { return productoAdapter; }

    @Override
    public List<Producto> getListaCompleta() { return listaCompleta; }

    @Override
    public List<Categoria> getListaCategorias() {
        return listaCategorias;
    }

    @Override
    public ProductoAdapter.OnProductoActionListener getProductoListener() { return this; }

    @Override
    public void onProductoAdapterCreado(ProductoAdapter adapter, EditText etBuscar) {
        this.productoAdapter = adapter;
        this.etBuscar        = etBuscar;
        // Cargar categorías primero (necesarias para chips y dialog de producto)
        cargarCategorias();
        cargarProductos();
    }

    // ══════════════════════════════════════════════════════════════
    //  TabCategoriasFragment.Host
    // ══════════════════════════════════════════════════════════════
    @Override
    public CategoriaAdapter.OnCategoriaActionListener getCategoriaListener() { return this; }

    @Override
    public void onCategoriaAdapterCreado(CategoriaAdapter adapter, EditText etNuevaCategoria) {
        this.categoriaAdapter  = adapter;
        this.etNuevaCategoria  = etNuevaCategoria;
        // Si ya tenemos categorías cargadas, actualizar el adapter del tab inmediatamente
        if (!listaCategorias.isEmpty() && categoriaAdapter != null) {
            categoriaAdapter.update(listaCategorias);
        }
    }

    @Override
    public void onAgregarCategoria(String nombre) { agregarCategoria(nombre); }

    // ══════════════════════════════════════════════════════════════
    //  MODAL CONFIGURACIÓN TIENDA
    // ══════════════════════════════════════════════════════════════
    private void mostrarModalTienda() {
        View view = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_config_tienda, null);

        EditText etNombre      = view.findViewById(R.id.etTiendaNombre);
        EditText etDescripcion = view.findViewById(R.id.etTiendaDescripcion);
        EditText etCiudad      = view.findViewById(R.id.etTiendaCiudad);
        EditText etWhatsapp    = view.findViewById(R.id.etTiendaWhatsapp);

        RequestBuilder rb = EasyHttp.get(getContext(), Constants.API_BASE_URL + "tienda/config");
        rb.getOkHttpClientBuilder().addInterceptor(HttpClient.interceptor(getContext()));
        rb.build().getJsonAsObject(TiendaConfigRespuesta.class,
                new JsonResponseListener<TiendaConfigRespuesta>() {
                    @Override
                    public void onSuccess(@NonNull Headers h, @NonNull TiendaConfigRespuesta r) {
                        if (!isAdded()) return;
                        if (!r.isError() && r.getData() != null) {
                            TiendaConfig t = r.getData();
                            etNombre.setText(t.getNombre());
                            etDescripcion.setText(t.getDescripcion());
                            etCiudad.setText(t.getCiudad());
                            etWhatsapp.setText(t.getWhatsapp());
                        }
                    }
                    @Override
                    public void onError(@NonNull HttpException e) {
                        Log.e(TAG, "Error cargando tienda: " + e.getMessage());
                    }
                });

        new AlertDialog.Builder(requireContext())
                .setTitle("⚙ Configuración de la tienda")
                .setView(view)
                .setPositiveButton("Guardar", (dialog, which) -> {
                    String nombre = etNombre.getText().toString().trim();
                    if (nombre.isEmpty()) {
                        Toast.makeText(getContext(), "El nombre no puede estar vacío", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    guardarTienda(nombre,
                            etDescripcion.getText().toString().trim(),
                            etCiudad.getText().toString().trim(),
                            etWhatsapp.getText().toString().trim());
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void guardarTienda(String nombre, String descripcion,
                               String ciudad, String whatsapp) {
        JSONObject obj = new JSONObject();
        try {
            obj.put("nombre",      nombre);
            obj.put("descripcion", descripcion);
            obj.put("ciudad",      ciudad);
            obj.put("whatsapp",    whatsapp);
        } catch (JSONException e) { e.printStackTrace(); }

        BodyRequestBuilder rb = EasyHttp.post(getContext(), Constants.API_BASE_URL + "tienda/guardar");
        rb.getOkHttpClientBuilder().addInterceptor(HttpClient.interceptor(getContext()));
        rb.stringBody("application/json; charset=utf-8", obj.toString())
                .build()
                .getJsonAsObject(TiendaConfigRespuesta.class,
                        new JsonResponseListener<TiendaConfigRespuesta>() {
                            @Override
                            public void onSuccess(@NonNull Headers h, @NonNull TiendaConfigRespuesta r) {
                                if (!isAdded()) return;
                                Toast.makeText(getContext(),
                                        r.isError() ? r.getMensaje() : "✓ Configuración guardada",
                                        Toast.LENGTH_SHORT).show();
                            }
                            @Override
                            public void onError(@NonNull HttpException e) {
                                if (!isAdded()) return;
                                Log.d("app", e.getMessage());
                                Toast.makeText(getContext(), e.getMessage(), Toast.LENGTH_SHORT).show();
                            }
                        });
    }

    // ══════════════════════════════════════════════════════════════
    //  API — Productos
    // ══════════════════════════════════════════════════════════════
    private void cargarProductos() {
        RequestBuilder builder = EasyHttp.get(getContext(), Constants.API_BASE_URL + "productos");
        builder.getOkHttpClientBuilder().addInterceptor(HttpClient.interceptor(getContext()));
        builder.build().getAsString(new StringResponseListener() {
            @Override
            public void onSuccess(@NonNull Headers headers, @NonNull String body) {
                if (!isAdded() || getContext() == null) return;
                try {
                    Type tipo = new TypeToken<RespuestaLista<Producto>>() {}.getType();
                    RespuestaLista<Producto> respuesta = new Gson().fromJson(body, tipo);
                    if (!respuesta.isError()) {
                        listaCompleta.clear();
                        listaCompleta.addAll(respuesta.getData());
                        if (productoAdapter != null)
                            productoAdapter.updateProductos(new ArrayList<>(listaCompleta));
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error parseando productos", e);
                }
            }
            @Override
            public void onError(@NonNull HttpException e) {
                if (!isAdded()) return;
                Log.e(TAG, "Error HTTP productos: " + e.getMessage());
            }
        });
    }

    @Override
    public void onEditar(Producto producto, int position) {
        mostrarDialogProducto(producto, position);
    }

    @Override
    public void onEliminar(Producto producto, int position) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Eliminar Producto")
                .setMessage("¿Eliminar \"" + producto.getNombre() + "\"?")
                .setPositiveButton("Eliminar", (d, w) -> {
                    JSONObject obj = new JSONObject();
                    try { obj.put("id", producto.getId()); } catch (JSONException e) { e.printStackTrace(); }
                    BodyRequestBuilder rb = EasyHttp.post(getContext(), Constants.API_BASE_URL + "producto/delete");
                    rb.getOkHttpClientBuilder().addInterceptor(HttpClient.interceptor(getContext()));
                    rb.stringBody("application/json; charset=utf-8", obj.toString())
                            .build()
                            .getJsonAsObject(ProductoRespuesta.class, new JsonResponseListener<ProductoRespuesta>() {
                                @Override
                                public void onSuccess(@NonNull Headers h, @NonNull ProductoRespuesta r) {
                                    if (!isAdded()) return;
                                    if (!r.isError()) {
                                        listaCompleta.remove(producto);
                                        if (productoAdapter != null) productoAdapter.removeProducto(position);
                                        Toast.makeText(getContext(), "Producto eliminado", Toast.LENGTH_SHORT).show();
                                    } else {
                                        Toast.makeText(getContext(), r.getMensaje(), Toast.LENGTH_SHORT).show();
                                    }
                                }
                                @Override
                                public void onError(@NonNull HttpException e) {
                                    if (!isAdded()) return;
                                    Toast.makeText(getContext(), e.getMessage(), Toast.LENGTH_SHORT).show();
                                }
                            });
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    // ── Dialog agregar / editar producto ─────────────────────────
    private void mostrarDialogProducto(@Nullable Producto productoEditar, int position) {
        imagenBitmap = null;

        View view = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_accion_producto, null);

        EditText       etNombre = view.findViewById(R.id.etNombreProducto);
        EditText       etPrecio = view.findViewById(R.id.etPrecioProducto);
        ivFotoDialog            = view.findViewById(R.id.ivFotoProducto);
        Spinner        spinner  = view.findViewById(R.id.spinnerCategoria);
        SwitchMaterial swHab   = view.findViewById(R.id.swProductoHabilitado);
        SwitchMaterial swCat   = view.findViewById(R.id.swEnCatalogo);

        // Primer item siempre "Sin categoría" (id=0)
        List<Categoria> cats = new ArrayList<>();
        Categoria sinCategoria = new Categoria();
        sinCategoria.setId(0);
        sinCategoria.setNombre("Sin categoría");
        cats.add(sinCategoria);
        cats.addAll(listaCategorias);

        ArrayAdapter<Categoria> spinnerAdapter = new ArrayAdapter<>(
                requireContext(), android.R.layout.simple_spinner_item, cats);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(spinnerAdapter);

        boolean esEdicion = productoEditar != null;
        if (esEdicion) {
            etNombre.setText(productoEditar.getNombre());
            double precioActual = productoEditar.getPrecio();
            // Sin ".0" cuando es entero (10.0 -> "10"); con decimales si los tiene (12.5 -> "12.5")
            etPrecio.setText(precioActual > 0
                    ? (precioActual == Math.floor(precioActual)
                    ? String.valueOf((long) precioActual)
                    : String.valueOf(precioActual))
                    : "");
            swHab.setChecked(productoEditar.getHabilitado() == 1);
            swCat.setChecked(productoEditar.getEnCatalogo() == 1);
            // Seleccionar categoría actual; si es null queda en posición 0 ("Sin categoría")
            if (productoEditar.getCategoria() != null) {
                int catId = productoEditar.getCategoria().getId();
                for (int i = 1; i < cats.size(); i++) {   // empieza en 1, saltando "Sin categoría"
                    if (cats.get(i).getId() == catId) {
                        spinner.setSelection(i);
                        break;
                    }
                }
            }
            // Previsualizar foto existente en el dialog
            String fotoActual = productoEditar.getFotoUrl();
            if (fotoActual != null && !fotoActual.isEmpty()) {
                Glide.with(requireContext())
                        .load(Constants.API_BASE_URL + fotoActual)
                        .apply(new RequestOptions()
                                .transform(new RoundedCorners(8))
                                .placeholder(R.drawable.box_24px)
                                .error(R.drawable.box_24px))
                        .into(ivFotoDialog);
                ivFotoDialog.setPadding(0, 0, 0, 0);
            }
        }

        // Precio con decimales (no depende del inputType del XML)
        etPrecio.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        // "Mostrar en catálogo" depende de "Habilitado para pedidos":
        // si no está habilitado, el switch de catálogo se apaga y queda bloqueado.
        if (!swHab.isChecked()) swCat.setChecked(false);
        swCat.setEnabled(swHab.isChecked());
        swHab.setOnCheckedChangeListener((btn, habilitado) -> {
            if (!habilitado) swCat.setChecked(false);
            swCat.setEnabled(habilitado);
        });

        view.findViewById(R.id.btnSeleccionarFoto).setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_PICK);
            intent.setType("image/*");
            galeriaLauncher.launch(intent);
        });

        new AlertDialog.Builder(requireContext())
                .setTitle(esEdicion ? "Editar Producto" : "Agregar Producto")
                .setView(view)
                .setPositiveButton("Guardar", (dialog, which) -> {
                    String nombre = etNombre.getText().toString().trim();
                    if (nombre.isEmpty()) {
                        Toast.makeText(getContext(), "El nombre no puede estar vacío", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    double precio = 0;
                    try { precio = Double.parseDouble(etPrecio.getText().toString().trim().replace(',', '.')); }
                    catch (NumberFormatException ignored) {}

                    // id=0 → "Sin categoría" → el backend guarda null en la BD
                    int categoriaId = 0;
                    if (spinner.getSelectedItem() instanceof Categoria)
                        categoriaId = ((Categoria) spinner.getSelectedItem()).getId();

                    final double  precioFinal = precio;
                    final int     catIdFinal  = categoriaId;
                    final boolean habFinal    = swHab.isChecked();
                    final boolean catWebFinal = habFinal && swCat.isChecked();   // catálogo solo si está habilitado

                    if (imagenBitmap != null) {
                        subirImagenYGuardar(nombre, precioFinal, catIdFinal,
                                habFinal, catWebFinal, productoEditar, position, imagenBitmap);
                    } else {
                        guardarProducto(nombre, precioFinal, catIdFinal, habFinal, catWebFinal,
                                productoEditar != null ? productoEditar.getId() : 0,
                                productoEditar != null ? productoEditar.getFotoUrl() : null,
                                position);
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void procesarImagen(Uri uri) {
        try {
            InputStream is = requireContext().getContentResolver().openInputStream(uri);
            Bitmap original = BitmapFactory.decodeStream(is);
            if (is != null) is.close();
            int w = original.getWidth(), h = original.getHeight();
            float ratio = (float) w / h;
            int nW, nH;
            if (w > h) { nW = Math.min(w, MAX_IMG_PX); nH = Math.round(nW / ratio); }
            else        { nH = Math.min(h, MAX_IMG_PX); nW = Math.round(nH * ratio); }
            imagenBitmap = Bitmap.createScaledBitmap(original, nW, nH, true);
            if (ivFotoDialog != null) {
                ivFotoDialog.setImageBitmap(imagenBitmap);
                ivFotoDialog.setPadding(0, 0, 0, 0);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error procesando imagen", e);
            Toast.makeText(getContext(), "No se pudo cargar la imagen", Toast.LENGTH_SHORT).show();
        }
    }

    private void subirImagenYGuardar(String nombre, double precio, int catId,
                                     boolean habilitado, boolean enCatalogo,
                                     @Nullable Producto productoEditar, int position,
                                     Bitmap bitmap) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, baos);
        byte[] bytes    = baos.toByteArray();
        String filename = "producto_" + System.currentTimeMillis() + ".jpg";

        new Thread(() -> {
            try {
                OkHttpClient client = new OkHttpClient.Builder()
                        .addInterceptor(HttpClient.interceptor(requireContext()))
                        .build();
                RequestBody body = new MultipartBody.Builder()
                        .setType(MultipartBody.FORM)
                        .addFormDataPart("foto", filename,
                                RequestBody.create(bytes, MediaType.parse("image/jpeg")))
                        .addFormDataPart("nombre",       nombre)
                        .addFormDataPart("precio",       String.valueOf(precio))
                        .addFormDataPart("habilitado",   habilitado ? "1" : "0")
                        .addFormDataPart("en_catalogo",  enCatalogo  ? "1" : "0")
                        .addFormDataPart("categoria_id", String.valueOf(catId))
                        .build();

                // Si es edición, agregar id
                if (productoEditar != null) {
                    body = new MultipartBody.Builder()
                            .setType(MultipartBody.FORM)
                            .addFormDataPart("id",           String.valueOf(productoEditar.getId()))
                            .addFormDataPart("foto", filename,
                                    RequestBody.create(bytes, MediaType.parse("image/jpeg")))
                            .addFormDataPart("nombre",       nombre)
                            .addFormDataPart("precio",       String.valueOf(precio))
                            .addFormDataPart("habilitado",   habilitado ? "1" : "0")
                            .addFormDataPart("en_catalogo",  enCatalogo  ? "1" : "0")
                            .addFormDataPart("categoria_id", String.valueOf(catId))
                            .build();
                }

                String url = Constants.API_BASE_URL + (productoEditar != null ? "producto/edit" : "producto/add");
                Response response = client.newCall(
                        new Request.Builder().url(url).post(body).build()
                ).execute();
                String respBody = response.body() != null ? response.body().string() : "";
                ProductoRespuesta r = new Gson().fromJson(respBody, ProductoRespuesta.class);

                requireActivity().runOnUiThread(() -> {
                    if (!isAdded()) return;
                    Toast.makeText(getContext(), r.getMensaje(), Toast.LENGTH_SHORT).show();
                    if (!r.isError() && productoAdapter != null) {
                        Producto guardado = r.getData();
                        if (productoEditar != null) {
                            for (int i = 0; i < listaCompleta.size(); i++) {
                                if (listaCompleta.get(i).getId() == guardado.getId()) {
                                    listaCompleta.set(i, guardado); break;
                                }
                            }
                            if (position >= 0) productoAdapter.updateProducto(position, guardado);
                        } else {
                            listaCompleta.add(guardado);
                            productoAdapter.addProducto(guardado);
                        }
                    }
                });
            } catch (Exception e) {
                Log.e(TAG, "Error subiendo imagen", e);
                requireActivity().runOnUiThread(() -> {
                    if (!isAdded()) return;
                    Toast.makeText(getContext(), "Error al subir imagen", Toast.LENGTH_SHORT).show();
                });
            }
        }).start();
    }

    private void guardarProducto(String nombre, double precio, int categoriaId,
                                 boolean habilitado, boolean enCatalogo,
                                 int id, @Nullable String fotoUrl, int position) {
        JSONObject obj = new JSONObject();
        try {
            if (id > 0) obj.put("id", id);
            obj.put("nombre",       nombre);
            obj.put("precio",       precio);
            obj.put("categoria_id", categoriaId);
            obj.put("habilitado",   habilitado ? 1 : 0);
            obj.put("en_catalogo",  enCatalogo  ? 1 : 0);
            if (fotoUrl != null) obj.put("foto_url", fotoUrl);
        } catch (JSONException e) { e.printStackTrace(); }

        BodyRequestBuilder rb = EasyHttp.post(getContext(),
                Constants.API_BASE_URL + (id > 0 ? "producto/edit" : "producto/add"));
        rb.getOkHttpClientBuilder().addInterceptor(HttpClient.interceptor(getContext()));
        rb.stringBody("application/json; charset=utf-8", obj.toString())
                .build()
                .getJsonAsObject(ProductoRespuesta.class, new JsonResponseListener<ProductoRespuesta>() {
                    @Override
                    public void onSuccess(@NonNull Headers h, @NonNull ProductoRespuesta r) {
                        if (!isAdded()) return;
                        Toast.makeText(getContext(), r.getMensaje(), Toast.LENGTH_SHORT).show();
                        if (!r.isError() && productoAdapter != null) {
                            Producto guardado = r.getData();
                            if (id > 0) {
                                for (int i = 0; i < listaCompleta.size(); i++) {
                                    if (listaCompleta.get(i).getId() == guardado.getId()) {
                                        listaCompleta.set(i, guardado); break;
                                    }
                                }
                                if (position >= 0) productoAdapter.updateProducto(position, guardado);
                            } else {
                                listaCompleta.add(guardado);
                                productoAdapter.addProducto(guardado);
                            }
                        }
                    }
                    @Override
                    public void onError(@NonNull HttpException e) {
                        if (!isAdded()) return;
                        Toast.makeText(getContext(), e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // ══════════════════════════════════════════════════════════════
    //  API — Categorías
    // ══════════════════════════════════════════════════════════════
    private void cargarCategorias() {
        RequestBuilder builder = EasyHttp.get(getContext(), Constants.API_BASE_URL + "categorias");
        builder.getOkHttpClientBuilder().addInterceptor(HttpClient.interceptor(getContext()));
        builder.build().getAsString(new StringResponseListener() {
            @Override
            public void onSuccess(@NonNull Headers h, @NonNull String body) {
                if (!isAdded() || getContext() == null) return;
                try {
                    Type tipo = new TypeToken<RespuestaLista<Categoria>>() {}.getType();
                    RespuestaLista<Categoria> resp = new Gson().fromJson(body, tipo);
                    if (!resp.isError()) {
                        // Guardar en lista maestra (disponible para dialog y chips sin depender del tab)
                        listaCategorias.clear();
                        listaCategorias.addAll(resp.getData());

                        // Actualizar adapter del tab de Categorías si ya está montado
                        if (categoriaAdapter != null)
                            categoriaAdapter.update(listaCategorias);

                        // Actualizar chips de filtro en el tab de Productos
                        Fragment tabProd = getChildFragmentManager().findFragmentByTag("f0");
                        if (tabProd instanceof TabProductosFragment && productoAdapter != null) {
                            ((TabProductosFragment) tabProd).actualizarChipsCategorias(
                                    listaCategorias, productoAdapter, listaCompleta);
                        }
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error parseando categorías", e);
                }
            }
            @Override
            public void onError(@NonNull HttpException e) {
                if (!isAdded()) return;
                Log.e(TAG, "Error HTTP categorías: " + e.getMessage());
            }
        });
    }

    private void agregarCategoria(String nombre) {
        JSONObject obj = new JSONObject();
        try { obj.put("nombre", nombre); } catch (JSONException e) { e.printStackTrace(); }
        BodyRequestBuilder rb = EasyHttp.post(getContext(), Constants.API_BASE_URL + "categoria/add");
        rb.getOkHttpClientBuilder().addInterceptor(HttpClient.interceptor(getContext()));
        rb.stringBody("application/json; charset=utf-8", obj.toString())
                .build()
                .getJsonAsObject(CategoriaRespuesta.class, new JsonResponseListener<CategoriaRespuesta>() {
                    @Override
                    public void onSuccess(@NonNull Headers h, @NonNull CategoriaRespuesta r) {
                        if (!isAdded()) return;
                        if (!r.isError()) {
                            if (categoriaAdapter  != null) categoriaAdapter.add(r.getData());
                            if (etNuevaCategoria  != null) etNuevaCategoria.setText("");
                            Toast.makeText(getContext(), "Categoría agregada", Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(getContext(), r.getMensaje(), Toast.LENGTH_SHORT).show();
                        }
                    }
                    @Override
                    public void onError(@NonNull HttpException e) {
                        if (!isAdded()) return;
                        Toast.makeText(getContext(), e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    @Override
    public void onEditar(Categoria categoria, int position) {
        View v = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_accion_sector, null);
        EditText et = v.findViewById(R.id.etNombreSector);
        et.setText(categoria.getNombre());
        new AlertDialog.Builder(requireContext())
                .setTitle("Editar Categoría")
                .setView(v)
                .setPositiveButton("Guardar", (d, w) -> {
                    String nuevoNombre = et.getText().toString().trim();
                    if (nuevoNombre.isEmpty()) return;
                    JSONObject obj = new JSONObject();
                    try { obj.put("id", categoria.getId()); obj.put("nombre", nuevoNombre); }
                    catch (JSONException e) { e.printStackTrace(); }
                    BodyRequestBuilder rb = EasyHttp.post(getContext(), Constants.API_BASE_URL + "categoria/edit");
                    rb.getOkHttpClientBuilder().addInterceptor(HttpClient.interceptor(getContext()));
                    rb.stringBody("application/json; charset=utf-8", obj.toString())
                            .build()
                            .getJsonAsObject(CategoriaRespuesta.class, new JsonResponseListener<CategoriaRespuesta>() {
                                @Override
                                public void onSuccess(@NonNull Headers h, @NonNull CategoriaRespuesta r) {
                                    if (!isAdded()) return;
                                    if (!r.isError() && categoriaAdapter != null)
                                        categoriaAdapter.update(position, r.getData());
                                    Toast.makeText(getContext(), r.getMensaje(), Toast.LENGTH_SHORT).show();
                                }
                                @Override
                                public void onError(@NonNull HttpException e) {
                                    if (!isAdded()) return;
                                    Toast.makeText(getContext(), e.getMessage(), Toast.LENGTH_SHORT).show();
                                }
                            });
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    @Override
    public void onEliminar(Categoria categoria, int position) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Eliminar Categoría")
                .setMessage("¿Eliminar \"" + categoria.getNombre() + "\"?\nLos productos quedarán sin categoría.")
                .setPositiveButton("Eliminar", (d, w) -> {
                    JSONObject obj = new JSONObject();
                    try { obj.put("id", categoria.getId()); } catch (JSONException e) { e.printStackTrace(); }
                    BodyRequestBuilder rb = EasyHttp.post(getContext(), Constants.API_BASE_URL + "categoria/delete");
                    rb.getOkHttpClientBuilder().addInterceptor(HttpClient.interceptor(getContext()));
                    rb.stringBody("application/json; charset=utf-8", obj.toString())
                            .build()
                            .getJsonAsObject(CategoriaRespuesta.class, new JsonResponseListener<CategoriaRespuesta>() {
                                @Override
                                public void onSuccess(@NonNull Headers h, @NonNull CategoriaRespuesta r) {
                                    if (!isAdded()) return;
                                    if (!r.isError() && categoriaAdapter != null)
                                        categoriaAdapter.remove(position);
                                    Toast.makeText(getContext(),
                                            r.isError() ? r.getMensaje() : "Categoría eliminada",
                                            Toast.LENGTH_SHORT).show();
                                }
                                @Override
                                public void onError(@NonNull HttpException e) {
                                    if (!isAdded()) return;
                                    Toast.makeText(getContext(), e.getMessage(), Toast.LENGTH_SHORT).show();
                                }
                            });
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }
}