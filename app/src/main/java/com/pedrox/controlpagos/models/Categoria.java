package com.pedrox.controlpagos.models;

import java.io.Serializable;

public class Categoria implements Serializable {

    private int id;
    private String nombre;
    private int cantidadProductos; // campo auxiliar, puede venir del API o calcularse localmente

    public Categoria() {}

    public Categoria(int id, String nombre) {
        this.id = id;
        this.nombre = nombre;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public int getCantidadProductos() { return cantidadProductos; }
    public void setCantidadProductos(int cantidadProductos) { this.cantidadProductos = cantidadProductos; }

    @Override
    public String toString() { return nombre != null ? nombre : ""; }
}
