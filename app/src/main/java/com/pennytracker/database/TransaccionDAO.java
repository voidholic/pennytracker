package com.pennytracker.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.util.ArrayList;
import java.util.List;
import com.pennytracker.models.Transaccion;

public class TransaccionDAO {

    private final SQLiteDatabase db;

    public TransaccionDAO(Context ctx) {
        db = new DatabaseHelper(ctx).getWritableDatabase();
    }

    public long insert(Transaccion t) {
        ContentValues cv = buildValues(t);
        return db.insert("transactions", null, cv);
    }

    public void update(Transaccion t) {
        ContentValues cv = buildValues(t);
        db.update("transactions", cv, "id = ?", new String[]{ String.valueOf(t.getId()) });
    }

    private ContentValues buildValues(Transaccion t) {
        ContentValues cv = new ContentValues();
        cv.put("user_id", t.getUserId());
        if ("gasto".equals(t.getTipo()) && t.getCategoryId() > 0) {
            cv.put("category_id", t.getCategoryId());
        } else {
            cv.putNull("category_id");
        }
        if (t.getGoalId() > 0) {
            cv.put("goal_id", t.getGoalId());
        } else {
            cv.putNull("goal_id");
        }
        cv.put("tipo", t.getTipo());
        cv.put("monto", t.getMonto());
        cv.put("descripcion", t.getDescripcion());
        cv.put("fecha", t.getFecha());
        return cv;
    }

    public List<Transaccion> getRecent(int userId) {
        return queryWithJoin(userId, null, 10);
    }

    public List<Transaccion> getAll(int userId) {
        return queryWithJoin(userId, null, -1);
    }

    public double getTotalIngresos(int userId) {
        return getTotal(userId, "ingreso");
    }

    public double getTotalGastos(int userId) {
        return getTotal(userId, "gasto");
    }

    public void delete(int id) {
        db.delete("transactions", "id = ?", new String[]{ String.valueOf(id) });
    }

    private List<Transaccion> queryWithJoin(int userId, String tipo, int limit) {
        List<Transaccion> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
                "SELECT t.*, c.nombre AS cat_nombre, c.emoji AS cat_emoji, g.descripcion AS goal_desc " +
                "FROM transactions t " +
                "LEFT JOIN categories c ON c.id = t.category_id " +
                "LEFT JOIN goals g ON g.id = t.goal_id " +
                "WHERE t.user_id = ? ");

        List<String> args = new ArrayList<>();
        args.add(String.valueOf(userId));

        if (tipo != null) {
            sql.append("AND t.tipo = ? ");
            args.add(tipo);
        }

        sql.append("ORDER BY t.fecha DESC, t.id DESC ");
        if (limit > 0) {
            sql.append("LIMIT ").append(limit);
        }

        Cursor c = db.rawQuery(sql.toString(), args.toArray(new String[0]));
        while (c.moveToNext()) {
            Transaccion tr = new Transaccion();
            tr.setId(c.getInt(c.getColumnIndexOrThrow("id")));
            tr.setUserId(userId);
            tr.setCategoryId(c.isNull(c.getColumnIndexOrThrow("category_id"))
                    ? 0
                    : c.getInt(c.getColumnIndexOrThrow("category_id")));
            tr.setGoalId(c.isNull(c.getColumnIndexOrThrow("goal_id"))
                    ? 0
                    : c.getInt(c.getColumnIndexOrThrow("goal_id")));
            tr.setTipo(c.getString(c.getColumnIndexOrThrow("tipo")));
            tr.setMonto(c.getDouble(c.getColumnIndexOrThrow("monto")));
            tr.setDescripcion(c.getString(c.getColumnIndexOrThrow("descripcion")));
            tr.setFecha(c.getString(c.getColumnIndexOrThrow("fecha")));

            String goalDescription = c.getString(c.getColumnIndexOrThrow("goal_desc"));
            if (tr.getGoalId() > 0 && goalDescription != null) {
                tr.setCategoryName("Fondo: " + goalDescription);
                tr.setCategoryEmoji("🎯");
            } else if ("ingreso".equals(tr.getTipo())) {
                tr.setCategoryName("Ingreso");
                tr.setCategoryEmoji("💰");
            } else {
                String name = c.getString(c.getColumnIndexOrThrow("cat_nombre"));
                String emoji = c.getString(c.getColumnIndexOrThrow("cat_emoji"));
                tr.setCategoryName(name == null ? "Sin categoría" : name);
                tr.setCategoryEmoji(emoji == null ? "💸" : emoji);
            }
            list.add(tr);
        }
        c.close();
        return list;
    }

    private double getTotal(int userId, String tipo) {
        Cursor c = db.rawQuery(
                "SELECT SUM(monto) FROM transactions WHERE user_id = ? AND tipo = ?",
                new String[]{ String.valueOf(userId), tipo }
        );
        double total = 0;
        if (c.moveToFirst()) total = c.getDouble(0);
        c.close();
        return total;
    }
}