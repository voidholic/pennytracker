package com.pennytracker.activities;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.pennytracker.R;
import com.pennytracker.database.CategoriaDAO;
import com.pennytracker.database.ObjetivoDAO;
import com.pennytracker.database.PresupuestoDAO;
import com.pennytracker.models.Categoria;
import com.pennytracker.models.Objetivo;
import com.pennytracker.models.Presupuesto;
import com.pennytracker.utils.SessionManager;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class BudgetsActivity extends AppCompatActivity {

    private SessionManager sessionManager;
    private ObjetivoDAO objetivoDAO;
    private PresupuestoDAO presupuestoDAO;
    private CategoriaDAO categoriaDAO;
    private LinearLayout containerObjetivos;
    private LinearLayout containerPresupuestos;
    private TextView tvBudgetPeriod;
    private int userId;
    private int currentMonth;
    private int currentYear;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_budgets);

        sessionManager = new SessionManager(this);
        if (!sessionManager.isLoggedIn()) {
            goToLogin();
            return;
        }

        userId = sessionManager.getUserId();
        Calendar calendar = Calendar.getInstance();
        currentMonth = calendar.get(Calendar.MONTH) + 1;
        currentYear = calendar.get(Calendar.YEAR);

        objetivoDAO = new ObjetivoDAO(this);
        presupuestoDAO = new PresupuestoDAO(this);
        categoriaDAO = new CategoriaDAO(this);

        containerObjetivos = findViewById(R.id.containerObjetivos);
        containerPresupuestos = findViewById(R.id.containerPresupuestos);
        tvBudgetPeriod = findViewById(R.id.tvBudgetPeriod);
        Button btnAddGoal = findViewById(R.id.btnAddGoal);
        Button btnSetBudget = findViewById(R.id.btnSetBudget);

        btnAddGoal.setOnClickListener(v -> showGoalDialog(null));
        btnSetBudget.setOnClickListener(v -> showBudgetDialog());

        setupBottomNavigation();
        refreshScreen();
    }

    private void refreshScreen() {
        tvBudgetPeriod.setText(String.format(Locale.US, "Mes actual: %02d/%d", currentMonth, currentYear));
        renderGoals();
        renderBudgets();
    }

    private void renderGoals() {
        containerObjetivos.removeAllViews();
        List<Objetivo> objetivos = objetivoDAO.getByUser(userId);

        if (objetivos.isEmpty()) {
            containerObjetivos.addView(createTextBox("Aun no hay objetivos financieros"));
            return;
        }
        for (Objetivo objetivo : objetivos) {
            LinearLayout row = createSectionBox();

            double completed = objetivo.getMontoMeta() > 0
                    ? Math.max(0, objetivo.getMontoActual() / objetivo.getMontoMeta() * 100)
                    : 0;
            double displayedCompleted = Math.min(completed, 100);
            int progress = (int) displayedCompleted;
            double restante = Math.max(objetivo.getMontoMeta() - objetivo.getMontoActual(), 0);

            TextView title = createText(objetivo.getDescripcion(), 17, true);
            row.addView(title);

            TextView detail = createText(
                    String.format(
                            Locale.US,
                            "Avance: $ %.2f / Meta: $ %.2f\nFaltante: $ %.2f | Completado: %.0f%%",
                            objetivo.getMontoActual(),
                            objetivo.getMontoMeta(),
                            restante,
                            displayedCompleted
                    ),
                    15,
                    false
            );
            detail.setPadding(0, 8, 0, 8);
            row.addView(detail);

            ProgressBar progressBar = createProgressBar(progress, R.color.colorIncome);
            row.addView(progressBar);

            LinearLayout actions = new LinearLayout(this);
            actions.setOrientation(LinearLayout.HORIZONTAL);
            actions.setPadding(0, 12, 0, 0);

            Button edit = new Button(this);
            edit.setText("Editar");
            edit.setOnClickListener(v -> showGoalDialog(objetivo));
            actions.addView(edit, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

            Button delete = new Button(this);
            delete.setText("Eliminar");
            delete.setBackgroundResource(R.drawable.bg_button_expense);
            delete.setTextColor(ContextCompat.getColor(this, R.color.colorText));
            delete.setOnClickListener(v -> confirmDeleteGoal(objetivo));
            LinearLayout.LayoutParams deleteParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            deleteParams.setMargins(8, 0, 0, 0);
            actions.addView(delete, deleteParams);

            row.addView(actions);
            containerObjetivos.addView(row);
        }
    }

    private void renderBudgets() {
        containerPresupuestos.removeAllViews();
        List<Presupuesto> presupuestos = presupuestoDAO.getWithSpent(userId, currentMonth, currentYear);

        if (presupuestos.isEmpty()) {
            containerPresupuestos.addView(createTextBox("Aun no hay limites por categoria"));
            return;
        }

        for (Presupuesto presupuesto : presupuestos) {
            LinearLayout row = createSectionBox();
            double disponible = Math.max(presupuesto.getLimite() - presupuesto.getGastado(), 0);
            double excedido = Math.max(presupuesto.getGastado() - presupuesto.getLimite(), 0);
            double spentPercentage = presupuesto.getLimite() > 0
                    ? (presupuesto.getGastado() / presupuesto.getLimite()) * 100
                    : 0;
            int progress = (int) Math.min(Math.max(spentPercentage, 0), 100);

            TextView title = createText(
                    presupuesto.getCategoryEmoji() + " " + presupuesto.getCategoryName(),
                    17,
                    true
            );
            row.addView(title);

            String detailText = String.format(
                    Locale.US,
                    "Gastado: $ %.2f / Limite: $ %.2f\nDisponible: $ %.2f",
                    presupuesto.getGastado(),
                    presupuesto.getLimite(),
                    disponible
            );
            if (excedido > 0) {
                detailText += String.format(Locale.US, "\nExcedido: $ %.2f", excedido);
            }
            TextView detail = createText(detailText, 15, false);
            detail.setPadding(0, 8, 0, 8);
            row.addView(detail);

            ProgressBar progressBar = createProgressBar(progress, R.color.colorExpense);
            row.addView(progressBar);

            LinearLayout actions = new LinearLayout(this);
            actions.setOrientation(LinearLayout.HORIZONTAL);
            actions.setPadding(0, 12, 0, 0);

            Button edit = new Button(this);
            edit.setText("Editar");
            edit.setOnClickListener(v -> showBudgetDialog(presupuesto));
            actions.addView(edit, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

            Button reset = new Button(this);
            reset.setText("Reiniciar");
            reset.setOnClickListener(v -> confirmResetBudget(presupuesto));
            LinearLayout.LayoutParams resetParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            resetParams.setMargins(8, 0, 0, 0);
            actions.addView(reset, resetParams);

            Button delete = new Button(this);
            delete.setText("Eliminar");
            delete.setBackgroundResource(R.drawable.bg_button_expense);
            delete.setTextColor(ContextCompat.getColor(this, R.color.colorText));
            delete.setOnClickListener(v -> confirmDeleteBudget(presupuesto));
            LinearLayout.LayoutParams deleteParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            deleteParams.setMargins(8, 0, 0, 0);
            actions.addView(delete, deleteParams);

            row.addView(actions);
            containerPresupuestos.addView(row);
        }
    }

    private void showGoalDialog(Objetivo objetivo) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_goal, null);
        TextView title = view.findViewById(R.id.tvGoalDialogTitle);
        EditText etDescription = view.findViewById(R.id.etGoalDescription);
        EditText etAmount = view.findViewById(R.id.etGoalAmount);

        boolean isEdit = objetivo != null;
        title.setText(isEdit ? "Editar objetivo" : "Nuevo objetivo");
        if (isEdit) {
            etDescription.setText(objetivo.getDescripcion());
            etAmount.setText(String.format(Locale.US, "%.2f", objetivo.getMontoMeta()));
        }

        new AlertDialog.Builder(this)
                .setView(view)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar", (dialog, which) -> saveGoal(objetivo, etDescription, etAmount))
                .show();
    }

    private void saveGoal(Objetivo objetivo, EditText etDescription, EditText etAmount) {
        String description = etDescription.getText().toString().trim();
        String amountText = etAmount.getText().toString().trim();

        if (description.isEmpty() || amountText.isEmpty()) {
            Toast.makeText(this, "Completa descripcion y monto", Toast.LENGTH_SHORT).show();
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountText);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Ingresa un monto valido", Toast.LENGTH_SHORT).show();
            return;
        }

        if (amount <= 0) {
            Toast.makeText(this, "La meta debe ser mayor a 0", Toast.LENGTH_SHORT).show();
            return;
        }

        if (objetivo == null) {
            objetivoDAO.insert(new Objetivo(userId, description, amount));
        } else {
            objetivo.setDescripcion(description);
            objetivo.setMontoMeta(amount);
            if (objetivo.getMontoActual() > amount) {
                objetivo.setMontoActual(amount);
            }
            objetivoDAO.update(objetivo);
        }

        refreshScreen();
    }
    private void confirmDeleteGoal(Objetivo objetivo) {
        new AlertDialog.Builder(this)
                .setTitle("Eliminar objetivo")
                .setMessage("Quieres eliminar este objetivo financiero?")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Eliminar", (dialog, which) -> {
                    objetivoDAO.delete(objetivo.getId());
                    refreshScreen();
                })
                .show();
    }

    private void showBudgetDialog() {
        showBudgetDialog(null);
    }

    private void showBudgetDialog(Presupuesto presupuesto) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_budget, null);
        Spinner spCategory = view.findViewById(R.id.spBudgetCategory);
        EditText etLimit = view.findViewById(R.id.etBudgetLimit);

        List<Categoria> categories = categoriaDAO.getByUser(userId);
        if (categories.isEmpty()) {
            categoriaDAO.insertDefaults(userId);
            categories = categoriaDAO.getByUser(userId);
        }

        List<String> names = new ArrayList<>();
        for (Categoria category : categories) {
            names.add(category.getEmoji() + " " + category.getNombre());
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.spinner_item, names);
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spCategory.setAdapter(adapter);

        if (presupuesto != null) {
            // La categoría identifica al presupuesto: al editar solo cambia el límite
            spCategory.setSelection(Categoria.indexOfId(categories, presupuesto.getCategoryId()));
            spCategory.setEnabled(false);
            etLimit.setText(String.format(Locale.US, "%.2f", presupuesto.getLimite()));
        }

        List<Categoria> finalCategories = categories;
        new AlertDialog.Builder(this)
                .setView(view)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar", (dialog, which) -> saveBudget(finalCategories, spCategory, etLimit))
                .show();
    }

    private void confirmResetBudget(Presupuesto presupuesto) {
        new AlertDialog.Builder(this)
                .setTitle("Reiniciar limite")
                .setMessage("La categoria se queda visible. Los gastos anteriores no se borran, solo dejan de contar contra este limite.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Reiniciar", (dialog, which) -> {
                    presupuestoDAO.resetSpentBase(presupuesto);
                    refreshScreen();
                })
                .show();
    }
    private void confirmDeleteBudget(Presupuesto presupuesto) {
        new AlertDialog.Builder(this)
                .setTitle("Eliminar limite")
                .setMessage("Quieres eliminar este limite mensual?")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Eliminar", (dialog, which) -> {
                    presupuestoDAO.delete(presupuesto.getId());
                    refreshScreen();
                })
                .show();
    }

    private void saveBudget(List<Categoria> categories, Spinner spCategory, EditText etLimit) {
        if (categories.isEmpty()) {
            Toast.makeText(this, "Primero crea una categoria", Toast.LENGTH_SHORT).show();
            return;
        }

        String limitText = etLimit.getText().toString().trim();
        if (limitText.isEmpty()) {
            Toast.makeText(this, "Ingresa un limite", Toast.LENGTH_SHORT).show();
            return;
        }

        double limit;
        try {
            limit = Double.parseDouble(limitText);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Ingresa un limite valido", Toast.LENGTH_SHORT).show();
            return;
        }

        if (limit < 0) {
            Toast.makeText(this, "El limite no puede ser negativo", Toast.LENGTH_SHORT).show();
            return;
        }

        Categoria category = categories.get(spCategory.getSelectedItemPosition());
        presupuestoDAO.saveOrUpdate(new Presupuesto(userId, category.getId(), limit, currentMonth, currentYear));
        refreshScreen();
    }

    private ProgressBar createProgressBar(int progress, int progressColorRes) {
        ProgressBar progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setProgress(progress);
        progressBar.setProgressTintList(ColorStateList.valueOf(ContextCompat.getColor(this, progressColorRes)));
        progressBar.setProgressBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, R.color.colorPrimary)));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                14
        );
        params.setMargins(0, 4, 0, 0);
        progressBar.setLayoutParams(params);
        return progressBar;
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
        bottomNavigation.setSelectedItemId(R.id.nav_budgets);
        bottomNavigation.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_dashboard) {
                startActivity(new Intent(this, DashboardActivity.class));
                return true;
            } else if (id == R.id.nav_statistics) {
                startActivity(new Intent(this, StatisticsActivity.class));
                return true;
            } else if (id == R.id.nav_budgets) {
                return true;
            } else if (id == R.id.nav_settings) {
                startActivity(new Intent(this, SettingsActivity.class));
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
