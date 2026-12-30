package com.pennytracker.activities;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static androidx.test.espresso.matcher.ViewMatchers.isDescendantOfA;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withSpinnerText;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.junit.Assert.assertEquals;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.pennytracker.R;
import com.pennytracker.database.CategoriaDAO;
import com.pennytracker.database.DatabaseHelper;
import com.pennytracker.database.PresupuestoDAO;
import com.pennytracker.database.UsuarioDAO;
import com.pennytracker.models.Categoria;
import com.pennytracker.models.Presupuesto;
import com.pennytracker.models.Usuario;
import com.pennytracker.utils.SessionManager;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Calendar;
import java.util.List;

/** Creates its own user in the app database and removes it afterwards. */
@RunWith(AndroidJUnit4.class)
public class BudgetsActivityTest {

    private Context context;
    private SessionManager session;
    private PresupuestoDAO presupuestoDAO;
    private int previousUserId;
    private int userId;
    private int month;
    private int year;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        session = new SessionManager(context);
        previousUserId = session.getUserId();
        userId = (int) new UsuarioDAO(context).insert(new Usuario(
                "Ana", "Demo", "budget-test-" + System.nanoTime() + "@example.com", "x", 25));
        session.saveSession(userId);

        Calendar now = Calendar.getInstance();
        month = now.get(Calendar.MONTH) + 1;
        year = now.get(Calendar.YEAR);
        presupuestoDAO = new PresupuestoDAO(context);
    }

    @After
    public void tearDown() {
        session.saveSession(previousUserId);
        SQLiteDatabase db = new DatabaseHelper(context).getWritableDatabase();
        db.delete("users", "id = ?", new String[]{String.valueOf(userId)});
        db.close();
    }

    @Test
    public void editingABudget_loadsAndKeepsItsCategoryAndLimit() {
        CategoriaDAO categoriaDAO = new CategoriaDAO(context);
        categoriaDAO.insertDefaults(userId);
        List<Categoria> categorias = categoriaDAO.getByUser(userId);
        Categoria last = categorias.get(categorias.size() - 1);
        presupuestoDAO.saveOrUpdate(new Presupuesto(userId, last.getId(), 120.5, month, year));

        try (ActivityScenario<BudgetsActivity> ignored = ActivityScenario.launch(BudgetsActivity.class)) {
            onView(allOf(withText("Editar"), isDescendantOfA(withId(R.id.containerPresupuestos))))
                    .perform(scrollTo(), click());

            onView(withId(R.id.spBudgetCategory)).inRoot(isDialog())
                    .check(matches(withSpinnerText(containsString(last.getNombre()))));
            onView(withId(R.id.etBudgetLimit)).inRoot(isDialog())
                    .check(matches(withText("120.50")))
                    .perform(replaceText("200"));
            onView(withText("Guardar")).inRoot(isDialog()).perform(click());
        }

        List<Presupuesto> budgets = presupuestoDAO.getWithSpent(userId, month, year);
        assertEquals(1, budgets.size());
        assertEquals(last.getId(), budgets.get(0).getCategoryId());
        assertEquals(200, budgets.get(0).getLimite(), 0.001);
    }
}
