package asunfdiez.com.equilibra.repositories;

import android.content.Context;
import android.util.Log;

import androidx.lifecycle.LiveData;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

import asunfdiez.com.equilibra.controllers.AchievementController;
import asunfdiez.com.equilibra.database.AppDatabase;
import asunfdiez.com.equilibra.database.BudgetDao;
import asunfdiez.com.equilibra.models.Budget;
import asunfdiez.com.equilibra.models.UserProfile;
import asunfdiez.com.equilibra.utils.Constants;

/**
 * Repositorio encargado de la persistencia y gestión de los presupuestos del usuario.
 * 
 * <p>Centraliza las operaciones CRUD sobre la tabla de presupuestos, garantizando 
 * que solo haya un presupuesto activo en el sistema y realizando inicializaciones 
 * automáticas si no se encuentra ninguno configurado.</p>
 */
public class BudgetRepository {

    private static final String TAG = "BudgetRepository";

    private final Context context;
    // DAO para el acceso a la tabla de presupuestos
    private final BudgetDao budgetDao;
    private final AppDatabase database;
    
    // Executor para realizar operaciones de base de datos fuera del hilo principal
    private final ExecutorService executorService;
    
    // Presupuesto actualmente activo observado mediante LiveData
    private final LiveData<Budget> activeBudget;

    // Repositorio de sincronización en la nube
    private final CloudSyncRepository syncRepository;

    /**
     * Constructor
     */
    public BudgetRepository(Context context) {
        this.context = context.getApplicationContext();
        AppDatabase database = AppDatabase.getInstance(context);
        this.database = database;
        this.budgetDao = database.budgetDao();
        this.executorService = Executors.newSingleThreadExecutor();

        // Obtener el presupuesto activo o el último disponible como LiveData
        this.activeBudget = budgetDao.getActiveOrLastBudget();

        this.syncRepository = new CloudSyncRepository(context);
    }

    /**
     * Obtiene el presupuesto activo como LiveData
     * @return Presupuesto activo
     */
    public LiveData<Budget> getActiveBudget() {
        return activeBudget;
    }

    /**
     * Obtiene el presupuesto activo de forma síncrona
     * @return Presupuesto activo o null
     */
    public Budget getActiveBudgetSync() {
        return budgetDao.getActiveOrLastBudgetSync();
    }

    /**
     * Inserta o actualiza un presupuesto
     * @param budget Presupuesto a guardar
     */
    public void saveBudget(Budget budget) {
        saveBudget(budget, null);
    }

    public void saveBudget(Budget budget, Consumer<Boolean> onComplete) {
        executorService.execute(() -> {
            boolean saved = false;
            try {
                budget.setUserId(requireUserProfileId());
                // Desactivar todos los presupuestos anteriores
                budgetDao.deactivateAll();
                budget.setUpdatedAt(System.currentTimeMillis());

                long id = budgetDao.insert(budget);
                saved = id > 0;
                Log.d(TAG, "Budget saved with ID: " + id);
                if (budget.isEnabled()) {
                    new AchievementController(context).unlockAchievement(Constants.ACHIEVEMENT_CREATE_BUDGET);
                }
                syncRepository.scheduleImmediateSync();

            } catch (Exception e) {
                Log.e(TAG, "Error saving budget: " + e.getMessage(), e);
            }
            if (onComplete != null) {
                onComplete.accept(saved);
            }
        });
    }

    /**
     * Actualiza un presupuesto existente
     * @param budget Presupuesto a actualizar
     */
    public void updateBudget(Budget budget) {
        updateBudget(budget, null);
    }

    public void updateBudget(Budget budget, Consumer<Boolean> onComplete) {
        executorService.execute(() -> {
            boolean updated = false;
            try {
                budget.setUserId(requireUserProfileId());
                Budget current = budgetDao.getBudgetById(budget.getId());
                if (current == null) {
                    Log.w(TAG, "Cannot update a budget that does not belong to the current user");
                } else if (isSameBudget(current, budget)) {
                    updated = true;
                } else {
                    budgetDao.deactivateAll();
                    budget.setUpdatedAt(System.currentTimeMillis());
                    budgetDao.update(budget);
                    Log.d(TAG, "Budget updated");
                    if (budget.isEnabled()) {
                        new AchievementController(context).unlockAchievement(Constants.ACHIEVEMENT_CREATE_BUDGET);
                    }
                    syncRepository.scheduleImmediateSync();
                    updated = true;
                }
            } catch (Exception e) {
                Log.e(TAG, "Error updating budget: " + e.getMessage(), e);
            }
            if (onComplete != null) {
                onComplete.accept(updated);
            }
        });
    }

