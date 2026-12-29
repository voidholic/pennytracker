package com.pennytracker.models;

// Representa un gasto o ingreso
public class Transaccion {
    private int    id;
    private int    userId;
    private int    categoryId;
    private int    goalId;
    private String tipo;          // 'gasto' o 'ingreso'
    private double monto;
    private String descripcion;
    private String fecha;         // formato: yyyy-MM-dd

    // Campos extra para mostrar en la UI (no se guardan en DB)
    private String categoryName;
    private String categoryEmoji;

    public Transaccion() {}

    public Transaccion(int userId, int categoryId, String tipo,
                       double monto, String descripcion, String fecha) {
        this.userId      = userId;
        this.categoryId  = categoryId;
        this.goalId      = 0;
        this.tipo        = tipo;
        this.monto       = monto;
        this.descripcion = descripcion;
        this.fecha       = fecha;
    }

    public int    getId()                  { return id; }
    public void   setId(int id)            { this.id = id; }
    public int    getUserId()              { return userId; }
    public void   setUserId(int uid)       { this.userId = uid; }
    public int    getCategoryId()          { return categoryId; }
    public void   setCategoryId(int c)     { this.categoryId = c; }
    public int    getGoalId()              { return goalId; }
    public void   setGoalId(int g)         { this.goalId = g; }
    public String getTipo()                { return tipo; }
    public void   setTipo(String t)        { this.tipo = t; }
    public double getMonto()               { return monto; }
    public void   setMonto(double m)       { this.monto = m; }
    public String getDescripcion()         { return descripcion; }
    public void   setDescripcion(String d) { this.descripcion = d; }
    public String getFecha()               { return fecha; }
    public void   setFecha(String f)       { this.fecha = f; }
    public String getCategoryName()        { return categoryName; }
    public void   setCategoryName(String n){ this.categoryName = n; }
    public String getCategoryEmoji()       { return categoryEmoji; }
    public void   setCategoryEmoji(String e){ this.categoryEmoji = e; }
}
