package com.pedrox.controlpagos;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TableLayout;
import android.widget.ScrollView;
import android.widget.TableRow;
import android.widget.TextView;
import android.widget.Toast;
import android.content.Context;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.navigation.Navigation;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.jimmyworks.easyhttp.EasyHttp;
import com.jimmyworks.easyhttp.builder.BodyRequestBuilder;
import com.jimmyworks.easyhttp.builder.RequestBuilder;
import com.jimmyworks.easyhttp.exception.HttpException;
import com.jimmyworks.easyhttp.listener.JsonResponseListener;
import com.jimmyworks.easyhttp.listener.StringResponseListener;
import com.pedrox.controlpagos.adapters.PagoAdapter;
import com.pedrox.controlpagos.adapters.ProductoPedidoAdapter;
import com.pedrox.controlpagos.models.Nota;
import com.pedrox.controlpagos.models.Pago;
import com.pedrox.controlpagos.models.Pedido;
import com.pedrox.controlpagos.models.Producto;
import com.pedrox.controlpagos.models.ProductoPedido;
import com.pedrox.controlpagos.models.Usuario;
import com.pedrox.controlpagos.responses.NotaRespuesta;
import com.pedrox.controlpagos.responses.NotasListaRespuesta;
import com.pedrox.controlpagos.responses.PagoRespuesta;
import com.pedrox.controlpagos.responses.PedidoRespuesta;
import com.pedrox.controlpagos.responses.ProductoPedidoRespuesta;
import com.pedrox.controlpagos.responses.RespuestaLista;
import com.pedrox.controlpagos.viewmodels.ClientesViewModel;

import org.json.JSONException;
import org.json.JSONObject;

import java.lang.reflect.Type;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import okhttp3.Headers;
import androidx.lifecycle.ViewModelProvider;

public class DetallePedidoFragment extends Fragment {

    private static final String ARG_PEDIDO = "pedido";

    private Usuario usuario;
    private Pedido pedido;
    private TextView tvFechaEntrega, tvTotalPedido, tvCuotasDePedido, tvCliente, tvSaldoPedido, tvPagadoPedido;
    private MaterialButton btnEditarPedido, btnEliminarPedido, btnAddProductoPedido, btnAgregarPago;
    private RecyclerView rvPagos;
    private ProductoPedidoAdapter productoPedidoAdapter;
    private PagoAdapter pagoAdapter;
    private TableLayout tableLayout;
    private String rolUsuario;
    List<Producto> listaProductos = new ArrayList<>();
    ArrayAdapter<String> productoAdapter;
    List<String> nombresProductos = new ArrayList<>();
    Producto productoSeleccionado;
    int cantidad;
    InputFilter[] filtro;
    MaterialButton btnReporteResumido, btnReporteDetallado;
    private ClientesViewModel clientesViewModel;

    // ── Notas del pedido ──────────────────────────────────────────────────────
    private MaterialButton btnVerNotas, btnAgregarNota;
    private TextView       tvNotasBadge;
    private final List<Nota> listaNotas = new ArrayList<>();
    private boolean notasCargadas = false;

    // ── Helper para POST con interceptor ─────────────────────────────────────
    // Centraliza la creación de requests POST para no repetir el interceptor
    private BodyRequestBuilder post(String url) {
        BodyRequestBuilder rb = EasyHttp.post(getContext(), url);
        HttpClient.applyPost(rb.getOkHttpClientBuilder(), getContext());
        return rb;
    }

    // ── Helper para GET con interceptor ──────────────────────────────────────
    private RequestBuilder get(String url) {
        RequestBuilder rb = EasyHttp.get(getContext(), url);
        HttpClient.applyGet(rb.getOkHttpClientBuilder(), getContext());
        return rb;
    }


    public static DetallePedidoFragment newInstance(Pedido pedido) {
        DetallePedidoFragment fragment = new DetallePedidoFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_PEDIDO, pedido);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (listaProductos.isEmpty()) {
            cargarProductos();
        }
        usuario = AppSession.getUsuarioActual();
        if (getArguments() != null) {
            pedido = (Pedido) getArguments().getSerializable(ARG_PEDIDO);
        }
        filtro = new InputFilter[]{
                (source, start, end, dest, dstart, dend) -> {
                    String resultado = dest.subSequence(0, dstart)
                            + source.toString()
                            + dest.subSequence(dend, dest.length());
                    if (resultado.matches("^\\d{0,4}(\\.\\d{0,1})?$")) {
                        return null;
                    } else {
                        return "";
                    }
                }
        };
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        rolUsuario = AppSession.getUsuarioActual().getRol();
        View view = inflater.inflate(R.layout.fragment_detalle_pedido, container, false);

        if (pedido == null) {
            Toast.makeText(getContext(), "Error: No se pudo cargar la información del pedido.", Toast.LENGTH_LONG).show();
            return view;
        }

        clientesViewModel = new ViewModelProvider(requireActivity()).get(ClientesViewModel.class);

        tvFechaEntrega   = view.findViewById(R.id.tvDetallePedidoFecha);
        tvCliente        = view.findViewById(R.id.tvCliente);
        tvTotalPedido    = view.findViewById(R.id.tvTotalPedido);
        tvPagadoPedido   = view.findViewById(R.id.tvPagadoPedido);
        tvCuotasDePedido = view.findViewById(R.id.tvCuotasDePedido);
        tvSaldoPedido    = view.findViewById(R.id.tvSaldoPedido);
        btnEditarPedido  = view.findViewById(R.id.btnEditarPedido);
        btnEditarPedido.setOnClickListener(v -> dialogoEditarPedido(pedido));
        btnEliminarPedido = view.findViewById(R.id.btnEliminarPedido);
        btnEliminarPedido.setOnClickListener(v -> confirmarEliminarPedido(pedido));
        btnAddProductoPedido = view.findViewById(R.id.btnAddProductoPedido);
        btnAddProductoPedido.setOnClickListener(v -> {
            if (nombresProductos.isEmpty()) {
                Toast.makeText(getContext(), "Cargando productos...", Toast.LENGTH_SHORT).show();
                return;
            }
            dialogoAgregarProductoPedido();
        });
        btnAgregarPago = view.findViewById(R.id.btnAgregarPago);
        btnAgregarPago.setOnClickListener(v -> mostrarDialogoPago(null));

