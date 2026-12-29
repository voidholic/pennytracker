package com.pennytracker.database;

import com.pennytracker.models.Usuario;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.util.Locale;


public class UsuarioDAO {

    private final SQLiteDatabase db;

    public UsuarioDAO(Context ctx) {
        db = new DatabaseHelper(ctx).getWritableDatabase();
    }

    // INSERTAR un usuario nuevo — devuelve el id generado
    public long insert(Usuario u) {
        ContentValues cv = new ContentValues();
        cv.put("nombre",   u.getNombre());
        cv.put("apellido", u.getApellido());
        cv.put("email",    u.getEmail().trim().toLowerCase(Locale.US));
        cv.put("password", u.getPassword());
        cv.put("edad",     u.getEdad());
        return db.insert("users", null, cv);
    }

    // BUSCAR usuario por email y password (para login)
    public Usuario login(String email, String password) {
        Cursor c = db.rawQuery(
                "SELECT * FROM users WHERE LOWER(email) = LOWER(?) AND password = ?",
                new String[]{ email.trim(), password }
        );
        if (c.moveToFirst()) {
            Usuario u = new Usuario();
            u.setId(c.getInt(c.getColumnIndexOrThrow("id")));
            u.setNombre(c.getString(c.getColumnIndexOrThrow("nombre")));
            u.setApellido(c.getString(c.getColumnIndexOrThrow("apellido")));
            u.setEmail(c.getString(c.getColumnIndexOrThrow("email")));
            u.setEdad(c.getInt(c.getColumnIndexOrThrow("edad")));
            c.close();
            return u;
        }
        c.close();
        return null;  // credenciales incorrectas
    }

    // VERIFICAR si un email ya está registrado
    public boolean emailExiste(String email) {
        Cursor c = db.rawQuery(
                "SELECT id FROM users WHERE LOWER(email) = LOWER(?)", new String[]{ email.trim() }
        );
        boolean existe = c.getCount() > 0;
        c.close();
        return existe;
    }

    public Usuario getById(int id) {
        Cursor c = db.rawQuery(
                "SELECT * FROM users WHERE id = ?", new String[]{ String.valueOf(id) }
        );
        if (c.moveToFirst()) {
            Usuario u = new Usuario();
            u.setId(c.getInt(c.getColumnIndexOrThrow("id")));
            u.setNombre(c.getString(c.getColumnIndexOrThrow("nombre")));
            u.setApellido(c.getString(c.getColumnIndexOrThrow("apellido")));
            u.setEmail(c.getString(c.getColumnIndexOrThrow("email")));
            u.setEdad(c.getInt(c.getColumnIndexOrThrow("edad")));
            c.close();
            return u;
        }
        c.close();
        return null;
    }

    // ACTUALIZAR datos del perfil
    public void update(Usuario u) {
        ContentValues cv = new ContentValues();
        cv.put("nombre",   u.getNombre());
        cv.put("apellido", u.getApellido());
        cv.put("edad",     u.getEdad());
        db.update("users", cv, "id = ?", new String[]{ String.valueOf(u.getId()) });
    }
}
