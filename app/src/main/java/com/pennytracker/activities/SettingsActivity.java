package com.pennytracker.activities;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.pennytracker.R;
import com.pennytracker.database.CategoriaDAO;
import com.pennytracker.database.UsuarioDAO;
import com.pennytracker.models.Categoria;
import com.pennytracker.models.Usuario;
import com.pennytracker.utils.SessionManager;

import java.util.List;

public class SettingsActivity extends AppCompatActivity {

    private static final String[] CATEGORY_EMOJIS = {
            "$", "🍔", "🚌", "📚", "🎮", "💊", "📱", "📦", "🏠", "🛒", "🚗", "🎁", "💼", "✈️", "☕"
    };

    private SessionManager sessionManager;
    private CategoriaDAO categoriaDAO;
    private UsuarioDAO usuarioDAO;
    private LinearLayout containerCategories;
    private TextView tvUserInfo;
    private int userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        sessionManager = new SessionManager(this);
        if (!sessionManager.isLoggedIn()) {
            goToLogin();
            return;
        }

        userId = sessionManager.getUserId();
        categoriaDAO = new CategoriaDAO(this);
        usuarioDAO = new UsuarioDAO(this);

        containerCategories = findViewById(R.id.containerCategories);
        tvUserInfo = findViewById(R.id.tvUserInfo);
        Button btnAddCategory = findViewById(R.id.btnAddCategory);
        Button btnEditUser = findViewById(R.id.btnEditUser);
        Button btnLogout = findViewById(R.id.btnLogout);

        btnAddCategory.setOnClickListener(v -> showCategoryDialog(null));
        btnEditUser.setOnClickListener(v -> showUserDialog());
        btnLogout.setOnClickListener(v -> {
            sessionManager.logout();
            goToLogin();
        });