        tvFechaEntrega.setText(pedido.getFecha());
        tvCliente.setText(pedido.getCliente().getNombre());
        tvTotalPedido.setText(pedido.getTotal() + "");
        tvCuotasDePedido.setText(pedido.getCuotasDe() + "");
        tvPagadoPedido.setText(pedido.getPagado() + "");
        tvSaldoPedido.setText(pedido.getSaldo() + "");

        tableLayout = view.findViewById(R.id.tlProductos);
        for (ProductoPedido pp : pedido.getProductos()) {
            agregarProductoPedido(tableLayout, pp);
        }

        rvPagos = view.findViewById(R.id.rvDetallePagos);
        rvPagos.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        List<Pago> pagos = pedido.getPagos();
        System.out.println(pagos);
        if (pagos == null) pagos = new ArrayList<>();
        pagoAdapter = new PagoAdapter(pagos);
        pagoAdapter.setOnPagoClickListener(pago -> {
            if (!"Admin".equals(rolUsuario)) {
                boolean esPropio = pago.getUsuario().getId() == usuario.getId();
                if (esPropio) mostrarDialogoPago(pago);
                else Toast.makeText(view.getContext(), "¡No registraste este pago!", Toast.LENGTH_SHORT).show();
            } else {
                System.out.println(pago.toString());
                mostrarDialogoPago(pago);
            }
        });
        rvPagos.setAdapter(pagoAdapter);

        btnReporteResumido = view.findViewById(R.id.btnReporteResumido);
        btnReporteDetallado = view.findViewById(R.id.btnReporteDetallado);

        btnReporteResumido.setOnClickListener(v -> enviarReporteResumido());
        btnReporteDetallado.setOnClickListener(v -> enviarReporteDetallado());

        if (!"Admin".equals(rolUsuario)) {
            btnEditarPedido.setVisibility(View.GONE);
            btnEliminarPedido.setVisibility(View.GONE);
            btnAddProductoPedido.setVisibility(View.GONE);
        }

