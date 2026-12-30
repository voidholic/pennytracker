package com.pennytracker.models;

import java.util.List;

// Representa una categoría (Alimentación, Transporte, etc.)
public class Categoria {
    private int    id;
    private int    userId;
    private String nombre;
    private String emoji;

    public Categoria() {}

    public Categoria(int userId, String nombre, String emoji) {
        this.userId = userId;
        this.nombre = nombre;
        this.emoji  = emoji;
    }

    // Posición de la categoría con ese id en la lista, o -1 si no está
    public static int indexOfId(List<Categoria> categorias, int id) {
        for (int i = 0; i < categorias.size(); i++) {
            if (categorias.get(i).getId() == id) {
                return i;
            }
        }
        return -1;
    }

    public int    getId()            { return id; }
    public void   setId(int id)      { this.id = id; }
    public int    getUserId()        { return userId; }
    public void   setUserId(int uid) { this.userId = uid; }
    public String getNombre()        { return nombre; }
    public void   setNombre(String n){ this.nombre = n; }
    public String getEmoji()         { return emoji; }
    public void   setEmoji(String e) { this.emoji = e; }
}
