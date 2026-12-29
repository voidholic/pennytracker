package com.pennytracker.utils;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {

    private static final String PREFS_NAME = "pennytracker_session";
    private static final String KEY_USER_ID = "user_id";
    private static final int    NO_USER     = -1;

    private final SharedPreferences prefs;

    public SessionManager(Context ctx) {
        prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    // Guardar sesión al hacer login
    public void saveSession(int userId) {
        prefs.edit().putInt(KEY_USER_ID, userId).apply();
    }

    // Obtener el userId guardado
    public int getUserId() {
        return prefs.getInt(KEY_USER_ID, NO_USER);
    }

    // ¿Hay sesión activa?
    public boolean isLoggedIn() {
        return getUserId() != NO_USER;
    }

    // Cerrar sesión
    public void logout() {
        prefs.edit().remove(KEY_USER_ID).apply();
    }
}
