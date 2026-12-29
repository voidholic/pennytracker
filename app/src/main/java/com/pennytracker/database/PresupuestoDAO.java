package com.pennytracker.database;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.util.ArrayList;
import java.util.List;
import com.pennytracker.models.Presupuesto;

public class PresupuestoDAO {

    private final SQLiteDatabase db;

    public PresupuestoDAO(Context ctx) {
        db = new DatabaseHelper(ctx).getWritableDatabase();
    }

    // GUARDAR o ACTUALIZAR lÃƒÆ’Ã‚Â­mite (si ya existe para ese mes/categorÃƒÆ’Ã‚Â­a, actualiza)
    public void saveOrUpdate(Presupuesto b) {
        Cursor c = db.rawQuery(
                "SELECT id FROM budgets WHERE user_id=? AND category_id=? AND mes=? AND anio=?",
                new String[]{ String.valueOf(b.getUserId()), String.valueOf(b.getCategoryId()),
                        String.valueOf(b.getMes()),    String.valueOf(b.getAnio()) }
        );
        ContentValues cv = new ContentValues();
        cv.put("limite", b.getLimite());
        if (c.moveToFirst()) {
            // Ya existe: actualiza
            int id = c.getInt(0);
            db.update("budgets", cv, "id = ?", new String[]{ String.valueOf(id) });
        } else {
            // No existe: inserta
            cv.put("user_id",     b.getUserId());
            cv.put("category_id", b.getCategoryId());
            cv.put("mes",         b.getMes());
            cv.put("anio",        b.getAnio());
            cv.put("gastado_base", 0);
            db.insert("budgets", null, cv);
        }
        c.close();
    }

    public void delete(int id) {
        db.delete("budgets", "id = ?", new String[]{ String.valueOf(id) });
    }


    public void resetSpentBase(Presupuesto b) {
        double currentSpent = getRawSpent(b.getUserId(), b.getCategoryId(), b.getMes(), b.getAnio());
        ContentValues cv = new ContentValues();
        cv.put("gastado_base", currentSpent);
        db.update("budgets", cv, "id = ?", new String[]{ String.valueOf(b.getId()) });
    }

    private double getRawSpent(int userId, int categoryId, int mes, int anio) {
        Cursor c = db.rawQuery(
                "SELECT IFNULL(SUM(monto), 0) FROM transactions " +
                        "WHERE user_id=? AND category_id=? AND tipo='gasto' " +
                        "AND substr(fecha, 6, 2)=printf('%02d', ?) " +
                        "AND substr(fecha, 1, 4)=?",
                new String[]{
                        String.valueOf(userId),
                        String.valueOf(categoryId),
                        String.valueOf(mes),
                        String.valueOf(anio)
                }
        );
        double total = 0;
        if (c.moveToFirst()) {
            total = c.getDouble(0);
        }
        c.close();
        return total;
    }

    public Presupuesto getForCategoryPeriod(int userId, int categoryId, int mes, int anio) {
        List<Presupuesto> budgets = getWithSpent(userId, mes, anio);
        for (Presupuesto presupuesto : budgets) {
            if (presupuesto.getCategoryId() == categoryId) {
                return presupuesto;
            }
        }
        return null;
    }
    // OBTENER presupuestos del mes actual con lo gastado
    public List<Presupuesto> getWithSpent(int userId, int mes, int anio) {
        List<Presupuesto> list = new ArrayList<>();
        String sql =
                "SELECT b.*, c.nombre AS cat_nombre, c.emoji AS cat_emoji," +
                        "  MAX(IFNULL((SELECT SUM(t.monto) FROM transactions t" +
                        "    WHERE t.user_id=b.user_id AND t.category_id=b.category_id" +
                        "    AND t.tipo='gasto'" +
                        "    AND substr(t.fecha, 6, 2)=printf('%02d', b.mes)" +
                        "    AND substr(t.fecha, 1, 4)=CAST(b.anio AS TEXT)), 0) - IFNULL(b.gastado_base, 0), 0) AS gastado" +
                        " FROM budgets b JOIN categories c ON c.id = b.category_id" +
                        " WHERE b.user_id=? AND b.mes=? AND b.anio=?" +
                        " GROUP BY b.id, b.user_id, b.category_id, b.limite, b.mes, b.anio, b.gastado_base, c.nombre, c.emoji";
        Cursor c = db.rawQuery(sql,
                new String[]{ String.valueOf(userId), String.valueOf(mes), String.valueOf(anio) });
        while (c.moveToNext()) {
            Presupuesto b2 = new Presupuesto();
            b2.setId(c.getInt(c.getColumnIndexOrThrow("id")));
            b2.setUserId(userId);
            b2.setCategoryId(c.getInt(c.getColumnIndexOrThrow("category_id")));
            b2.setLimite(c.getDouble(c.getColumnIndexOrThrow("limite")));
            b2.setMes(mes); b2.setAnio(anio);
            b2.setCategoryName(c.getString(c.getColumnIndexOrThrow("cat_nombre")));
            b2.setCategoryEmoji(c.getString(c.getColumnIndexOrThrow("cat_emoji")));
            b2.setGastado(c.getDouble(c.getColumnIndexOrThrow("gastado")));
            list.add(b2);
        }
        c.close();
        return list;
    }
}
