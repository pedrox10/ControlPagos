package com.pedrox.controlpagos.models;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;

public class Nota implements Serializable {

    private int id;

    @SerializedName("pedido_id")
    private int pedidoId;

    @SerializedName("usuario_id")
    private int usuarioId;

    @SerializedName("usuario_nombre")
    private String usuarioNombre;

    private String fecha;   // dd/MM/yyyy, la define el servidor
    private String texto;

    public int    getId()            { return id; }
    public int    getPedidoId()      { return pedidoId; }
    public int    getUsuarioId()     { return usuarioId; }
    public String getUsuarioNombre() { return usuarioNombre != null ? usuarioNombre : ""; }
    public String getFecha()         { return fecha != null ? fecha : ""; }
    public String getTexto()         { return texto != null ? texto : ""; }
}
