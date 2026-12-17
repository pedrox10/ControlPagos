package com.pedrox.controlpagos.responses;

import com.pedrox.controlpagos.models.Nota;

import java.util.List;

/** GET /pedido/{id}/notas → {"error":false,"mensaje":"...","data":[...]} */
public class NotasListaRespuesta {

    private boolean    error;
    private String     mensaje;
    private List<Nota> data;

    public boolean    isError()    { return error; }
    public String     getMensaje() { return mensaje; }
    public List<Nota> getData()    { return data; }
}
