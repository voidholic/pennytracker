package com.pennytracker.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.pennytracker.R;
import com.pennytracker.database.CategoriaDAO;
import com.pennytracker.database.UsuarioDAO;
import com.pennytracker.models.Usuario;
import com.pennytracker.utils.SessionManager;

import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class RegisterActivity extends AppCompatActivity {

    // El hash de la contraseña es costoso: se calcula fuera del hilo principal
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private Button btnRegister;
    private ProgressBar progressRegister;
    private EditText etNombre;
    private EditText etApellido;
    private EditText etEdad;
    private EditText etEmail;
    private EditText etPassword;
    private UsuarioDAO usuarioDAO;
    private CategoriaDAO categoriaDAO;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        usuarioDAO = new UsuarioDAO(this);
        categoriaDAO = new CategoriaDAO(this);
        sessionManager = new SessionManager(this);

        etNombre = findViewById(R.id.etNombre);
        etApellido = findViewById(R.id.etApellido);
        etEdad = findViewById(R.id.etEdad);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnRegister = findViewById(R.id.btnRegister);
        progressRegister = findViewById(R.id.progressRegister);
        TextView tvGoLogin = findViewById(R.id.tvGoLogin);

        btnRegister.setOnClickListener(v -> register());
        tvGoLogin.setOnClickListener(v -> finish());
    }

    @Override
    protected void onDestroy() {
        executor.shutdown();
        super.onDestroy();
    }

    private void register() {
        String nombre = etNombre.getText().toString().trim();
        String apellido = etApellido.getText().toString().trim();
        String edadText = etEdad.getText().toString().trim();
        String email = etEmail.getText().toString().trim().toLowerCase(Locale.US);
        String password = etPassword.getText().toString().trim();

        if (nombre.isEmpty() || apellido.isEmpty() || edadText.isEmpty()
                || email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Completa todos los campos", Toast.LENGTH_SHORT).show();
            return;
        }

        int edad;
        try {
            edad = Integer.parseInt(edadText);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Ingresa una edad válida", Toast.LENGTH_SHORT).show();
            return;
        }

        if (usuarioDAO.emailExiste(email)) {
            Toast.makeText(this, "Ese email ya está registrado", Toast.LENGTH_SHORT).show();
            return;
        }

        Usuario usuario = new Usuario(nombre, apellido, email, password, edad);
        setLoading(true);
        executor.execute(() -> {
            long userId = usuarioDAO.insert(usuario);
            if (userId != -1) {
                categoriaDAO.insertDefaults((int) userId);
            }
            runOnUiThread(() -> onRegisterResult(userId));
        });
    }

    private void onRegisterResult(long userId) {
        if (isFinishing() || isDestroyed()) {
            return;
        }

        setLoading(false);
        if (userId == -1) {
            Toast.makeText(this, "No se pudo registrar el usuario", Toast.LENGTH_SHORT).show();
            return;
        }

        sessionManager.saveSession((int) userId);
        openDashboard();
    }

    // Bloquea el botón y muestra el progreso mientras se calcula el hash
    private void setLoading(boolean loading) {
        btnRegister.setEnabled(!loading);
        btnRegister.setText(loading ? "" : "Registrarme");
        progressRegister.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private void openDashboard() {
        Intent intent = new Intent(this, DashboardActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }
}
