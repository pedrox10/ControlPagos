package com.pedrox.controlpagos.responses;

import com.pedrox.controlpagos.models.TiendaConfig;

public class TiendaConfigRespuesta {
    private boolean     error;
    private String      mensaje;
    private TiendaConfig data;

    public boolean     isError()   { return error; }
    public String      getMensaje(){ return mensaje; }
    public TiendaConfig getData()  { return data; }
}
