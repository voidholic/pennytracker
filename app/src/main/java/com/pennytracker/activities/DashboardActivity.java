package com.pennytracker.activities;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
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
import com.pennytracker.database.PresupuestoDAO;
import com.pennytracker.database.TransaccionDAO;
import com.pennytracker.models.Categoria;
import com.pennytracker.models.Presupuesto;
import com.pennytracker.models.Transaccion;
import com.pennytracker.utils.SessionManager;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DashboardActivity extends AppCompatActivity {

    private SessionManager sessionManager;
    private TransaccionDAO transaccionDAO;
    private CategoriaDAO categoriaDAO;
    private PresupuestoDAO presupuestoDAO;
    private TextView tvSaldo;
    private TextView tvResumen;
    private TextView tvRecentCount;
    private LinearLayout containerRecentTransactions;
    private int userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        sessionManager = new SessionManager(this);
        if (!sessionManager.isLoggedIn()) {
            goToLogin();
            return;
        }

        userId = sessionManager.getUserId();
        transaccionDAO = new TransaccionDAO(this);
        categoriaDAO = new CategoriaDAO(this);
        presupuestoDAO = new PresupuestoDAO(this);

        tvSaldo = findViewById(R.id.tvSaldo);
        tvResumen = findViewById(R.id.tvResumen);
        tvRecentCount = findViewById(R.id.tvRecentCount);
        containerRecentTransactions = findViewById(R.id.containerRecentTransactions);
        Button btnIngreso = findViewById(R.id.btnRegistrarIngreso);
        Button btnGasto = findViewById(R.id.btnRegistrarGasto);
        BottomNavigationView bottomNavigation = findViewById(R.id.bottomNavigation);

        btnIngreso.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, R.color.colorIncome)));
        btnGasto.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, R.color.colorExpense)));
        btnIngreso.setTextColor(ContextCompat.getColor(this, R.color.colorText));
        btnGasto.setTextColor(ContextCompat.getColor(this, R.color.colorText));

        btnIngreso.setOnClickListener(v -> showTransactionDialog("ingreso", null));
        btnGasto.setOnClickListener(v -> showTransactionDialog("gasto", null));
        bottomNavigation.setSelectedItemId(R.id.nav_dashboard);
        bottomNavigation.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_dashboard) {
                return true;
            } else if (id == R.id.nav_statistics) {
                startActivity(new Intent(this, StatisticsActivity.class));
                return true;
            } else if (id == R.id.nav_budgets) {
                startActivity(new Intent(this, BudgetsActivity.class));
                return true;
            } else if (id == R.id.nav_settings) {
                startActivity(new Intent(this, SettingsActivity.class));
                return true;
            }
            return false;
        });

        updateDashboard();
    }

    private void updateDashboard() {
        double ingresos = transaccionDAO.getTotalIngresos(userId);
        double gastos = transaccionDAO.getTotalGastos(userId);
        double saldo = ingresos - gastos;

        tvSaldo.setText(String.format(Locale.US, "$ %.2f", saldo));
        tvResumen.setText(String.format(Locale.US, "Ingresos: $ %.2f\nGastos: $ %.2f", ingresos, gastos));
        renderRecentTransactions();
    }

    private void renderRecentTransactions() {
        containerRecentTransactions.removeAllViews();
        List<Transaccion> transacciones = transaccionDAO.getRecent(userId);
        tvRecentCount.setText(String.format(Locale.US, "Mostrando %d de 10", transacciones.size()));

        if (transacciones.isEmpty()) {
            containerRecentTransactions.addView(createTextBox("Sin transacciones recientes"));
            return;
        }

        for (Transaccion t : transacciones) {
            containerRecentTransactions.addView(createTransactionBox(t));
        }
    }

    private LinearLayout createTransactionBox(Transaccion t) {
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

        String type = "ingreso".equals(t.getTipo()) ? "Ingreso" : "Gasto";
        String titleText = "ingreso".equals(t.getTipo())
                ? "Ingreso"
                : (t.getCategoryEmoji() + " " + t.getCategoryName()).trim();
        TextView title = createText(titleText, 17, true);
        box.addView(title);

        String description = t.getDescripcion() == null || t.getDescripcion().trim().isEmpty()
                ? "Sin descripcion"
                : t.getDescripcion();
        String amountPrefix = "ingreso".equals(t.getTipo()) ? "+" : "-";

        TextView detail = createText(
                type + " | " + t.getFecha() + "\n" +
                        amountPrefix + String.format(Locale.US, "$ %.2f", t.getMonto()) +
                        " | " + description,
                15,
                false
        );
        detail.setPadding(0, 8, 0, 0);
        box.addView(detail);

        Button edit = new Button(this);
        edit.setText("Editar");
        edit.setOnClickListener(v -> showTransactionDialog(t.getTipo(), t));
        box.addView(edit);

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

    private void showTransactionDialog(String tipo, Transaccion existing) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_transaction, null);
        TextView tvDialogTitle = view.findViewById(R.id.tvDialogTitle);
        TextView tvCategoryLabel = view.findViewById(R.id.tvCategoryLabel);
        Spinner spCategoria = view.findViewById(R.id.spCategoria);
        EditText etMonto = view.findViewById(R.id.etMonto);
        EditText etDescripcion = view.findViewById(R.id.etDescripcion);
        EditText etFecha = view.findViewById(R.id.etFecha);
        setupDatePicker(etFecha);

        boolean isIngreso = "ingreso".equals(tipo);
        boolean isEdit = existing != null;
        boolean isFundMovement = isEdit && existing.getGoalId() > 0;
        tvDialogTitle.setText(isFundMovement ? "Editar fondo" : ((isEdit ? "Editar " : "Registrar ") + (isIngreso ? "ingreso" : "gasto")));

        if (isEdit) {
            etMonto.setText(String.format(Locale.US, "%.2f", existing.getMonto()));
            etDescripcion.setText(existing.getDescripcion());
            etFecha.setText(existing.getFecha());
        } else {
            etFecha.setText(new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()));
        }

        List<Categoria> categorias = new ArrayList<>();
        if (isIngreso || isFundMovement) {
            tvCategoryLabel.setVisibility(View.GONE);
            spCategoria.setVisibility(View.GONE);
        } else {
            categorias = categoriaDAO.getByUser(userId);
            if (categorias.isEmpty()) {
                categoriaDAO.insertDefaults(userId);
                categorias = categoriaDAO.getByUser(userId);
            }

            List<String> nombres = new ArrayList<>();
            for (Categoria categoria : categorias) {
                nombres.add(categoria.getEmoji() + " " + categoria.getNombre());
            }

            ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.spinner_item, nombres);
            adapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
            spCategoria.setAdapter(adapter);

            if (isEdit) {
                for (int i = 0; i < categorias.size(); i++) {
                    if (categorias.get(i).getId() == existing.getCategoryId()) {
                        spCategoria.setSelection(i);
                        break;
                    }
                }
            }
        }

        List<Categoria> finalCategorias = categorias;
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(view)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar", null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    if (saveTransaction(tipo, existing, finalCategorias, spCategoria, etMonto, etDescripcion, etFecha, dialog::dismiss)) {
                        dialog.dismiss();
                    }
                }));

        dialog.show();
    }

    private void setupDatePicker(EditText etFecha) {
        etFecha.setFocusable(false);
        etFecha.setCursorVisible(false);
        etFecha.setOnClickListener(v -> showDatePicker(etFecha));
    }

    private void showDatePicker(EditText etFecha) {
        Calendar calendar = Calendar.getInstance();
        String currentText = etFecha.getText().toString().trim();
        if (!currentText.isEmpty()) {
            try {
                Date currentDate = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(currentText);
                if (currentDate != null) {
                    calendar.setTime(currentDate);
                }
            } catch (ParseException ignored) {
            }
        }

        DatePickerDialog picker = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> etFecha.setText(String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth)),
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );
        picker.show();
    }
    private boolean saveTransaction(
            String tipo,
            Transaccion existing,
            List<Categoria> categorias,
            Spinner spCategoria,
            EditText etMonto,
            EditText etDescripcion,
            EditText etFecha,
            Runnable onSaved
    ) {
        boolean isIngreso = "ingreso".equals(tipo);
        boolean isFundMovement = existing != null && existing.getGoalId() > 0;
        if (!isIngreso && !isFundMovement && categorias.isEmpty()) {
            Toast.makeText(this, "Primero crea una categoria", Toast.LENGTH_SHORT).show();
            return false;
        }

        String montoText = etMonto.getText().toString().trim();
        String descripcion = etDescripcion.getText().toString().trim();
        String fecha = etFecha.getText().toString().trim();

        if (montoText.isEmpty() || fecha.isEmpty()) {
            Toast.makeText(this, "Completa monto y fecha", Toast.LENGTH_SHORT).show();
            return false;
        }

        if (!isValidDate(fecha)) {
            Toast.makeText(this, "Usa fecha con formato yyyy-MM-dd", Toast.LENGTH_SHORT).show();
            return false;
        }

        double monto;
        try {
            monto = Double.parseDouble(montoText);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Ingresa un monto valido", Toast.LENGTH_SHORT).show();
            return false;
        }

        if (monto <= 0) {
            Toast.makeText(this, "El monto debe ser mayor a 0", Toast.LENGTH_SHORT).show();
            return false;
        }

        int categoryId = 0;
        if (!isIngreso && !isFundMovement) {
            Categoria categoria = categorias.get(spCategoria.getSelectedItemPosition());
            categoryId = categoria.getId();
        }

        Transaccion transaccion = new Transaccion();
        if (existing != null) {
            transaccion.setId(existing.getId());
            transaccion.setGoalId(existing.getGoalId());
        }
        transaccion.setUserId(userId);
        transaccion.setCategoryId(categoryId);
        transaccion.setTipo(tipo);
        transaccion.setMonto(monto);
        transaccion.setDescripcion(descripcion);
        transaccion.setFecha(fecha);

        String budgetWarning = getBudgetWarningMessage(transaccion, existing);
        if (budgetWarning != null) {
            new AlertDialog.Builder(this)
                    .setTitle("Limite de categoria")
                    .setMessage(budgetWarning)
                    .setNegativeButton("Cancelar", null)
                    .setPositiveButton("Continuar", (warningDialog, which) -> {
                        if (persistTransaction(transaccion, existing)) {
                            onSaved.run();
                        }
                    })
                    .show();
            return false;
        }

        return persistTransaction(transaccion, existing);
    }

    private boolean persistTransaction(Transaccion transaccion, Transaccion existing) {
        if (existing == null) {
            long result = transaccionDAO.insert(transaccion);
            if (result == -1) {
                Toast.makeText(this, "No se pudo guardar", Toast.LENGTH_SHORT).show();
                return false;
            }
        } else {
            transaccionDAO.update(transaccion);
        }

        Toast.makeText(this, existing == null ? "Transaccion guardada" : "Transaccion actualizada", Toast.LENGTH_SHORT).show();
        updateDashboard();
        return true;
    }

    private String getBudgetWarningMessage(Transaccion transaccion, Transaccion existing) {
        if (!"gasto".equals(transaccion.getTipo()) || transaccion.getCategoryId() <= 0 || transaccion.getGoalId() > 0) {
            return null;
        }

        int[] period = getMonthYear(transaccion.getFecha());
        if (period == null) {
            return null;
        }

        Presupuesto presupuesto = presupuestoDAO.getForCategoryPeriod(userId, transaccion.getCategoryId(), period[0], period[1]);
        if (presupuesto == null) {
            return null;
        }

        double projectedSpent = presupuesto.getGastado() + transaccion.getMonto();
        if (existing != null && "gasto".equals(existing.getTipo()) && existing.getCategoryId() == transaccion.getCategoryId()) {
            int[] existingPeriod = getMonthYear(existing.getFecha());
            if (existingPeriod != null && existingPeriod[0] == period[0] && existingPeriod[1] == period[1]) {
                projectedSpent -= existing.getMonto();
            }
        }

        double exceeded = Math.max(projectedSpent - presupuesto.getLimite(), 0);
        if (presupuesto.getLimite() <= 0 || exceeded > 0) {
            return String.format(
                    Locale.US,
                    "Este gasto deja la categoria con $ %.2f gastados y el limite es $ %.2f.\nValor sobrepasado: $ %.2f\n\nQuieres continuar?",
                    projectedSpent,
                    presupuesto.getLimite(),
                    exceeded
            );
        }
        return null;
    }

    private int[] getMonthYear(String fecha) {
        try {
            Date date = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(fecha);
            if (date == null) {
                return null;
            }
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(date);
            return new int[]{calendar.get(Calendar.MONTH) + 1, calendar.get(Calendar.YEAR)};
        } catch (ParseException e) {
            return null;
        }
    }

    private boolean isValidDate(String fecha) {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        format.setLenient(false);
        try {
            format.parse(fecha);
            return true;
        } catch (ParseException e) {
            return false;
        }
    }

    private void goToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }
}