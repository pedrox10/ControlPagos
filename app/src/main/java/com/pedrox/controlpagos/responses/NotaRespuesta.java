package com.pedrox.controlpagos.responses;

import com.pedrox.controlpagos.models.Nota;

/** POST /nota/add → {"error":false,"mensaje":"...","data":{...}} */
public class NotaRespuesta {

    private boolean error;
    private String  mensaje;
    private Nota    data;

    public boolean isError()    { return error; }
    public String  getMensaje() { return mensaje; }
    public Nota    getData()    { return data; }
}
