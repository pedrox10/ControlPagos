package com.pedrox.controlpagos.models;

import java.io.Serializable;

public class Producto implements Serializable {

    private int       id;
    private String    nombre;
    private double    precio;
    private String    fotoUrl;
    private int       habilitado;
    private int       enCatalogo;
    private Categoria categoria;   // objeto anidado — puede ser null si el producto no tiene categoría

    public Producto() {}

    public Producto(int id, String nombre, int cantidad, double precioUnitario) {
        this.id     = id;
        this.nombre = nombre;
    }

    // ── Getters / Setters ──────────────────────────────────────────

    public int getId()                   { return id; }
    public void setId(int id)            { this.id = id; }

    public String getNombre()            { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public double getPrecio()            { return precio; }
    public void setPrecio(double precio) { this.precio = precio; }

    public String getFotoUrl()                   { return fotoUrl; }
    public void setFotoUrl(String fotoUrl)       { this.fotoUrl = fotoUrl; }

    public int getHabilitado()                   { return habilitado; }
    public void setHabilitado(int habilitado)    { this.habilitado = habilitado; }

    public int getEnCatalogo()                   { return enCatalogo; }
    public void setEnCatalogo(int enCatalogo)    { this.enCatalogo = enCatalogo; }

    public Categoria getCategoria()              { return categoria; }
    public void setCategoria(Categoria cat)      { this.categoria = cat; }

    /**
     * Devuelve el id de la categoría de forma segura.
     * Si el objeto categoria es null (producto sin categoría asignada), retorna 0.
     */
    public int getCategoriaIdSafe() {
        return categoria != null ? categoria.getId() : 0;
    }

    @Override
    public String toString() {
        return "Producto{id=" + id + ", nombre='" + nombre + "', precio=" + precio
                + ", habilitado=" + habilitado + ", enCatalogo=" + enCatalogo
                + ", categoria=" + categoria + '}';
    }
}