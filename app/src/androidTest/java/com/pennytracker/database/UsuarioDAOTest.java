package com.pennytracker.database;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.ContentValues;
import android.content.Context;
import android.content.ContextWrapper;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.pennytracker.models.Usuario;
import com.pennytracker.utils.PasswordHasher;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;

/** Runs against a separate database file, never the real one. */
@RunWith(AndroidJUnit4.class)
public class UsuarioDAOTest {

    private static final String EMAIL = "ana@example.com";
    private static final String PASSWORD = "secreta-123";

    private File testDatabase;
    private SQLiteDatabase db;
    private UsuarioDAO dao;

    @Before
    public void setUp() {
        Context target = InstrumentationRegistry.getInstrumentation().getTargetContext();
        testDatabase = target.getDatabasePath("usuario-dao-test.db");
        SQLiteDatabase.deleteDatabase(testDatabase);
        Context context = new ContextWrapper(target) {
            @Override
            public File getDatabasePath(String name) {
                return testDatabase;
            }
        };
        db = new DatabaseHelper(context).getWritableDatabase();
        dao = new UsuarioDAO(context);
    }

    @After
    public void tearDown() {
        db.close();
        SQLiteDatabase.deleteDatabase(testDatabase);
    }

    @Test
    public void insert_storesAHashAndAllowsLogin() {
        dao.insert(new Usuario("Ana", "Demo", EMAIL, PASSWORD, 25));

        assertTrue(storedPassword().startsWith("pbkdf2_sha256$"));
        assertNotNull(dao.login("ANA@example.com", PASSWORD));
        assertNull(dao.login(EMAIL, "incorrecta"));
        assertNull(dao.login("nadie@example.com", PASSWORD));
    }

    @Test
    public void login_rehashesALegacyPlainTextPassword() {
        insertLegacyUser();

        assertNotNull(dao.login(EMAIL, PASSWORD));

        String migrated = storedPassword();
        assertFalse(PasswordHasher.needsRehash(migrated));
        assertNotNull(dao.login(EMAIL, PASSWORD));
        assertEquals("A current hash must not be rewritten", migrated, storedPassword());
    }

    @Test
    public void login_withWrongPasswordLeavesTheLegacyValueUntouched() {
        insertLegacyUser();

        assertNull(dao.login(EMAIL, "incorrecta"));
        assertEquals(PASSWORD, storedPassword());
    }

    private void insertLegacyUser() {
        ContentValues values = new ContentValues();
        values.put("nombre", "Ana");
        values.put("apellido", "Demo");
        values.put("email", EMAIL);
        values.put("password", PASSWORD);
        values.put("edad", 25);
        db.insertOrThrow("users", null, values);
    }

    private String storedPassword() {
        try (Cursor c = db.rawQuery("SELECT password FROM users WHERE email = ?", new String[]{EMAIL})) {
            assertTrue(c.moveToFirst());
            return c.getString(0);
        }
    }
}
