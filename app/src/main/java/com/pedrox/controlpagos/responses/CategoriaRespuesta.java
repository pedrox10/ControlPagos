package com.pedrox.controlpagos.responses;

import com.pedrox.controlpagos.models.Categoria;

public class CategoriaRespuesta {
    private boolean error;
    private String mensaje;
    private Categoria data;

    public boolean isError() { return error; }
    public String getMensaje() { return mensaje; }
    public Categoria getData() { return data; }
}