        setupBottomNavigation();
        refreshScreen();
    }

    private void refreshScreen() {
        renderUser();
        renderCategories();
    }

    private void renderUser() {
        Usuario usuario = usuarioDAO.getById(userId);
        if (usuario == null) {
            tvUserInfo.setText("No se pudo cargar el usuario");
            return;
        }

        tvUserInfo.setText(
                "Nombre: " + usuario.getNombre() + "\n" +
                        "Apellido: " + usuario.getApellido() + "\n" +
                        "Edad: " + usuario.getEdad() + "\n" +
                        "Email: " + usuario.getEmail()
        );
    }

    private void renderCategories() {
        containerCategories.removeAllViews();
        List<Categoria> categories = categoriaDAO.getByUser(userId);

        if (categories.isEmpty()) {
            containerCategories.addView(createTextBox("Aun no hay categorias"));
            return;
        }

        for (Categoria category : categories) {
            LinearLayout row = createSectionBox();

            TextView title = createText(category.getEmoji() + " " + category.getNombre(), 17, true);
            row.addView(title);

            LinearLayout actions = new LinearLayout(this);
            actions.setOrientation(LinearLayout.HORIZONTAL);
            actions.setPadding(0, 12, 0, 0);

            Button edit = new Button(this);
            edit.setText("Editar");
            edit.setOnClickListener(v -> showCategoryDialog(category));
            actions.addView(edit, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

            Button delete = new Button(this);
            delete.setText("Eliminar");
            delete.setBackgroundResource(R.drawable.bg_button_expense);
            delete.setTextColor(ContextCompat.getColor(this, R.color.colorText));
            delete.setOnClickListener(v -> confirmDeleteCategory(category));
            LinearLayout.LayoutParams deleteParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            deleteParams.setMargins(8, 0, 0, 0);
            actions.addView(delete, deleteParams);

            row.addView(actions);
            containerCategories.addView(row);
        }
    }

    private void showCategoryDialog(Categoria category) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_category, null);
        TextView title = view.findViewById(R.id.tvCategoryDialogTitle);
        EditText etName = view.findViewById(R.id.etCategoryName);
        Spinner spEmoji = view.findViewById(R.id.spCategoryEmoji);

        ArrayAdapter<String> emojiAdapter = new ArrayAdapter<>(this, R.layout.spinner_item, CATEGORY_EMOJIS);
        emojiAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spEmoji.setAdapter(emojiAdapter);

        boolean isEdit = category != null;
        title.setText(isEdit ? "Editar categoria" : "Nueva categoria");
        if (isEdit) {
            etName.setText(category.getNombre());
            for (int i = 0; i < CATEGORY_EMOJIS.length; i++) {
                if (CATEGORY_EMOJIS[i].equals(category.getEmoji())) {
                    spEmoji.setSelection(i);
                    break;
                }
            }
        }

        new AlertDialog.Builder(this)
                .setView(view)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar", (dialog, which) -> saveCategory(category, etName, spEmoji))
                .show();
    }

    private void saveCategory(Categoria category, EditText etName, Spinner spEmoji) {
        String name = etName.getText().toString().trim();
        String emoji = spEmoji.getSelectedItem() == null ? "$" : spEmoji.getSelectedItem().toString();

        if (name.isEmpty()) {
            Toast.makeText(this, "Ingresa el nombre de la categoria", Toast.LENGTH_SHORT).show();
            return;
        }

        if (category == null) {
            categoriaDAO.insert(new Categoria(userId, name, emoji));
        } else {
            category.setNombre(name);
            category.setEmoji(emoji);
            categoriaDAO.update(category);
        }

        refreshScreen();
    }

    private void confirmDeleteCategory(Categoria category) {
        new AlertDialog.Builder(this)
                .setTitle("Eliminar categoria")
                .setMessage("Quieres eliminar esta categoria?")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Eliminar", (dialog, which) -> {
                    categoriaDAO.delete(category.getId());
                    refreshScreen();
                })
                .show();
    }

    private void showUserDialog() {
        Usuario usuario = usuarioDAO.getById(userId);
        if (usuario == null) {
            Toast.makeText(this, "No se pudo cargar el usuario", Toast.LENGTH_SHORT).show();
            return;
        }

        View view = LayoutInflater.from(this).inflate(R.layout.dialog_user, null);
        EditText etName = view.findViewById(R.id.etUserName);
        EditText etLastName = view.findViewById(R.id.etUserLastName);
        EditText etAge = view.findViewById(R.id.etUserAge);

        etName.setText(usuario.getNombre());
        etLastName.setText(usuario.getApellido());
        etAge.setText(String.valueOf(usuario.getEdad()));

        new AlertDialog.Builder(this)
                .setView(view)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar", (dialog, which) -> saveUser(usuario, etName, etLastName, etAge))
                .show();
    }

    private void saveUser(Usuario usuario, EditText etName, EditText etLastName, EditText etAge) {
        String name = etName.getText().toString().trim();
        String lastName = etLastName.getText().toString().trim();
        String ageText = etAge.getText().toString().trim();

        if (name.isEmpty() || lastName.isEmpty() || ageText.isEmpty()) {
            Toast.makeText(this, "Completa nombre, apellido y edad", Toast.LENGTH_SHORT).show();
            return;
        }

        int age;
        try {
            age = Integer.parseInt(ageText);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Ingresa una edad valida", Toast.LENGTH_SHORT).show();
            return;
        }

        usuario.setNombre(name);
        usuario.setApellido(lastName);
        usuario.setEdad(age);
        usuarioDAO.update(usuario);
        refreshScreen();
    }

    private LinearLayout createSectionBox() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundResource(R.drawable.bg_card);
        box.setPadding(18, 18, 18, 18);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, 0, 0, 12);
        box.setLayoutParams(params);
        return box;
    }

    private TextView createTextBox(String text) {
        TextView textView = createText(text, 16, false);
        textView.setBackgroundResource(R.drawable.bg_card);
        textView.setGravity(android.view.Gravity.CENTER);
        textView.setMinHeight(120);
        textView.setPadding(18, 18, 18, 18);
        return textView;
    }

    private TextView createText(String text, int size, boolean bold) {
        TextView textView = new TextView(this);
        textView.setText(text);
        textView.setTextColor(ContextCompat.getColor(this, R.color.colorText));
        textView.setTextSize(size);
        if (bold) {
            textView.setTypeface(null, android.graphics.Typeface.BOLD);
        }
        return textView;
    }

    private void setupBottomNavigation() {
        BottomNavigationView bottomNavigation = findViewById(R.id.bottomNavigation);
        bottomNavigation.setSelectedItemId(R.id.nav_settings);
        bottomNavigation.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_dashboard) {
                startActivity(new Intent(this, DashboardActivity.class));
                return true;
            } else if (id == R.id.nav_statistics) {
                startActivity(new Intent(this, StatisticsActivity.class));
                return true;
            } else if (id == R.id.nav_budgets) {
                startActivity(new Intent(this, BudgetsActivity.class));
                return true;
            } else if (id == R.id.nav_settings) {
                return true;
            }
            return false;
        });
    }

    private void goToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }
}
