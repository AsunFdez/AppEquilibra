package asunfdiez.com.equilibra.controllers;

import android.content.Context;
import android.util.Log;

import androidx.lifecycle.LiveData;

import java.time.LocalDate;
import java.util.Calendar;
import java.util.List;
import java.util.function.Consumer;

import asunfdiez.com.equilibra.models.Budget;
import asunfdiez.com.equilibra.models.Expense;
import asunfdiez.com.equilibra.models.UserProfile;
import asunfdiez.com.equilibra.repositories.BudgetRepository;
import asunfdiez.com.equilibra.repositories.ExpenseRepository;
import asunfdiez.com.equilibra.repositories.StreakRepository;
import asunfdiez.com.equilibra.repositories.UserProfileRepository;
import asunfdiez.com.equilibra.utils.Constants;

/**
 * Controlador que orquesta las operaciones relacionadas con el presupuesto del usuario.
 * 
 * <p>Actúa como la capa intermedia que invoca las funciones del repositorio de 
 * presupuestos, aislando la lógica de negocio de la implementación de persistencia 
 * y facilitando la gestión del estado financiero global de la aplicación.</p>
 */
public class BudgetController {
    // Referencia al repositorio de presupuestos para el acceso a datos
    private final BudgetRepository budgetRepository;
    private final ExpenseRepository expenseRepository;
    private final UserProfileRepository userProfileRepository;

    private final StreakRepository streakRepository;

    public BudgetController(Context context) {
        this.budgetRepository = new BudgetRepository(context);
        this.expenseRepository = new ExpenseRepository(context);
        this.userProfileRepository = new UserProfileRepository(context);
        this.streakRepository = new StreakRepository(context);
    }

    /**
     * Persiste o crea un nuevo registro de presupuesto en el sistema.
     * @param budget El objeto presupuesto a guardar.
     */
    public void saveBudget(Budget budget) {
        saveBudget(budget, null);
    }

    public void saveBudget(Budget budget, Consumer<Boolean> onComplete) {
        budgetRepository.saveBudget(budget, saved ->
                completeBudgetChange(saved, onComplete));
    }

    /**
     * Actualiza la información de un presupuesto existente.
     * @param budget El objeto presupuesto con los cambios a aplicar.
     */
    public void updateBudget(Budget budget) {
        updateBudget(budget, null);
    }

    public void updateBudget(Budget budget, Consumer<Boolean> onComplete) {
        budgetRepository.updateBudget(budget, updated ->
                completeBudgetChange(updated, onComplete));
    }

    private void completeBudgetChange(boolean persisted, Consumer<Boolean> onComplete) {
        if (persisted) {
            try {
                UserProfile profile = userProfileRepository.getUserProfileSync();
                if (profile != null) {
                    streakRepository.recalculateCurrentBudgetStreak(profile.getId());
                }
            } catch (Exception e) {
                Log.e("BudgetController", "Error recalculating the budget streak", e);
            }
        }
        if (onComplete != null) {
            onComplete.accept(persisted);
        }
    }

    /**
     * Recupera el presupuesto que está actualmente marcado como activo.
     * @return Observable LiveData con el presupuesto activo.
     */
    public LiveData<Budget> getActiveBudget() {
        return budgetRepository.getActiveBudget();
    }

    /**
     * Actualiza la moneda del presupuesto
     * @param currency Nueva moneda
     * @param budgetId ID del presupuesto a actualizar
     */
    public void updateCurrency(String currency, long budgetId) {
        budgetRepository.updateCurrency(currency, budgetId);
    }

    /**
     * Habilita o deshabilita el presupuesto
     * @param enabled true para habilitar, false para deshabilitar
     * @param budgetId ID del presupuesto a actualizar
     */
    public void setBudgetEnabled(boolean enabled, long budgetId) {
        budgetRepository.setBudgetEnabled(enabled, budgetId);
    }

    /**
     * Evalúa el gasto del día anterior de forma idempotente para actualizar la racha.
     * Los días sin gastos cuentan como días dentro del presupuesto.
     */
    public void checkDailyBudgetStreak() {
        new Thread(() -> {
            try {
                UserProfile profile = userProfileRepository.getUserProfileSync();
                if (profile == null) return;

                Budget budget = budgetRepository.getActiveBudgetSync();
                if (budget == null || budget.getDailyBudget() <= 0) {
                    return; // No hay presupuesto diario configurado
                }

                LocalDate yesterday = LocalDate.now().minusDays(1);
                Calendar yesterdayStart = Calendar.getInstance();
                yesterdayStart.add(Calendar.DAY_OF_YEAR, -1);
                yesterdayStart.set(Calendar.HOUR_OF_DAY, 0);
                yesterdayStart.set(Calendar.MINUTE, 0);
                yesterdayStart.set(Calendar.SECOND, 0);
                yesterdayStart.set(Calendar.MILLISECOND, 0);

                Calendar yesterdayEnd = Calendar.getInstance();
                yesterdayEnd.add(Calendar.DAY_OF_YEAR, -1);
                yesterdayEnd.set(Calendar.HOUR_OF_DAY, 23);
                yesterdayEnd.set(Calendar.MINUTE, 59);
                yesterdayEnd.set(Calendar.SECOND, 59);
                yesterdayEnd.set(Calendar.MILLISECOND, 999);

                List<Expense> yesterdayExpenses =
                        expenseRepository.getExpensesInRange(yesterdayStart.getTimeInMillis(), yesterdayEnd.getTimeInMillis());

                double totalYesterday = 0;
                boolean hasExpenses = false;
                for (Expense expense : yesterdayExpenses) {
                    if (Constants.TYPE_EXPENSE.equals(expense.getType())) {
                        totalYesterday += expense.getAmount();
                        hasExpenses = true;
                    }
                }

                streakRepository.recordBudgetResult(
                        profile.getId(),
                        yesterday,
                        hasExpenses,
                        totalYesterday <= budget.getDailyBudget());

            } catch (Exception e) {
                Log.e("BudgetController", "Error checking daily budget streak", e);
            }
        }).start();
    }

}
