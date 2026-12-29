package com.pennytracker.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.util.ArrayList;
import java.util.List;
import com.pennytracker.models.Objetivo;

public class ObjetivoDAO {

    private final SQLiteDatabase db;

    public ObjetivoDAO(Context ctx) {
        db = new DatabaseHelper(ctx).getWritableDatabase();
    }

    public long insert(Objetivo g) {
        ContentValues cv = new ContentValues();
        cv.put("user_id",      g.getUserId());
        cv.put("descripcion",  g.getDescripcion());
        cv.put("monto_meta",   g.getMontoMeta());
        cv.put("monto_actual", 0);
        return db.insert("goals", null, cv);
    }

    public List<Objetivo> getByUser(int userId) {
        List<Objetivo> list = new ArrayList<>();
        Cursor c = db.rawQuery(
                "SELECT g.*, " +
                        "MAX(IFNULL((SELECT SUM(CASE WHEN t.tipo = 'ingreso' THEN t.monto ELSE -t.monto END) " +
                        "FROM transactions t WHERE t.user_id = g.user_id), 0), 0) AS fondo_actual " +
                        "FROM goals g WHERE g.user_id = ? ORDER BY g.id DESC",
                new String[]{ String.valueOf(userId) }
        );
        while (c.moveToNext()) {
            Objetivo g = new Objetivo();
            g.setId(c.getInt(c.getColumnIndexOrThrow("id")));
            g.setUserId(userId);
            g.setDescripcion(c.getString(c.getColumnIndexOrThrow("descripcion")));
            g.setMontoMeta(c.getDouble(c.getColumnIndexOrThrow("monto_meta")));
            g.setMontoActual(c.getDouble(c.getColumnIndexOrThrow("fondo_actual")));
            list.add(g);
        }
        c.close();
        return list;
    }

    public void update(Objetivo g) {
        ContentValues cv = new ContentValues();
        cv.put("descripcion",  g.getDescripcion());
        cv.put("monto_meta",   g.getMontoMeta());
        db.update("goals", cv, "id = ?", new String[]{ String.valueOf(g.getId()) });
    }

    public void delete(int id) {
        db.delete("goals", "id = ?", new String[]{ String.valueOf(id) });
    }
}