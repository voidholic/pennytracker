package com.pennytracker.database;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "pennytracker.db";
    private static final int DB_VERSION = 8;

    private static final String SQL_USERS =
            "CREATE TABLE users (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "nombre TEXT NOT NULL," +
                    "apellido TEXT NOT NULL," +
                    "email TEXT NOT NULL UNIQUE," +
                    "password TEXT NOT NULL," +
                    "edad INTEGER," +
                    "created_at TEXT DEFAULT (datetime('now'))" +
                    ")";

    private static final String SQL_CATEGORIES =
            "CREATE TABLE categories (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "user_id INTEGER NOT NULL," +
                    "nombre TEXT NOT NULL," +
                    "emoji TEXT DEFAULT '$'," +
                    "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE" +
                    ")";

    private static final String SQL_GOALS =
            "CREATE TABLE goals (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "user_id INTEGER NOT NULL," +
                    "descripcion TEXT NOT NULL," +
                    "monto_meta REAL NOT NULL," +
                    "monto_actual REAL NOT NULL DEFAULT 0," +
                    "created_at TEXT DEFAULT (datetime('now'))," +
                    "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE" +
                    ")";

    private static final String SQL_TRANSACTIONS =
            "CREATE TABLE transactions (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "user_id INTEGER NOT NULL," +
                    "category_id INTEGER," +
                    "goal_id INTEGER," +
                    "tipo TEXT NOT NULL," +
                    "monto REAL NOT NULL," +
                    "descripcion TEXT," +
                    "fecha TEXT NOT NULL," +
                    "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE," +
                    "FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE SET NULL," +
                    "FOREIGN KEY (goal_id) REFERENCES goals(id) ON DELETE SET NULL" +
                    ")";

    private static final String SQL_BUDGETS =
            "CREATE TABLE budgets (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "user_id INTEGER NOT NULL," +
                    "category_id INTEGER NOT NULL," +
                    "limite REAL NOT NULL," +
                    "mes INTEGER NOT NULL," +
                    "anio INTEGER NOT NULL," +
                    "gastado_base REAL NOT NULL DEFAULT 0," +
                    "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE," +
                    "FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE CASCADE" +
                    ")";

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(SQL_USERS);
        db.execSQL(SQL_CATEGORIES);
        db.execSQL(SQL_GOALS);
        db.execSQL(SQL_TRANSACTIONS);
        db.execSQL(SQL_BUDGETS);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 3) {
            try {
                db.execSQL("ALTER TABLE goals ADD COLUMN monto_actual REAL NOT NULL DEFAULT 0");
            } catch (Exception ignored) {
            }
        }
        if (oldVersion < 4) {
            try {
                db.execSQL("ALTER TABLE budgets ADD COLUMN gastado_base REAL NOT NULL DEFAULT 0");
            } catch (Exception ignored) {
            }
        }
        if (oldVersion < 5) {
            migrateTransactionsAllowIncomeWithoutCategory(db);
        }
        if (oldVersion < 6) {
            try {
                db.execSQL("ALTER TABLE transactions ADD COLUMN goal_id INTEGER");
            } catch (Exception ignored) {
            }
        }
        if (oldVersion < 7) {
            try {
                db.execSQL("UPDATE transactions SET tipo = 'gasto', category_id = NULL WHERE goal_id IS NOT NULL AND goal_id > 0 AND tipo = 'ingreso'");
            } catch (Exception ignored) {
            }
        }
        if (oldVersion < 8) {
            try {
                db.execSQL("DELETE FROM categories WHERE LOWER(nombre) = 'salario'");
            } catch (Exception ignored) {
            }
        }
    }

    private void migrateTransactionsAllowIncomeWithoutCategory(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS transactions_new (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "user_id INTEGER NOT NULL," +
                "category_id INTEGER," +
                "goal_id INTEGER," +
                "tipo TEXT NOT NULL," +
                "monto REAL NOT NULL," +
                "descripcion TEXT," +
                "fecha TEXT NOT NULL," +
                "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE," +
                "FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE SET NULL," +
                "FOREIGN KEY (goal_id) REFERENCES goals(id) ON DELETE SET NULL" +
                ")");
        db.execSQL("INSERT INTO transactions_new (id, user_id, category_id, goal_id, tipo, monto, descripcion, fecha) " +
                "SELECT id, user_id, CASE WHEN tipo='ingreso' THEN NULL ELSE category_id END, NULL, tipo, monto, descripcion, fecha FROM transactions");
        db.execSQL("DROP TABLE transactions");
        db.execSQL("ALTER TABLE transactions_new RENAME TO transactions");
    }
}