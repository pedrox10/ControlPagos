package com.pedrox.controlpagos.models;

public class TiendaConfig {
    private int    id;
    private String nombre;
    private String descripcion;
    private String ciudad;
    private String telefono;
    private String whatsapp;

    public int    getId()          { return id; }
    public String getNombre()      { return nombre != null ? nombre : ""; }
    public String getDescripcion() { return descripcion != null ? descripcion : ""; }
    public String getCiudad()      { return ciudad != null ? ciudad : ""; }
    public String getTelefono()    { return telefono != null ? telefono : ""; }
    public String getWhatsapp()    { return whatsapp != null ? whatsapp : ""; }

    public void setNombre(String v)      { this.nombre = v; }
    public void setDescripcion(String v) { this.descripcion = v; }
    public void setCiudad(String v)      { this.ciudad = v; }
    public void setTelefono(String v)    { this.telefono = v; }
    public void setWhatsapp(String v)    { this.whatsapp = v; }
}
