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
import com.pennytracker.database.UsuarioDAO;
import com.pennytracker.models.Usuario;
import com.pennytracker.utils.SessionManager;

import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class LoginActivity extends AppCompatActivity {

    // El hash de la contraseña es costoso: se calcula fuera del hilo principal
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private Button btnLogin;
    private ProgressBar progressLogin;
    private EditText etEmail;
    private EditText etPassword;
    private UsuarioDAO usuarioDAO;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        usuarioDAO = new UsuarioDAO(this);
        sessionManager = new SessionManager(this);

        if (sessionManager.isLoggedIn()) {
            openDashboard();
            return;
        }

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        progressLogin = findViewById(R.id.progressLogin);
        TextView tvGoRegister = findViewById(R.id.tvGoRegister);

        btnLogin.setOnClickListener(v -> login());
        tvGoRegister.setOnClickListener(v ->
                startActivity(new Intent(LoginActivity.this, RegisterActivity.class)));
    }

    @Override
    protected void onDestroy() {
        executor.shutdown();
        super.onDestroy();
    }

    private void login() {
        String email = etEmail.getText().toString().trim().toLowerCase(Locale.US);
        String password = etPassword.getText().toString().trim();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Completa email y contraseña", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);
        executor.execute(() -> {
            Usuario usuario = usuarioDAO.login(email, password);
            runOnUiThread(() -> onLoginResult(usuario));
        });
    }

    private void onLoginResult(Usuario usuario) {
        if (isFinishing() || isDestroyed()) {
            return;
        }

        setLoading(false);
        if (usuario == null) {
            Toast.makeText(this, "Credenciales incorrectas", Toast.LENGTH_SHORT).show();
            return;
        }

        sessionManager.saveSession(usuario.getId());
        openDashboard();
    }

    // Bloquea el botón y muestra el progreso mientras se calcula el hash
    private void setLoading(boolean loading) {
        btnLogin.setEnabled(!loading);
        btnLogin.setText(loading ? "" : "Ingresar");
        progressLogin.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private void openDashboard() {
        Intent intent = new Intent(this, DashboardActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }
}
