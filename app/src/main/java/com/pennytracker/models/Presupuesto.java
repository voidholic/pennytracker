package com.pennytracker.models;

// Límite mensual de gasto por categoría
public class Presupuesto {
    private int    id;
    private int    userId;
    private int    categoryId;
    private double limite;
    private int    mes;   // 1..12
    private int    anio;

    // Campos extra para mostrar en UI
    private String categoryName;
    private String categoryEmoji;
    private double gastado;  // calculado desde transactions

    public Presupuesto() {}

    public Presupuesto(int userId, int categoryId, double limite, int mes, int anio) {
        this.userId     = userId;
        this.categoryId = categoryId;
        this.limite     = limite;
        this.mes        = mes;
        this.anio       = anio;
    }

    public int    getId()              { return id; }
    public void   setId(int id)        { this.id = id; }
    public int    getUserId()          { return userId; }
    public void   setUserId(int u)     { this.userId = u; }
    public int    getCategoryId()      { return categoryId; }
    public void   setCategoryId(int c) { this.categoryId = c; }
    public double getLimite()          { return limite; }
    public void   setLimite(double l)  { this.limite = l; }
    public int    getMes()             { return mes; }
    public void   setMes(int m)        { this.mes = m; }
    public int    getAnio()            { return anio; }
    public void   setAnio(int a)       { this.anio = a; }
    public String getCategoryName()    { return categoryName; }
    public void   setCategoryName(String n){ this.categoryName = n; }
    public String getCategoryEmoji()   { return categoryEmoji; }
    public void   setCategoryEmoji(String e){ this.categoryEmoji = e; }
    public double getGastado()         { return gastado; }
    public void   setGastado(double g) { this.gastado = g; }
}
