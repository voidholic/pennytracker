package com.pennytracker.models;

// Objetivo financiero del usuario con fondo propio.
public class Objetivo {
    private int    id;
    private int    userId;
    private String descripcion;
    private double montoMeta;
    private double montoActual;

    public Objetivo() {}

    public Objetivo(int userId, String descripcion, double montoMeta) {
        this.userId      = userId;
        this.descripcion = descripcion;
        this.montoMeta   = montoMeta;
        this.montoActual = 0;
    }

    public int    getId()                  { return id; }
    public void   setId(int id)            { this.id = id; }
    public int    getUserId()              { return userId; }
    public void   setUserId(int u)         { this.userId = u; }
    public String getDescripcion()         { return descripcion; }
    public void   setDescripcion(String d) { this.descripcion = d; }
    public double getMontoMeta()           { return montoMeta; }
    public void   setMontoMeta(double m)   { this.montoMeta = m; }
    public double getMontoActual()         { return montoActual; }
    public void   setMontoActual(double m) { this.montoActual = m; }
}
