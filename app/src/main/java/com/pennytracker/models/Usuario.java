package com.pennytracker.models;

// Representa un usuario registrado en la app
public class Usuario {
    private int    id;
    private String nombre;
    private String apellido;
    private String email;
    private String password;
    private int    edad;

    public Usuario() {}

    // Constructor para registro
    public Usuario(String nombre, String apellido, String email, String password, int edad) {
        this.nombre   = nombre;
        this.apellido = apellido;
        this.email    = email;
        this.password = password;
        this.edad     = edad;
    }

    // Getters y Setters
    public int    getId()        { return id; }
    public void   setId(int id)  { this.id = id; }
    public String getNombre()    { return nombre; }
    public void   setNombre(String n) { this.nombre = n; }
    public String getApellido()  { return apellido; }
    public void   setApellido(String a) { this.apellido = a; }
    public String getEmail()     { return email; }
    public void   setEmail(String e)    { this.email = e; }
    public String getPassword()  { return password; }
    public void   setPassword(String p) { this.password = p; }
    public int    getEdad()      { return edad; }
    public void   setEdad(int e) { this.edad = e; }
}