        initNotasUI(view);
        return view;
    }

    private void agregarProductoPedido(TableLayout tableLayout, ProductoPedido pp) {
        TableRow row = new TableRow(getContext());
        row.setId(pp.getId());
        row.setGravity(Gravity.CENTER);
        row.setPadding(dpToPx(0), dpToPx(0), dpToPx(0), dpToPx(0));

        TextView tvProducto = new TextView(getContext());
        tvProducto.setTag("producto");
        tvProducto.setMaxWidth(200);
        tvProducto.setMaxLines(2);
        tvProducto.setText(pp.getProducto().getNombre());
        tvProducto.setPadding(dpToPx(4), dpToPx(4), dpToPx(4), dpToPx(4));
        row.addView(tvProducto);

        TextView tvCantidad = new TextView(getContext());
        tvCantidad.setTag("cantidad");
        tvCantidad.setText(String.valueOf(pp.getCantidad()));
        tvCantidad.setGravity(Gravity.CENTER);
        tvCantidad.setPadding(dpToPx(4), dpToPx(4), dpToPx(4), dpToPx(4));
        row.addView(tvCantidad);

        TextView tvTotal = new TextView(getContext());
        tvTotal.setTag("total");
        tvTotal.setText(String.valueOf(pp.getTotal()));
        tvTotal.setGravity(Gravity.CENTER);
        tvTotal.setPadding(dpToPx(4), dpToPx(4), dpToPx(4), dpToPx(4));
        row.addView(tvTotal);

        LinearLayout actionsLayout = new LinearLayout(getContext());
        actionsLayout.setOrientation(LinearLayout.HORIZONTAL);
        actionsLayout.setGravity(Gravity.CENTER);

        MaterialButton btnEdit = new MaterialButton(getContext());
        btnEdit.setTag("btnEdit");
        LinearLayout.LayoutParams editParams = new LinearLayout.LayoutParams(dpToPx(42), dpToPx(42));
        editParams.setMarginEnd(dpToPx(4));
        btnEdit.setLayoutParams(editParams);
        btnEdit.setCornerRadius(dpToPx(4));
        btnEdit.setPadding(20, 0, 0, 0);
        btnEdit.setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_START);
        btnEdit.setIconResource(R.drawable.edit_24px);
        btnEdit.setIconTint(ColorStateList.valueOf(Color.parseColor("#49A8F6")));
        btnEdit.setIconSize(dpToPx(21));
        btnEdit.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#ECEBEB")));
        btnEdit.setContentDescription("Editar");
        btnEdit.setOnClickListener(v -> dialogoEditarProductoPedido(pp));

        MaterialButton btnDelete = new MaterialButton(getContext());
        LinearLayout.LayoutParams delParams = new LinearLayout.LayoutParams(dpToPx(42), dpToPx(42));
        delParams.setMarginEnd(dpToPx(4));
        btnDelete.setLayoutParams(delParams);
        btnDelete.setCornerRadius(dpToPx(4));
        btnDelete.setPadding(0, 0, 20, 0);
        btnDelete.setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_END);
        btnDelete.setIconResource(com.jimmyworks.easyhttp.R.drawable.easy_http_ic_delete);
        btnDelete.setIconTint(ColorStateList.valueOf(Color.parseColor("#B8625C")));
        btnDelete.setIconSize(dpToPx(21));
        btnDelete.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#ECEBEB")));
        btnDelete.setContentDescription("Eliminar");
        btnDelete.setOnClickListener(v -> {
            new AlertDialog.Builder(requireContext())
                    .setTitle("Eliminar producto")
                    .setMessage("¿Seguro que deseas eliminar este producto del pedido?")
                    .setPositiveButton("Eliminar", (dialog, which) -> {
                        JSONObject obj = new JSONObject();
                        try { obj.put("id", pp.getId()); } catch (JSONException e) { e.printStackTrace(); }

                        // ← interceptor via helper post()
                        post(Constants.API_BASE_URL + "producto/pedido/delete")
                                .stringBody("application/json; charset=utf-8", obj.toString())
                                .build()
                                .getJsonAsObject(ProductoPedidoRespuesta.class, new JsonResponseListener<ProductoPedidoRespuesta>() {
                                    @Override
                                    public void onSuccess(@NonNull Headers headers, @NonNull ProductoPedidoRespuesta resp) {
                                        if (!isAdded() || getContext() == null) return;
                                        if (!resp.isError()) {
                                            ProductoPedido ppResp = resp.getData();
                                            ppResp.setPedido(pedido);
                                            ppResp.setProducto(productoSeleccionado);
                                            pedido.deleteProducto(ppResp);
                                            tableLayout.removeView(row);
                                            actualizarVistaPedido();
                                            Toast.makeText(getContext(), "Producto eliminado", Toast.LENGTH_SHORT).show();
                                        } else {
                                            Toast.makeText(getContext(), resp.getMensaje(), Toast.LENGTH_SHORT).show();
                                        }
                                    }
                                    @Override
                                    public void onError(@NonNull HttpException e) {
                                        if (!isAdded() || getContext() == null) return;
                                        Toast.makeText(getContext(), "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                    }
                                });
                    })
                    .setNegativeButton("Cancelar", (d, w) -> d.dismiss())
                    .show();
        });

        if (!"Admin".equals(rolUsuario)) {
            btnEdit.setVisibility(View.GONE);
            btnDelete.setVisibility(View.GONE);
        }
        actionsLayout.addView(btnEdit);
        actionsLayout.addView(btnDelete);
        row.addView(actionsLayout);
        tableLayout.addView(row);
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  NOTAS DEL PEDIDO
    // ══════════════════════════════════════════════════════════════════════════

    private void initNotasUI(View view) {
        btnVerNotas    = view.findViewById(R.id.btnVerNotas);
        btnAgregarNota = view.findViewById(R.id.btnAgregarNota);
        tvNotasBadge   = view.findViewById(R.id.tvNotasBadge);

        btnVerNotas.setOnClickListener(v -> mostrarModalVerNotas());
        btnAgregarNota.setOnClickListener(v -> mostrarModalAgregarNota());

        cargarNotas(null);
    }

    /** GET /pedido/{id}/notas. Al terminar (con o sin error) ejecuta alTerminar si no es null. */
    private void cargarNotas(@Nullable Runnable alTerminar) {
        get(Constants.API_BASE_URL + "pedido/" + pedido.getId() + "/notas")
                .build()
                .getJsonAsObject(NotasListaRespuesta.class, new JsonResponseListener<NotasListaRespuesta>() {
                    @Override
                    public void onSuccess(@NonNull Headers headers, @NonNull NotasListaRespuesta resp) {
                        if (!isAdded() || getContext() == null) return;
                        if (!resp.isError() && resp.getData() != null) {
                            listaNotas.clear();
                            listaNotas.addAll(resp.getData());
                            notasCargadas = true;
                            actualizarBadgeNotas();
                        } else if (alTerminar != null) {
                            Toast.makeText(getContext(), "No se pudieron cargar las notas", Toast.LENGTH_SHORT).show();
                        }
                        if (alTerminar != null) alTerminar.run();
                    }
                    @Override
                    public void onError(@NonNull HttpException e) {
                        if (!isAdded() || getContext() == null) return;
                        if (alTerminar != null) {
                            Toast.makeText(getContext(), "No se pudieron cargar las notas", Toast.LENGTH_SHORT).show();
                            alTerminar.run();
                        }
                    }
                });
    }

    private void actualizarBadgeNotas() {
        if (tvNotasBadge == null) return;
        int n = listaNotas.size();
        if (n > 0) {
            tvNotasBadge.setText(n > 99 ? "99+" : String.valueOf(n));
            tvNotasBadge.setVisibility(View.VISIBLE);
        } else {
            tvNotasBadge.setVisibility(View.GONE);
        }
    }

    private android.graphics.drawable.GradientDrawable fondoRedondeado(int color, int strokeColor) {
        android.graphics.drawable.GradientDrawable gd = new android.graphics.drawable.GradientDrawable();
        gd.setColor(color);
        gd.setCornerRadius(dpToPx(10));
        if (strokeColor != 0) gd.setStroke(dpToPx(1), strokeColor);
        return gd;
    }

    /** Modal 1: lista de notas (solo lectura, con scroll vertical). */
    private void mostrarModalVerNotas() {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());

        LinearLayout root = new LinearLayout(requireContext());
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dpToPx(20), dpToPx(20), dpToPx(20), dpToPx(24));

        TextView titulo = new TextView(requireContext());
        titulo.setText("Notas del pedido (" + listaNotas.size() + ")");
        titulo.setTextSize(18);
        titulo.setTypeface(null, Typeface.BOLD);
        titulo.setPadding(0, 0, 0, dpToPx(12));
        root.addView(titulo);

        if (listaNotas.isEmpty()) {
            TextView vacio = new TextView(requireContext());
            vacio.setText("Este pedido aún no tiene notas.");
            vacio.setTextColor(0xFF8A8A8A);
            vacio.setGravity(Gravity.CENTER);
            vacio.setPadding(0, dpToPx(28), 0, dpToPx(28));
            root.addView(vacio);
        } else {
            ScrollView scroll = new ScrollView(requireContext());
            int alturaMax = (int) (getResources().getDisplayMetrics().heightPixels * 0.55f);
            scroll.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, alturaMax));

            LinearLayout lista = new LinearLayout(requireContext());
            lista.setOrientation(LinearLayout.VERTICAL);

            for (Nota nota : listaNotas) {
                LinearLayout card = new LinearLayout(requireContext());
                card.setOrientation(LinearLayout.VERTICAL);
                card.setBackground(fondoRedondeado(0xFFF3F0EA, 0));
                card.setPadding(dpToPx(14), dpToPx(10), dpToPx(14), dpToPx(10));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.setMargins(0, 0, 0, dpToPx(10));
                card.setLayoutParams(lp);

                LinearLayout fila = new LinearLayout(requireContext());
                fila.setOrientation(LinearLayout.HORIZONTAL);

                TextView tvFecha = new TextView(requireContext());
                tvFecha.setText(nota.getFecha());
                tvFecha.setTextSize(13);
                tvFecha.setTypeface(null, Typeface.BOLD);
                tvFecha.setTextColor(0xFF1B6B5A);
                tvFecha.setLayoutParams(new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                TextView tvUsuario = new TextView(requireContext());
                tvUsuario.setText(nota.getUsuarioNombre());
                tvUsuario.setTextSize(12);
                tvUsuario.setTextColor(0xFF7A7A7A);

                fila.addView(tvFecha);
                fila.addView(tvUsuario);
                card.addView(fila);

                TextView tvTexto = new TextView(requireContext());
                tvTexto.setText(nota.getTexto());
                tvTexto.setTextSize(15);
                tvTexto.setTextColor(0xFF2B2B2B);
                tvTexto.setPadding(0, dpToPx(6), 0, 0);
                card.addView(tvTexto);

                // Solo el Admin puede eliminar notas
                if ("Admin".equals(rolUsuario)) {
                    TextView btnEliminar = new TextView(requireContext());
                    btnEliminar.setText("Eliminar");
                    btnEliminar.setTextSize(13);
                    btnEliminar.setTextColor(0xFFB8625C);
                    btnEliminar.setTypeface(null, Typeface.BOLD);
                    btnEliminar.setGravity(Gravity.END);
                    btnEliminar.setPadding(0, dpToPx(8), 0, 0);
                    btnEliminar.setOnClickListener(v -> {
                        dialog.dismiss();
                        confirmarEliminarNota(nota);
                    });
                    card.addView(btnEliminar);
                }
                lista.addView(card);
            }
            scroll.addView(lista);
            root.addView(scroll);
        }

        dialog.setContentView(root);
        dialog.setOnShowListener(d -> {
            View sheet = dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (sheet != null) BottomSheetBehavior.from(sheet).setState(BottomSheetBehavior.STATE_EXPANDED);
        });
        dialog.show();
    }

    /** Modal 2: crear una nota nueva. */
    private void mostrarModalAgregarNota() {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());

        LinearLayout root = new LinearLayout(requireContext());
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dpToPx(20), dpToPx(20), dpToPx(20), dpToPx(24));

        TextView titulo = new TextView(requireContext());
        titulo.setText("Nueva nota");
        titulo.setTextSize(18);
        titulo.setTypeface(null, Typeface.BOLD);
        root.addView(titulo);

        TextView ayuda = new TextView(requireContext());
        ayuda.setText("Se guarda con la fecha de hoy y tu nombre. No se puede editar después.");
        ayuda.setTextSize(12);
        ayuda.setTextColor(0xFF7A7A7A);
        ayuda.setPadding(0, dpToPx(2), 0, dpToPx(12));
        root.addView(ayuda);

        EditText etTexto = new EditText(requireContext());
        etTexto.setHint("Ej: se agregó un producto al pedido");
        etTexto.setMinLines(4);
        etTexto.setMaxLines(8);
        etTexto.setGravity(Gravity.TOP | Gravity.START);
        etTexto.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        etTexto.setFilters(new InputFilter[]{ new InputFilter.LengthFilter(500) });
        etTexto.setBackground(fondoRedondeado(0xFFFFFFFF, 0xFFBDBDBD));
        etTexto.setPadding(dpToPx(12), dpToPx(10), dpToPx(12), dpToPx(10));
        root.addView(etTexto, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout botones = new LinearLayout(requireContext());
        botones.setOrientation(LinearLayout.HORIZONTAL);
        botones.setGravity(Gravity.END);
        botones.setPadding(0, dpToPx(16), 0, 0);

        MaterialButton btnCancelar = new MaterialButton(requireContext(), null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle);
        btnCancelar.setText("Cancelar");
        btnCancelar.setOnClickListener(v -> dialog.dismiss());

        MaterialButton btnGuardar = new MaterialButton(requireContext());
        btnGuardar.setText("Guardar nota");
        btnGuardar.setOnClickListener(v -> {
            String texto = etTexto.getText().toString().trim();
            if (TextUtils.isEmpty(texto)) {
                etTexto.setError("Escribe la nota antes de guardar");
                return;
            }
            enviarNota(texto, dialog, btnGuardar);
        });

        botones.addView(btnCancelar);
        botones.addView(btnGuardar);
        root.addView(botones);

        dialog.setContentView(root);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        dialog.setOnShowListener(d -> {
            View sheet = dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (sheet != null) BottomSheetBehavior.from(sheet).setState(BottomSheetBehavior.STATE_EXPANDED);
            etTexto.requestFocus();
            InputMethodManager imm = (InputMethodManager)
                    requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.showSoftInput(etTexto, InputMethodManager.SHOW_IMPLICIT);
        });
        dialog.show();
    }

    /** POST /nota/add. El modal se cierra solo si se guardó bien. */
    private void enviarNota(String texto, BottomSheetDialog dialog, MaterialButton btnGuardar) {
        btnGuardar.setEnabled(false);   // evita doble toque

        JSONObject obj = new JSONObject();
        try {
            obj.put("pedido_id",  pedido.getId());
            obj.put("usuario_id", usuario.getId());
            obj.put("texto",      texto);
        } catch (JSONException e) { e.printStackTrace(); }

        post(Constants.API_BASE_URL + "nota/add")
                .stringBody("application/json; charset=utf-8", obj.toString())
                .build()
                .getJsonAsObject(NotaRespuesta.class, new JsonResponseListener<NotaRespuesta>() {
                    @Override
                    public void onSuccess(@NonNull Headers headers, @NonNull NotaRespuesta resp) {
                        if (!isAdded() || getContext() == null) return;
                        if (!resp.isError() && resp.getData() != null) {
                            listaNotas.add(resp.getData());
                            notasCargadas = true;
                            actualizarBadgeNotas();
                            dialog.dismiss();
                            Toast.makeText(getContext(), "Nota guardada", Toast.LENGTH_SHORT).show();
                        } else {
                            btnGuardar.setEnabled(true);
                            Toast.makeText(getContext(), resp.getMensaje(), Toast.LENGTH_SHORT).show();
                        }
                    }
                    @Override
                    public void onError(@NonNull HttpException e) {
                        btnGuardar.setEnabled(true);
                        if (!isAdded() || getContext() == null) return;
                        Toast.makeText(getContext(), "Error guardando nota", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    /** POST /nota/delete (solo Admin; el servidor también lo verifica). */
    private void confirmarEliminarNota(Nota nota) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Eliminar nota")
                .setMessage("¿Eliminar esta nota?\n\n" + nota.getTexto())
                .setPositiveButton("Eliminar", (d, w) -> {
                    JSONObject obj = new JSONObject();
                    try {
                        obj.put("id", nota.getId());
                        obj.put("usuario_id", usuario.getId());
                    } catch (JSONException e) { e.printStackTrace(); }

                    post(Constants.API_BASE_URL + "nota/delete")
                            .stringBody("application/json; charset=utf-8", obj.toString())
                            .build()
                            .getJsonAsObject(NotaRespuesta.class, new JsonResponseListener<NotaRespuesta>() {
                                @Override
                                public void onSuccess(@NonNull Headers headers, @NonNull NotaRespuesta resp) {
                                    if (!isAdded() || getContext() == null) return;
                                    if (!resp.isError()) {
                                        for (int i = 0; i < listaNotas.size(); i++) {
                                            if (listaNotas.get(i).getId() == nota.getId()) {
                                                listaNotas.remove(i);
                                                break;
                                            }
                                        }
                                        actualizarBadgeNotas();
                                        Toast.makeText(getContext(), "Nota eliminada", Toast.LENGTH_SHORT).show();
                                        if (!listaNotas.isEmpty()) mostrarModalVerNotas();
                                    } else {
                                        Toast.makeText(getContext(), resp.getMensaje(), Toast.LENGTH_SHORT).show();
                                    }
                                }
                                @Override
                                public void onError(@NonNull HttpException e) {
                                    if (!isAdded() || getContext() == null) return;
                                    Toast.makeText(getContext(), "Error eliminando nota", Toast.LENGTH_SHORT).show();
                                }
                            });
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    private void dialogoEditarPedido(Pedido pedido) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_nuevo_pedido, null);

        DatePicker datePicker = view.findViewById(R.id.datePicker);
        EditText etCuotasDe = view.findViewById(R.id.etCuotasDe);
        etCuotasDe.setFilters(filtro);
        etCuotasDe.setText(pedido.getCuotasDe() + "");

        String fechaPedido = pedido.getFecha();
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        try {
            Date date = sdf.parse(fechaPedido);
            Calendar cal = Calendar.getInstance();
            cal.setTime(date);
            datePicker.updateDate(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
        } catch (ParseException e) {
            e.printStackTrace();
        }

        builder.setView(view)
                .setTitle("Editar Pedido")
                .setPositiveButton("Aceptar", (dialog, id) -> {
                    int day = datePicker.getDayOfMonth();
                    int month = datePicker.getMonth() + 1;
                    int year = datePicker.getYear();
                    String fechaStr = String.format(Locale.getDefault(), "%02d/%02d/%04d", day, month, year);
                    String cuotasDeStr = etCuotasDe.getText().toString().trim();
                    if (cuotasDeStr.isEmpty()) cuotasDeStr = "0";
                    double cuotasDe = Double.parseDouble(cuotasDeStr);

                    JSONObject obj = new JSONObject();
                    try {
                        obj.put("id", pedido.getId());
                        obj.put("fecha", fechaStr);
                        obj.put("cuotas_de", cuotasDe);
                    } catch (JSONException e) { e.printStackTrace(); }

                    // ← interceptor via helper post()
                    post(Constants.API_BASE_URL + "pedido/edit")
                            .stringBody("application/json; charset=utf-8", obj.toString())
                            .build()
                            .getJsonAsObject(PedidoRespuesta.class, new JsonResponseListener<PedidoRespuesta>() {
                                @Override
                                public void onSuccess(@NonNull Headers headers, @NonNull PedidoRespuesta respuesta) {
                                    if (!isAdded() || getContext() == null) return;
                                    if (!respuesta.isError()) {
                                        Pedido res = respuesta.getData();
                                        pedido.setFecha(res.getFecha());
                                        tvFechaEntrega.setText(pedido.getFecha());
                                        pedido.setCuotasDe(res.getCuotasDe());
                                        tvCuotasDePedido.setText(pedido.getCuotasDe() + "");
                                        Toast.makeText(getContext(), respuesta.getMensaje(), Toast.LENGTH_SHORT).show();
                                    } else {
                                        Toast.makeText(getContext(), respuesta.getMensaje(), Toast.LENGTH_SHORT).show();
                                    }
                                }
                                @Override
                                public void onError(@NonNull HttpException e) {
                                    if (!isAdded() || getContext() == null) return;
                                    Toast.makeText(getContext(), e.getMessage(), Toast.LENGTH_SHORT).show();
                                }
                            });
                })
                .setNegativeButton("Cancelar", (dialog, id) -> dialog.dismiss());
        builder.create().show();
    }

    private void confirmarEliminarPedido(Pedido pedido) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Eliminar Pedido")
                .setMessage("¿Seguro que deseas eliminar el pedido?. Se borrarán también todos sus productos y pagos realizados")
                .setPositiveButton("Eliminar", (dialog, which) -> {
                    JSONObject obj = new JSONObject();
                    try { obj.put("id", pedido.getId()); } catch (JSONException e) { e.printStackTrace(); }

                    // ← interceptor via helper post()
                    post(Constants.API_BASE_URL + "pedido/delete")
                            .stringBody("application/json; charset=utf-8", obj.toString())
                            .build()
                            .getJsonAsObject(PedidoRespuesta.class, new JsonResponseListener<PedidoRespuesta>() {
                                @Override
                                public void onSuccess(@NonNull Headers headers, @NonNull PedidoRespuesta respuesta) {
                                    if (!isAdded() || getContext() == null) return;
                                    if (!respuesta.isError()) {
                                        Toast.makeText(getContext(), respuesta.getMensaje(), Toast.LENGTH_SHORT).show();
                                        Navigation.findNavController(requireView()).popBackStack();
                                    } else {
                                        Toast.makeText(getContext(), respuesta.getMensaje(), Toast.LENGTH_SHORT).show();
                                    }
                                }
                                @Override
                                public void onError(@NonNull HttpException e) {
                                    if (!isAdded() || getContext() == null) return;
                                    Toast.makeText(getContext(), "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                }
                            });
                })
                .setNegativeButton("Cancelar", (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void dialogoAgregarProductoPedido() {
        productoSeleccionado = null;
        cantidad = 1;
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_producto_pedido, null);
        builder.setView(view);

        AutoCompleteTextView tvProducto = view.findViewById(R.id.tvAutocompleteProducto);
        productoAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_dropdown_item_1line, nombresProductos);
        tvProducto.setAdapter(productoAdapter);
        tvProducto.setThreshold(1);
        tvProducto.requestFocus();

        EditText etPrecio = view.findViewById(R.id.etPrecio);
        etPrecio.setFilters(filtro);
        TextView tvCantidad = view.findViewById(R.id.tvCantidad);
        TextView tvTotal = view.findViewById(R.id.tvTotal);
        MaterialButton btnAumentar = view.findViewById(R.id.btnAumentar);
        MaterialButton btnDisminuir = view.findViewById(R.id.btnDisminuir);

        btnAumentar.setOnClickListener(v -> {
            cantidad++;
            tvCantidad.setText(cantidad + "");
            actualizarTotal(etPrecio, tvCantidad, tvTotal);
        });
        btnDisminuir.setOnClickListener(v -> {
            if (cantidad > 1) cantidad--;
            tvCantidad.setText(cantidad + "");
            actualizarTotal(etPrecio, tvCantidad, tvTotal);
        });
        tvProducto.setOnItemClickListener((parent, v, position, id) -> {
            String nombre = (String) parent.getItemAtPosition(position);
            for (Producto p : listaProductos) {
                if (p.getNombre().equals(nombre)) {
                    productoSeleccionado = p;
                    break;
                }
            }
        });
        etPrecio.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { actualizarTotal(etPrecio, tvCantidad, tvTotal); }
        });

        builder.setTitle("Agregar Producto al Pedido");
        builder.setPositiveButton("Guardar", (dialog, which) -> {
            if (productoSeleccionado == null) {
                Toast.makeText(getContext(), "Seleccione un producto", Toast.LENGTH_SHORT).show();
                return;
            }
            double precio = Double.parseDouble(etPrecio.getText().toString());
            JSONObject obj = new JSONObject();
            try {
                obj.put("pedido_id", pedido.getId());
                obj.put("producto_id", productoSeleccionado.getId());
                obj.put("cantidad", cantidad);
                obj.put("precio", precio);
            } catch (JSONException e) { e.printStackTrace(); }

            // ← interceptor via helper post()
            post(Constants.API_BASE_URL + "producto/pedido/add")
                    .stringBody("application/json; charset=utf-8", obj.toString())
                    .build()
                    .getJsonAsObject(ProductoPedidoRespuesta.class, new JsonResponseListener<ProductoPedidoRespuesta>() {
                        @Override
                        public void onSuccess(@NonNull Headers headers, @NonNull ProductoPedidoRespuesta resp) {
                            if (!isAdded() || getContext() == null) return;
                            if (!resp.isError()) {
                                Toast.makeText(getContext(), "Producto agregado", Toast.LENGTH_SHORT).show();
                                ProductoPedido pp = resp.getData();
                                pp.setPedido(pedido);
                                pp.setProducto(productoSeleccionado);
                                pedido.addProducto(pp);
                                agregarProductoPedido(tableLayout, pp);
                                actualizarVistaPedido();
                            } else {
                                Toast.makeText(getContext(), resp.getMensaje(), Toast.LENGTH_SHORT).show();
                            }
                        }
                        @Override
                        public void onError(@NonNull HttpException e) {
                            if (!isAdded() || getContext() == null) return;
                            Toast.makeText(getContext(), "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
        });
        builder.setNegativeButton("Cancelar", (d, w) -> d.dismiss());
        builder.create().show();
    }

    private void dialogoEditarProductoPedido(ProductoPedido pp) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_producto_pedido, null);
        builder.setView(view);

        AutoCompleteTextView tvProducto = view.findViewById(R.id.tvAutocompleteProducto);
        EditText etPrecio = view.findViewById(R.id.etPrecio);
        etPrecio.setFilters(filtro);
        TextView tvCantidad = view.findViewById(R.id.tvCantidad);
        TextView tvTotal = view.findViewById(R.id.tvTotal);
        MaterialButton btnAumentar = view.findViewById(R.id.btnAumentar);
        MaterialButton btnDisminuir = view.findViewById(R.id.btnDisminuir);

        productoSeleccionado = pp.getProducto();
        tvProducto.setText(productoSeleccionado.getNombre());
        etPrecio.setText(String.valueOf(pp.getPrecio()));
        cantidad = pp.getCantidad();
        tvCantidad.setText(String.valueOf(cantidad));
        tvTotal.setText("Total: " + (pp.getPrecio() * pp.getCantidad()));
        actualizarTotal(etPrecio, tvCantidad, tvTotal);

        btnAumentar.setOnClickListener(v -> {
            cantidad++;
            tvCantidad.setText(String.valueOf(cantidad));
            actualizarTotal(etPrecio, tvCantidad, tvTotal);
        });
        btnDisminuir.setOnClickListener(v -> {
            if (cantidad > 1) cantidad--;
            tvCantidad.setText(String.valueOf(cantidad));
            actualizarTotal(etPrecio, tvCantidad, tvTotal);
        });
        tvProducto.setEnabled(false);
        tvProducto.setFocusable(false);
        tvProducto.setClickable(false);
        etPrecio.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { actualizarTotal(etPrecio, tvCantidad, tvTotal); }
        });

        builder.setTitle("Editar Producto del Pedido");
        builder.setPositiveButton("Guardar", (dialog, which) -> {
            if (productoSeleccionado == null) {
                Toast.makeText(getContext(), "Seleccione un producto", Toast.LENGTH_SHORT).show();
                return;
            }
            double precio = Double.parseDouble(etPrecio.getText().toString());
            JSONObject obj = new JSONObject();
            try {
                obj.put("id", pp.getId());
                obj.put("pedido_id", pedido.getId());
                obj.put("producto_id", productoSeleccionado.getId());
                obj.put("cantidad", cantidad);
                obj.put("precio", precio);
            } catch (JSONException e) { e.printStackTrace(); }

            // ← interceptor via helper post()
            post(Constants.API_BASE_URL + "producto/pedido/edit")
                    .stringBody("application/json; charset=utf-8", obj.toString())
                    .build()
                    .getJsonAsObject(ProductoPedidoRespuesta.class, new JsonResponseListener<ProductoPedidoRespuesta>() {
                        @Override
                        public void onSuccess(@NonNull Headers headers, @NonNull ProductoPedidoRespuesta resp) {
                            if (!isAdded() || getContext() == null) return;
                            if (!resp.isError()) {
                                Toast.makeText(getContext(), "Producto actualizado", Toast.LENGTH_SHORT).show();
                                ProductoPedido ppResp = resp.getData();
                                ppResp.setPedido(pedido);
                                ppResp.setProducto(productoSeleccionado);
                                TableRow fila = tableLayout.findViewById(ppResp.getId());
                                pedido.editProducto(ppResp);
                                actualizarFila(fila, ppResp);
                                actualizarVistaPedido();
                            } else {
                                Toast.makeText(getContext(), resp.getMensaje(), Toast.LENGTH_SHORT).show();
                            }
                        }
                        @Override
                        public void onError(@NonNull HttpException e) {
                            if (!isAdded() || getContext() == null) return;
                            Toast.makeText(getContext(), "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
        });
        builder.setNegativeButton("Cancelar", (d, w) -> d.dismiss());
        builder.create().show();
    }

    private void mostrarDialogoPago(@Nullable Pago pagoExistente) {
        LayoutInflater inflater = LayoutInflater.from(getContext());
        View view = inflater.inflate(R.layout.dialog_pago, null);

        TextView tvFechaPago  = view.findViewById(R.id.tvFechaPago);
        EditText etMontoPago  = view.findViewById(R.id.etMontoPago);
        TextView tvCobradorPago = view.findViewById(R.id.tvCobradorPago);
        etMontoPago.setFilters(filtro);

        if (pagoExistente != null) {
            tvFechaPago.setText(pagoExistente.getFecha());
            etMontoPago.setText(String.valueOf(pagoExistente.getMonto()));
            tvCobradorPago.setText(pagoExistente.getUsuario().getNombre());
        } else {
            String hoy = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date());
            tvFechaPago.setText(hoy);
            etMontoPago.setText(pedido.getCuotasDe() + "");
            tvCobradorPago.setText(usuario.getNombre());
        }

        tvFechaPago.setOnClickListener(v -> {
            final Calendar cal = Calendar.getInstance();
            if (pagoExistente != null) {
                try {
                    Date fechaExistente = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                            .parse(pagoExistente.getFecha());
                    if (fechaExistente != null) cal.setTime(fechaExistente);
                } catch (Exception e) { e.printStackTrace(); }
            }
            new DatePickerDialog(getContext(),
                    (view1, year1, month1, dayOfMonth) -> {
                        String fechaSeleccionada = String.format(Locale.getDefault(),
                                "%02d/%02d/%04d", dayOfMonth, month1 + 1, year1);
                        tvFechaPago.setText(fechaSeleccionada);
                    },
                    cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)
            ).show();
        });
        final boolean[] guardando = {false};
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setView(view)
                .setTitle(pagoExistente == null ? "Agregar pago" : "Editar pago")
                .setPositiveButton("Guardar", (dialog, which) -> {
                    if (guardando[0]) return;  // ← segundo tap ignorado
                    guardando[0] = true;
                    String fecha    = tvFechaPago.getText().toString().trim();
                    String montoStr = etMontoPago.getText().toString().trim();
                    if (fecha.isEmpty() || montoStr.isEmpty() || montoStr.equals(".")) {
                        Toast.makeText(getContext(), "Debe completar los campos", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    double monto = Double.parseDouble(montoStr);
                    JSONObject obj = new JSONObject();
                    try {
                        obj.put("pedido_id",  pedido.getId());
                        obj.put("usuario_id", usuario.getId());
                        obj.put("fecha",      fecha);
                        obj.put("monto",      monto);
                        if (pagoExistente != null) obj.put("id", pagoExistente.getId());
                    } catch (JSONException e) { e.printStackTrace(); }

                    String url = pagoExistente == null
                            ? Constants.API_BASE_URL + "pago/add"
                            : Constants.API_BASE_URL + "pago/edit";

                    // ← interceptor via helper post()
                    post(url)
                            .stringBody("application/json; charset=utf-8", obj.toString())
                            .build()
                            .getJsonAsObject(PagoRespuesta.class, new JsonResponseListener<PagoRespuesta>() {
                                @Override
                                public void onSuccess(@NonNull Headers headers, @NonNull PagoRespuesta resp) {
                                    if (!isAdded() || getContext() == null) return;
                                    if (!resp.isError()) {
                                        Pago res = resp.getData();
                                        res.setUsuario(usuario);
                                        res.setPedido(pedido);
                                        if (pagoExistente != null) {
                                            pedido.editPago(res);
                                            notificarPagoModificado();
                                            Toast.makeText(getContext(), "Pago editado", Toast.LENGTH_SHORT).show();
                                        } else {
                                            pedido.addPago(res);
                                            notificarPagoModificado();
                                            Toast.makeText(getContext(), "Pago agregado", Toast.LENGTH_SHORT).show();
                                        }
                                        pagoAdapter.notifyDataSetChanged();
                                        actualizarVistaPedido();
                                    } else {
                                        Toast.makeText(getContext(), resp.getMensaje(), Toast.LENGTH_SHORT).show();
                                    }
                                }
                                @Override
                                public void onError(@NonNull HttpException e) {
                                    if (!isAdded() || getContext() == null) return;
                                    Toast.makeText(getContext(), "Error guardando pago", Toast.LENGTH_SHORT).show();
                                }
                            });
                });

        if (pagoExistente != null) {
            builder.setNeutralButton("Eliminar", (dialog, which) -> confirmarEliminarPago(pagoExistente));
        }
        builder.setNegativeButton("Cancelar", null);
        builder.create().show();
    }

    private void confirmarEliminarPago(Pago pago) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Eliminar pago")
                .setMessage("¿Deseas eliminar este pago?")
                .setPositiveButton("Eliminar", (d, w) -> {
                    JSONObject obj = new JSONObject();
                    try { obj.put("id", pago.getId()); } catch (JSONException e) { e.printStackTrace(); }

                    // ← interceptor via helper post()
                    post(Constants.API_BASE_URL + "pago/delete")
                            .stringBody("application/json; charset=utf-8", obj.toString())
                            .build()
                            .getJsonAsObject(PagoRespuesta.class, new JsonResponseListener<PagoRespuesta>() {
                                @Override
                                public void onSuccess(@NonNull Headers headers, @NonNull PagoRespuesta resp) {
                                    if (!isAdded() || getContext() == null) return;
                                    if (!resp.isError()) {
                                        Pago res = resp.getData();
                                        res.setUsuario(usuario);
                                        res.setPedido(pedido);
                                        pedido.deletePago(res);
                                        pagoAdapter.notifyDataSetChanged();
                                        actualizarVistaPedido();
                                        notificarPagoModificado();
                                        Toast.makeText(getContext(), "Pago eliminado", Toast.LENGTH_SHORT).show();
                                    } else {
                                        Toast.makeText(getContext(), resp.getMensaje(), Toast.LENGTH_SHORT).show();
                                    }
                                }
                                @Override
                                public void onError(@NonNull HttpException e) {
                                    if (!isAdded() || getContext() == null) return;
                                    Toast.makeText(getContext(), "Error eliminando pago", Toast.LENGTH_SHORT).show();
                                }
                            });
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void actualizarFila(TableRow row, ProductoPedido pp) {
        TextView tvCant  = row.findViewWithTag("cantidad");
        tvCant.setText(String.valueOf(pp.getCantidad()));
        TextView tvTotal = row.findViewWithTag("total");
        tvTotal.setText(String.valueOf(pp.getTotal()));
        MaterialButton btnEdit = row.findViewWithTag("btnEdit");
        if (btnEdit != null) {
            btnEdit.setOnClickListener(v -> dialogoEditarProductoPedido(pp));
        }
    }

    private void cargarProductos() {
        // ← interceptor via helper get()
        get(Constants.API_BASE_URL + "productos/activos")
                .build()
                .getAsString(new StringResponseListener() {
                    @Override
                    public void onSuccess(@NonNull Headers headers, @NonNull String body) {
                        try {
                            Type tipoLista = new TypeToken<RespuestaLista<Producto>>() {}.getType();
                            RespuestaLista<Producto> respuesta = new Gson().fromJson(body, tipoLista);
                            if (!respuesta.isError()) {
                                listaProductos.clear();
                                listaProductos.addAll(respuesta.getData());
                                System.out.println(listaProductos);
                                nombresProductos.clear();
                                for (Producto p : listaProductos) {
                                    nombresProductos.add(p.getNombre());
                                }
                                if (productoAdapter != null) productoAdapter.notifyDataSetChanged();
                            } else {
                                Toast.makeText(getContext(), "Error: " + respuesta.getMensaje(), Toast.LENGTH_SHORT).show();
                            }
                        } catch (Exception e) {
                            Log.e("Error", "Error parseando JSON", e);
                        }
                    }
                    @Override
                    public void onError(@NonNull HttpException e) {
                        Toast.makeText(getContext(), "Error cargando productos", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void actualizarTotal(EditText etPrecio, TextView tvCantidad, TextView tvTotal) {
        String precioStr = etPrecio.getText().toString().trim();
        if (!precioStr.isEmpty()) {
            double precio   = Double.parseDouble(precioStr);
            int    cantidad = Integer.parseInt((String) tvCantidad.getText());
            double total    = precio * cantidad;
            tvTotal.setText("Total: " + total);
        }
    }

    private void actualizarVistaPedido() {
        tvTotalPedido.setText(pedido.getTotal() + "");
        tvPagadoPedido.setText(pedido.getPagado() + "");
        tvSaldoPedido.setText(pedido.getSaldo() + "");
    }

    private void notificarPagoModificado() {
        Bundle result = new Bundle();
        result.putInt("clienteId", pedido.getCliente().getId());
        result.putBoolean("pagoModificado", true);
        getParentFragmentManager().setFragmentResult("pagoResult", result);
    }

    private void enviarReporteResumido() {
        String telefono = pedido.getCliente().getTelefono();
        if (telefono == null || telefono.trim().isEmpty() || telefono.equals("0")) {
            Toast.makeText(getContext(), "Teléfono no válido", Toast.LENGTH_SHORT).show();
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("📋 *Resumen del Pedido*\n\n");
        sb.append("*Cliente:       ").append(pedido.getCliente().getNombre()).append("*\n");
        sb.append("Fecha pedido:  ").append(pedido.getFecha()).append("\n");
        sb.append("Total:         Bs ").append(pedido.getTotal()).append("\n");
        sb.append("Pagado:        Bs ").append(pedido.getPagado()).append("\n");
        sb.append("*Saldo:         Bs ").append(pedido.getSaldo()).append("*\n");
        List<Pago> pagos = pedido.getPagos();
        if (pagos != null && !pagos.isEmpty()) {
            Pago ultimo = pagos.get(pagos.size() - 1);
            sb.append("Último pago:   Bs ").append(ultimo.getMonto())
                    .append(" el ").append(ultimo.getFecha()).append("\n");
            sb.append("¡Gracias!");
        }
        abrirWhatsApp(telefono, sb.toString());
    }

    /** Si las notas aún no se cargaron, las pide primero para que el reporte siempre las incluya. */
    private void enviarReporteDetallado() {
        if (notasCargadas) armarReporteDetallado();
        else cargarNotas(this::armarReporteDetallado);
    }

    private void armarReporteDetallado() {
        String telefono = pedido.getCliente().getTelefono();
        if (telefono == null || telefono.trim().isEmpty() || telefono.equals("0")) {
            Toast.makeText(getContext(), "Teléfono no válido", Toast.LENGTH_SHORT).show();
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("📋 *Reporte Detallado*\n\n");
        sb.append("Cliente: ").append(pedido.getCliente().getNombre()).append("\n");
        sb.append("Fecha del pedido: ").append(pedido.getFecha()).append("\n");
        sb.append("Total del pedido: ").append(pedido.getTotal()).append(" Bs\n");
        sb.append("Pagado: ").append(pedido.getPagado()).append(" Bs\n");
        sb.append("Saldo pendiente: ").append(pedido.getSaldo()).append(" Bs\n\n");
        sb.append("*Productos del pedido:*\n");
        for (ProductoPedido pp : pedido.getProductos()) {
            sb.append(pp.getCantidad()).append("x")
                    .append(pp.getProducto().getNombre())
                    .append(" — ").append(pp.getTotal()).append(" Bs\n");
        }
        sb.append("\n*Pagos realizados:*\n");
        int i = 1;
        for (Pago pago : pedido.getPagos()) {
            sb.append("#").append(i++).append(" — ")
                    .append(pago.getMonto()).append(" Bs — ")
                    .append(pago.getFecha()).append("\n");
        }
        if (!listaNotas.isEmpty()) {
            sb.append("\n*Notas del pedido:*\n");
            for (Nota n : listaNotas) {
                sb.append("• ").append(n.getFecha()).append(" — ").append(n.getTexto()).append("\n");
            }
        }
        abrirWhatsApp(telefono, sb.toString());
    }

    private void abrirWhatsApp(String telefono, String mensaje) {
        try {
            String url = "https://wa.me/591" + telefono + "?text=" + Uri.encode(mensaje);
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            getContext().startActivity(intent);
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(getContext(), "Error al enviar mensaje", Toast.LENGTH_SHORT).show();
        }
    }
}