    /**
     * Comprueba si dos presupuestos son idénticos
     * @param b1 Presupuesto 1
     * @param b2 Presupuesto 2
     * @return true si son idénticos, false en caso contrario
     */
    private boolean isSameBudget(Budget b1, Budget b2) {
        return Math.abs(b1.getMonthlyBudget() - b2.getMonthlyBudget()) < 0.01 &&
                Math.abs(b1.getWeeklyBudget() - b2.getWeeklyBudget()) < 0.01 &&
                Math.abs(b1.getDailyBudget() - b2.getDailyBudget()) < 0.01 &&
                b1.isEnabled() == b2.isEnabled() &&
                b1.getUserId() == b2.getUserId() &&
                (b1.getCurrency() != null && b1.getCurrency().equals(b2.getCurrency()));
    }

    private long requireUserProfileId() {
        UserProfile profile = database.userProfileDao().getUserProfileSync();
        if (profile == null) {
            throw new IllegalStateException("Cannot save a budget without a user profile");
        }
        return profile.getId();
    }


    /**
     * Actualiza la moneda del presupuesto
     * @param currency Nueva moneda
     * @param budgetId ID del presupuesto a actualizar
     */
    public void updateCurrency(String currency, long budgetId) {
        executorService.execute(() -> {
            try {
                Budget budget = budgetDao.getBudgetById(budgetId);
                if (budget != null) {
                    budget.setCurrency(currency);
                    budgetDao.update(budget);
                    Log.d(TAG, "Moneda actualizada a : " + currency);
                }
            } catch (Exception e) {
                Log.e(TAG, "Error al actualizar moneda: " + e.getMessage(), e);
            }
        });
    }

    /**
     * Habilita o deshabilita el presupuesto
     * @param enabled true para habilitar, false para deshabilitar
     * @param budgetId ID del presupuesto a actualizar
     */
    public void setBudgetEnabled(boolean enabled, long budgetId) {
        executorService.execute(() -> {
            try {
                // Intentar por ID, si no por el primero que haya
                Budget budget = budgetDao.getBudgetById(budgetId);
                if (budget == null) {
                    budget = budgetDao.getAnyBudgetSync();
                }

                if (budget != null) {
                    Log.d(TAG, "Cambiando estado de budget ID: " + budget.getId() + " a: " + enabled);

                    budget.setEnabled(enabled);
                    budget.setUpdatedAt(System.currentTimeMillis());

                    // Realizamos la actualización
                    int rowsAffected = budgetDao.update(budget);

                    if (rowsAffected > 0) {
                        Log.d(TAG, "Base de datos actualizada con éxito. Filas afectadas: " + rowsAffected);
                        if (enabled) {
                            new AchievementController(context).unlockAchievement(Constants.ACHIEVEMENT_CREATE_BUDGET);
                        }
                    } else {
                        Log.e(TAG, "No se actualizó ninguna fila. ¿El ID es correcto?");
                    }
                } else {
                    Log.e(TAG, "No se encontró ningún presupuesto para actualizar");
                }
            } catch (Exception e) {
                Log.e(TAG, "Error setting budget enabled: " + e.getMessage(), e);
            }
        });
    }
    /**
     * Elimina todos los presupuestos
     */
    public void deleteAllBudgets() {
        executorService.execute(() -> {
            try {
                budgetDao.deleteAll();
                Log.d(TAG, "All budgets deleted");
            } catch (Exception e) {
                Log.e(TAG, "Error deleting budgets: " + e.getMessage(), e);
            }
        });
    }


    /**
     * Cierra el executor service
     */
    public void close() {
        if (executorService != null && !executorService.isShutdown()) {
            executorService.shutdown();
        }
    }
}
