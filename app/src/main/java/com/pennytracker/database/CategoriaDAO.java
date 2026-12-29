package com.pennytracker.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.util.ArrayList;
import java.util.List;
import com.pennytracker.models.Categoria;

public class CategoriaDAO {

    private final SQLiteDatabase db;

    public CategoriaDAO(Context ctx) {
        db = new DatabaseHelper(ctx).getWritableDatabase();
        deleteSalaryCategory();
    }

    private void deleteSalaryCategory() {
        db.delete("categories", "LOWER(TRIM(nombre)) = ?", new String[]{"salario"});
    }

    // INSERTAR una categoría
    public long insert(Categoria cat) {
        ContentValues cv = new ContentValues();
        cv.put("user_id", cat.getUserId());
        cv.put("nombre",  cat.getNombre());
        cv.put("emoji",   cat.getEmoji());
        return db.insert("categories", null, cv);
    }

    // OBTENER todas las categorías de un usuario
    public List<Categoria> getByUser(int userId) {
        List<Categoria> list = new ArrayList<>();
        Cursor c = db.rawQuery(
                "SELECT * FROM categories WHERE user_id = ? ORDER BY nombre ASC",
                new String[]{ String.valueOf(userId) }
        );
        while (c.moveToNext()) {
            Categoria cat = new Categoria();
            cat.setId(c.getInt(c.getColumnIndexOrThrow("id")));
            cat.setUserId(userId);
            cat.setNombre(c.getString(c.getColumnIndexOrThrow("nombre")));
            cat.setEmoji(c.getString(c.getColumnIndexOrThrow("emoji")));
            list.add(cat);
        }
        c.close();
        return list;
    }

    // ELIMINAR una categoría por id
    public void delete(int id) {
        db.delete("categories", "id = ?", new String[]{ String.valueOf(id) });
    }

    public void update(Categoria cat) {
        ContentValues cv = new ContentValues();
        cv.put("nombre", cat.getNombre());
        cv.put("emoji", cat.getEmoji());
        db.update("categories", cv, "id = ?", new String[]{ String.valueOf(cat.getId()) });
    }

    // INSERTAR categorías por defecto al registrar usuario nuevo
    public void insertDefaults(int userId) {
        String[][] defaults = {
                {"Alimentación",    "🍔"},
                {"Transporte",      "🚌"},
                {"Educación",       "📚"},
                {"Entretenimiento", "🎮"},
                {"Salud",           "💊"},
                {"Suscripciones",   "📱"},                {"Otro",            "📦"}
        };
        for (String[] d : defaults) {
            insert(new Categoria(userId, d[0], d[1]));
        }
    }
}

