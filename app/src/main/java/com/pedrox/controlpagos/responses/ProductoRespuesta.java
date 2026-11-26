package com.pedrox.controlpagos.responses;

import com.pedrox.controlpagos.models.Producto;

public class ProductoRespuesta {
    private boolean     error;
    private String mensaje;
    private Producto data; // o null si hay error

    public boolean isError() {
        return error;
    }

    public String getMensaje() {
        return mensaje;
    }

    public Producto getData() {
        return data;
    }
}