package com.pennytracker.activities;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.BarLineChartBase;
import com.github.mikephil.charting.charts.Chart;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.Description;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.pennytracker.R;
import com.pennytracker.database.CategoriaDAO;
import com.pennytracker.database.TransaccionDAO;
import com.pennytracker.models.Categoria;
import com.pennytracker.models.Transaccion;
import com.pennytracker.utils.SessionManager;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;


public class StatisticsActivity extends AppCompatActivity {

    private SessionManager sessionManager;
    private TransaccionDAO transaccionDAO;
    private CategoriaDAO categoriaDAO;
    private TextView tvStatisticsSummary;
    private LinearLayout containerStatisticsHistory;
    private LinearLayout containerPieLegend;
    private LineChart lineChart;
    private BarChart barChart;
    private PieChart pieChart;
    private int userId;
    private String currentFilter = "mes";
    private Calendar selectedPeriod = Calendar.getInstance();
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_statistics);

        sessionManager = new SessionManager(this);
        if (!sessionManager.isLoggedIn()) {
            goToLogin();
            return;
        }

        userId = sessionManager.getUserId();
        transaccionDAO = new TransaccionDAO(this);
        categoriaDAO = new CategoriaDAO(this);

        tvStatisticsSummary = findViewById(R.id.tvStatisticsSummary);
        containerStatisticsHistory = findViewById(R.id.containerStatisticsHistory);
        lineChart = findViewById(R.id.lineChart);
        barChart = findViewById(R.id.barChart);
        pieChart = findViewById(R.id.pieChart);
        containerPieLegend = findViewById(R.id.containerPieLegend);
        Button btnWeek = findViewById(R.id.btnFilterWeek);
        Button btnMonth = findViewById(R.id.btnFilterMonth);
        Button btnYear = findViewById(R.id.btnFilterYear);
        BottomNavigationView bottomNavigation = findViewById(R.id.bottomNavigation);

        btnWeek.setOnClickListener(v -> showWeekPicker());
        btnMonth.setOnClickListener(v -> showMonthPicker());
        btnYear.setOnClickListener(v -> showYearPicker());

        bottomNavigation.setSelectedItemId(R.id.nav_statistics);
        bottomNavigation.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_dashboard) {
                startActivity(new Intent(this, DashboardActivity.class));
                return true;
            } else if (id == R.id.nav_statistics) {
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

        updateStatistics();
    }

    private void updateFilter(String filter, Calendar period) {
        currentFilter = filter;
        selectedPeriod = (Calendar) period.clone();
        clearTime(selectedPeriod);
        updateStatistics();
    }

    private void showWeekPicker() {
        Calendar calendar = (Calendar) selectedPeriod.clone();
        DatePickerDialog picker = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    Calendar selected = Calendar.getInstance();
                    selected.set(year, month, dayOfMonth);
                    updateFilter("semana", selected);
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );
        picker.show();
    }

    private void showMonthPicker() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_period_month, null);
        NumberPicker monthPicker = view.findViewById(R.id.npMonth);
        NumberPicker yearPicker = view.findViewById(R.id.npYear);
        String[] months = {"Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio", "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"};

        monthPicker.setMinValue(1);
        monthPicker.setMaxValue(12);
        monthPicker.setDisplayedValues(months);
        monthPicker.setValue(selectedPeriod.get(Calendar.MONTH) + 1);

        int currentYear = Calendar.getInstance().get(Calendar.YEAR);
        yearPicker.setMinValue(currentYear - 10);
        yearPicker.setMaxValue(currentYear + 10);
        yearPicker.setValue(selectedPeriod.get(Calendar.YEAR));

        new AlertDialog.Builder(this)
                .setTitle("Seleccionar mes")
                .setView(view)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Aceptar", (dialog, which) -> {
                    Calendar selected = Calendar.getInstance();
                    selected.set(Calendar.YEAR, yearPicker.getValue());
                    selected.set(Calendar.MONTH, monthPicker.getValue() - 1);
                    selected.set(Calendar.DAY_OF_MONTH, 1);
                    updateFilter("mes", selected);
                })
                .show();
    }

    private void showYearPicker() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_period_year, null);
        NumberPicker yearPicker = view.findViewById(R.id.npYear);
        int currentYear = Calendar.getInstance().get(Calendar.YEAR);
        yearPicker.setMinValue(currentYear - 10);
        yearPicker.setMaxValue(currentYear + 10);
        yearPicker.setValue(selectedPeriod.get(Calendar.YEAR));

        new AlertDialog.Builder(this)
                .setTitle("Seleccionar año")
                .setView(view)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Aceptar", (dialog, which) -> {
                    Calendar selected = Calendar.getInstance();
                    selected.set(Calendar.YEAR, yearPicker.getValue());
                    selected.set(Calendar.MONTH, Calendar.DECEMBER);
                    selected.set(Calendar.DAY_OF_MONTH, 31);
                    updateFilter("anio", selected);
                })
                .show();
    }

    private void updateStatistics() {
        List<Transaccion> filtered = getFilteredTransactions();
        double ingresos = 0;
        double gastos = 0;

        for (Transaccion t : filtered) {
            if ("ingreso".equals(t.getTipo())) ingresos += t.getMonto();
            else if ("gasto".equals(t.getTipo())) gastos += t.getMonto();
        }

        double saldo = ingresos - gastos;
        tvStatisticsSummary.setText(String.format(Locale.US,
                "Filtro: %s\nIngresos: $ %.2f\nGastos: $ %.2f\nSaldo: $ %.2f",
                getFilterLabel(), ingresos, gastos, saldo));
        renderHistory(filtered);
        updateCharts(filtered, ingresos, gastos);
    }

    private void renderHistory(List<Transaccion> transacciones) {
        containerStatisticsHistory.removeAllViews();
        if (transacciones.isEmpty()) {
            containerStatisticsHistory.addView(createTextBox(""));
            return;
        }

        for (Transaccion t : transacciones) {
            containerStatisticsHistory.addView(createTransactionBox(t));
        }
    }

    private LinearLayout createTransactionBox(Transaccion t) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundResource(R.drawable.bg_card);
        box.setPadding(18, 18, 18, 18);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 0, 12);
        box.setLayoutParams(params);

        String titleText = "ingreso".equals(t.getTipo())
                ? "Ingreso"
                : (t.getCategoryEmoji() + " " + t.getCategoryName()).trim();
        box.addView(createText(titleText, 17, true));

        String signo = "ingreso".equals(t.getTipo()) ? "+" : "-";
        String description = t.getDescripcion() == null || t.getDescripcion().trim().isEmpty()
                ? "Sin descripcion"
                : t.getDescripcion();
        TextView detail = createText(
                t.getTipo() + " | " + t.getFecha() + "\n" +
                        signo + String.format(Locale.US, "$ %.2f", t.getMonto()) +
                        " | " + description,
                15,
                false);
        detail.setPadding(0, 8, 0, 0);
        box.addView(detail);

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
        if (bold) textView.setTypeface(null, android.graphics.Typeface.BOLD);
        return textView;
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

    private void updateCharts(List<Transaccion> transacciones, double ingresos, double gastos) {
        List<ChartBucket> buckets = buildChartBuckets(transacciones);
        updateLineChart(buckets);
        updateBarChart(buckets);
        updatePieChart(transacciones);
    }

    private void updateLineChart(List<ChartBucket> buckets) {
        if (!hasChartData(buckets)) {
            lineChart.clear();
            lineChart.setNoDataText("Sin datos para grafica de lineas");
            lineChart.setNoDataTextColor(Color.WHITE);
            lineChart.invalidate();
            return;
        }

        List<Entry> balanceEntries = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (int i = 0; i < buckets.size(); i++) {
            ChartBucket bucket = buckets.get(i);
            balanceEntries.add(new Entry(i, (float) (bucket.income - bucket.expense)));
            labels.add(bucket.label);
        }

        LineDataSet balanceSet = new LineDataSet(balanceEntries, "Total neto");
        balanceSet.setColor(Color.WHITE);
        balanceSet.setCircleColor(Color.WHITE);
        balanceSet.setValueTextColor(Color.WHITE);
        balanceSet.setLineWidth(2f);
        balanceSet.setCircleRadius(4f);

        LineData data = new LineData(balanceSet);
        data.setValueTextColor(Color.WHITE);
        data.setValueTextSize(9f);
        lineChart.setData(data);
        configureChart(lineChart, "Diagrama de lineas");
        configureXAxis(lineChart, labels);
        lineChart.invalidate();
    }
    private void updateBarChart(List<ChartBucket> buckets) {
        if (!hasChartData(buckets)) {
            barChart.clear();
            barChart.setNoDataText("Sin datos para grafica de barras");
            barChart.setNoDataTextColor(Color.WHITE);
            barChart.invalidate();
            return;
        }

        List<BarEntry> incomeEntries = new ArrayList<>();
        List<BarEntry> expenseEntries = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (int i = 0; i < buckets.size(); i++) {
            ChartBucket bucket = buckets.get(i);
            incomeEntries.add(new BarEntry(i - 0.18f, (float) bucket.income));
            expenseEntries.add(new BarEntry(i + 0.18f, (float) bucket.expense));
            labels.add(bucket.label);
        }

        BarDataSet incomeSet = new BarDataSet(incomeEntries, "Ingresos");
        incomeSet.setColor(Color.rgb(34, 197, 94));
        incomeSet.setValueTextColor(Color.WHITE);

        BarDataSet expenseSet = new BarDataSet(expenseEntries, "Gastos");
        expenseSet.setColor(Color.rgb(231, 76, 60));
        expenseSet.setValueTextColor(Color.WHITE);

        BarData data = new BarData(incomeSet, expenseSet);
        data.setBarWidth(0.3f);
        data.setValueTextColor(Color.WHITE);
        data.setValueTextSize(9f);
        barChart.setData(data);
        configureChart(barChart, "Diagrama de barras");
        configureXAxis(barChart, labels);
        barChart.invalidate();
    }

    private List<ChartBucket> buildChartBuckets(List<Transaccion> transacciones) {
        List<ChartBucket> buckets = new ArrayList<>();
        Calendar base = (Calendar) selectedPeriod.clone();
        clearTime(base);

        if ("anio".equals(currentFilter)) {
            Calendar now = Calendar.getInstance();
            Calendar start = Calendar.getInstance();
            start.clear();
            start.set(Calendar.YEAR, base.get(Calendar.YEAR));
            int endMonth = base.get(Calendar.YEAR) == now.get(Calendar.YEAR)
                    ? now.get(Calendar.MONTH)
                    : Calendar.DECEMBER;
            start.set(Calendar.MONTH, endMonth);
            start.set(Calendar.DAY_OF_MONTH, 1);
            clearTime(start);
            start.add(Calendar.MONTH, -5);

            for (int i = 0; i < 6; i++) {
                Calendar bucketStart = (Calendar) start.clone();
                bucketStart.add(Calendar.MONTH, i);
                Calendar bucketEnd = (Calendar) bucketStart.clone();
                bucketEnd.add(Calendar.MONTH, 1);
                buckets.add(new ChartBucket(monthLabel(bucketStart), bucketStart, bucketEnd));
            }
        } else if ("semana".equals(currentFilter)) {
            Calendar start = (Calendar) base.clone();
            start.setFirstDayOfWeek(Calendar.MONDAY);
            start.setFirstDayOfWeek(Calendar.MONDAY);
            start.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
            clearTime(start);
            for (int i = 0; i < 7; i++) {
                Calendar bucketStart = (Calendar) start.clone();
                bucketStart.add(Calendar.DAY_OF_MONTH, i);
                Calendar bucketEnd = (Calendar) bucketStart.clone();
                bucketEnd.add(Calendar.DAY_OF_MONTH, 1);
                buckets.add(new ChartBucket(dayLabel(bucketStart), bucketStart, bucketEnd));
            }
        } else {
            Calendar start = (Calendar) base.clone();
            start.set(Calendar.DAY_OF_MONTH, 1);
            clearTime(start);
            Calendar endOfMonth = (Calendar) start.clone();
            endOfMonth.add(Calendar.MONTH, 1);
            int week = 1;
            while (start.before(endOfMonth)) {
                Calendar bucketStart = (Calendar) start.clone();
                Calendar bucketEnd = (Calendar) bucketStart.clone();
                bucketEnd.add(Calendar.DAY_OF_MONTH, 7);
                if (bucketEnd.after(endOfMonth)) {
                    bucketEnd = (Calendar) endOfMonth.clone();
                }
                buckets.add(new ChartBucket("Sem " + week, bucketStart, bucketEnd));
                start = bucketEnd;
                week++;
            }
        }

        for (Transaccion t : transacciones) {
            try {
                Date date = dateFormat.parse(t.getFecha());
                if (date == null) continue;
                for (ChartBucket bucket : buckets) {
                    if (bucket.contains(date)) {
                        if ("ingreso".equals(t.getTipo())) {
                            bucket.income += t.getMonto();
                        } else if ("gasto".equals(t.getTipo())) {
                            bucket.expense += t.getMonto();
                        }
                        break;
                    }
                }
            } catch (ParseException ignored) {
            }
        }

        return buckets;
    }
    private boolean hasChartData(List<ChartBucket> buckets) {
        for (ChartBucket bucket : buckets) {
            if (bucket.income > 0 || bucket.expense > 0) {
                return true;
            }
        }
        return false;
    }

    private void configureXAxis(BarLineChartBase<?> chart, List<String> labels) {
        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setLabelCount(labels.size(), false);
        xAxis.setAxisMinimum(-0.5f);
        xAxis.setAxisMaximum(labels.size() - 0.5f);
        xAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                int index = Math.round(value);
                if (index >= 0 && index < labels.size()) {
                    return labels.get(index);
                }
                return "";
            }
        });
    }

    private void clearTime(Calendar calendar) {
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
    }

    private String monthLabel(Calendar calendar) {
        String[] labels = {"Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"};
        return labels[calendar.get(Calendar.MONTH)];
    }

    private String dayLabel(Calendar calendar) {
        String[] labels = {"Dom", "Lun", "Mar", "Mie", "Jue", "Vie", "Sab"};
        return labels[calendar.get(Calendar.DAY_OF_WEEK) - 1];
    }

    private static class ChartBucket {
        final String label;
        final Date start;
        final Date end;
        double income;
        double expense;

        ChartBucket(String label, Calendar start, Calendar end) {
            this.label = label;
            this.start = start.getTime();
            this.end = end.getTime();
        }

        boolean contains(Date date) {
            return !date.before(start) && date.before(end);
        }
    }
    private void updatePieChart(List<Transaccion> transacciones) {
        Map<String, Double> expensesByCategory = new LinkedHashMap<>();
        for (Transaccion t : transacciones) {
            if (!"gasto".equals(t.getTipo())) continue;
            String category = t.getCategoryName();
            Double current = expensesByCategory.get(category);
            expensesByCategory.put(category, current == null ? t.getMonto() : current + t.getMonto());
        }
        if (expensesByCategory.isEmpty()) {
            pieChart.clear();
            containerPieLegend.removeAllViews();
            pieChart.setNoDataText("Sin gastos para grafica de dona");
            pieChart.setNoDataTextColor(Color.WHITE);
            pieChart.invalidate();
            return;
        }
        List<PieEntry> entries = new ArrayList<>();
        for (Map.Entry<String, Double> entry : expensesByCategory.entrySet()) {
            entries.add(new PieEntry(entry.getValue().floatValue(), entry.getKey()));
        }
        PieDataSet dataSet = new PieDataSet(entries, "Gastos por categoria");
        int[] pieColors = getPieColors();
        dataSet.setColors(pieColors);
        dataSet.setSliceSpace(2f);
        dataSet.setValueTextColor(Color.WHITE);
        dataSet.setValueTextSize(10f);
        dataSet.setYValuePosition(PieDataSet.ValuePosition.OUTSIDE_SLICE);
        dataSet.setXValuePosition(PieDataSet.ValuePosition.OUTSIDE_SLICE);
        dataSet.setValueLineColor(Color.WHITE);
        dataSet.setValueLineWidth(1f);
        dataSet.setValueLinePart1OffsetPercentage(95f);
        dataSet.setValueLinePart1Length(0.65f);
        dataSet.setValueLinePart2Length(0.55f);

        dataSet.setValueLineVariableLength(true);

        PieData data = new PieData(dataSet);
        data.setValueTextColor(Color.WHITE);
        data.setValueTextSize(9f);

        pieChart.setUsePercentValues(false);
        pieChart.setDrawEntryLabels(true);
        pieChart.setEntryLabelColor(Color.WHITE);
        pieChart.setEntryLabelTextSize(9f);
        pieChart.setDrawHoleEnabled(true);
        pieChart.setHoleRadius(42f);
        pieChart.setTransparentCircleRadius(48f);
        pieChart.setExtraOffsets(42f, 28f, 42f, 28f);
        pieChart.setData(data);
        configureChart(pieChart, "Diagrama de dona");
        pieChart.getLegend().setEnabled(false);
        renderPieLegend(expensesByCategory, pieColors);
        pieChart.invalidate();
    }
    private int[] getPieColors() {
        return new int[] {
                Color.rgb(52, 73, 94),
                Color.rgb(46, 204, 113),
                Color.rgb(231, 76, 60),
                Color.rgb(245, 158, 11),
                Color.rgb(34, 211, 238),
                Color.WHITE
        };
    }

    private void renderPieLegend(Map<String, Double> expensesByCategory, int[] colors) {
        containerPieLegend.removeAllViews();
        int index = 0;
        for (Map.Entry<String, Double> entry : expensesByCategory.entrySet()) {
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.HORIZONTAL);
            item.setGravity(android.view.Gravity.CENTER_VERTICAL);
            item.setPadding(0, 0, 18, 0);

            TextView colorDot = new TextView(this);
            colorDot.setText("■");
            colorDot.setTextSize(14);
            colorDot.setTextColor(colors[index % colors.length]);
            item.addView(colorDot);

            TextView label = createText(
                    String.format(Locale.US, " %s: $ %.2f", entry.getKey(), entry.getValue()),
                    11,
                    false
            );
            label.setSingleLine(true);
            item.addView(label);

            containerPieLegend.addView(item);
            index++;
        }
    }
    private void configureChart(Chart<?> chart, String title) {
        Description description = new Description();
        description.setText(title);
        description.setTextColor(Color.WHITE);
        chart.setDescription(description);
        chart.getLegend().setTextColor(Color.WHITE);
        chart.getLegend().setTextSize(10f);
        chart.setNoDataTextColor(Color.WHITE);

        if (chart instanceof BarLineChartBase) {
            BarLineChartBase<?> barLineChart = (BarLineChartBase<?>) chart;
            XAxis xAxis = barLineChart.getXAxis();
            xAxis.setTextColor(Color.WHITE);
            xAxis.setGridColor(Color.rgb(52, 73, 94));
            xAxis.setAxisLineColor(Color.WHITE);

            YAxis leftAxis = barLineChart.getAxisLeft();
            leftAxis.setTextColor(Color.WHITE);
            leftAxis.setGridColor(Color.rgb(52, 73, 94));
            leftAxis.setAxisLineColor(Color.WHITE);

            YAxis rightAxis = barLineChart.getAxisRight();
            rightAxis.setTextColor(Color.WHITE);
            rightAxis.setGridColor(Color.rgb(52, 73, 94));
            rightAxis.setAxisLineColor(Color.WHITE);
        }
    }

    private List<Transaccion> getFilteredTransactions() {
        List<Transaccion> all = transaccionDAO.getAll(userId);
        List<Transaccion> filtered = new ArrayList<>();
        Calendar base = (Calendar) selectedPeriod.clone();
        for (Transaccion t : all) {
            try {
                Date date = dateFormat.parse(t.getFecha());
                if (date != null && matchesFilter(date, base)) filtered.add(t);
            } catch (ParseException ignored) {}
        }
        return filtered;
    }

    private boolean matchesFilter(Date date, Calendar base) {
        Calendar transactionDate = Calendar.getInstance();
        transactionDate.setTime(date);
        if ("semana".equals(currentFilter)) {
            Calendar selectedWeek = (Calendar) base.clone();
            selectedWeek.setFirstDayOfWeek(Calendar.MONDAY);
            transactionDate.setFirstDayOfWeek(Calendar.MONDAY);
            return transactionDate.get(Calendar.YEAR) == selectedWeek.get(Calendar.YEAR)
                    && transactionDate.get(Calendar.WEEK_OF_YEAR) == selectedWeek.get(Calendar.WEEK_OF_YEAR);
        }
        if ("anio".equals(currentFilter)) return transactionDate.get(Calendar.YEAR) == base.get(Calendar.YEAR);
        return transactionDate.get(Calendar.YEAR) == base.get(Calendar.YEAR)
                && transactionDate.get(Calendar.MONTH) == base.get(Calendar.MONTH);
    }
    private String getSelectedPeriodLabel() {
        if ("semana".equals(currentFilter)) {
            Calendar start = (Calendar) selectedPeriod.clone();
            clearTime(start);
            start.setFirstDayOfWeek(Calendar.MONDAY);
            start.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
            Calendar end = (Calendar) start.clone();
            end.add(Calendar.DAY_OF_MONTH, 6);
            return String.format(Locale.US, "%04d-%02d-%02d a %04d-%02d-%02d",
                    start.get(Calendar.YEAR), start.get(Calendar.MONTH) + 1, start.get(Calendar.DAY_OF_MONTH),
                    end.get(Calendar.YEAR), end.get(Calendar.MONTH) + 1, end.get(Calendar.DAY_OF_MONTH));
        }
        if ("anio".equals(currentFilter)) {
            return String.valueOf(selectedPeriod.get(Calendar.YEAR));
        }
        return monthLabel(selectedPeriod) + " " + selectedPeriod.get(Calendar.YEAR);
    }
    private String getFilterLabel() {
        if ("semana".equals(currentFilter)) return "Semana";
        if ("anio".equals(currentFilter)) return "Año";
        return "Mes";
    }

    private void goToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }
}