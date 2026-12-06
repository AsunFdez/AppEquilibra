package asunfdiez.com.equilibra.repositories;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import asunfdiez.com.equilibra.database.AppDatabase;
import asunfdiez.com.equilibra.database.StreakDao;
import asunfdiez.com.equilibra.models.Budget;
import asunfdiez.com.equilibra.models.Expense;
import asunfdiez.com.equilibra.models.Streak;
import asunfdiez.com.equilibra.utils.Constants;

/**
 * Repositorio dedicado a la gestión y persistencia de las rachas de uso del usuario.
 *
 * <p>Se encarga de abstraer las operaciones de acceso a datos para las rachas,
 * permitiendo consultar y persistir el historial semanal en la base de datos local.</p>
 */
public class StreakRepository {

    private final AppDatabase database;
    // DAO para la gestión de las rachas en la base de datos Room
    private final StreakDao streakDAO;

    // Executor para realizar operaciones de actualización en segundo plano
    private final ExecutorService executorService;

    /**
     * Constructor que inicializa el repositorio de rachas.
     */
    public StreakRepository(@NonNull Context context) {
        this(AppDatabase.getInstance(context));
    }

    StreakRepository(@NonNull AppDatabase database) {
        this.database = database;
        this.streakDAO = database.streakDao();
        this.executorService = Executors.newSingleThreadExecutor();
    }

    /**
     * Recupera una racha específica filtrada por su tipo como un observable LiveData.
     * @param userId ID del usuario
     * @param type Tipo de racha (TYPE_RECORDING, TYPE_BUDGET)
     * @return LiveData con la racha
     */
    public LiveData<Streak> getStreakByType(long userId, String type) {
        return streakDAO.getStreakByTypeAndPeriod(
                userId, type, Streak.getPeriodStartDate(LocalDate.now()));
    }

    /**
     * Obtener racha por tipo (sincrónico)
     * Usar en background threads
     * @param userId ID del usuario
     * @param type Tipo de racha
     * @return Streak o null
     */
    public Streak getStreakByTypeSync(long userId, String type) {
        return streakDAO.getStreakByTypeAndPeriodSync(
                userId, type, Streak.getPeriodStartDate(LocalDate.now()));
    }

    public Streak getStreakByTypeAndPeriodSync(
            long userId, String type, @NonNull String periodStartDate) {
        return streakDAO.getStreakByTypeAndPeriodSync(userId, type, periodStartDate);
    }

    /**
     * Insertar nueva racha
     * @param streak Racha a insertar
     * @return ID de la racha
     */
    public long insertStreak(@NonNull Streak streak) {
        return streakDAO.insertStreak(streak);
    }

    /**
     * Registra una actividad y crea la racha de registro si aún no existe.
     */
    public Streak recordExpenseActivity(long userId) {
        return recordExpenseActivity(userId, LocalDate.now());
    }

    public Streak recordExpenseActivity(long userId, @NonNull LocalDate activityDate) {
        return recordActivityStreak(userId, Streak.TYPE_RECORDING, activityDate);
    }

    public void decrementExpenseActivity(long userId, @NonNull LocalDate activityDate) {
        String periodStartDate = Streak.getPeriodStartDate(activityDate);
        database.runInTransaction(() -> {
            Streak streak = streakDAO.getStreakByTypeAndPeriodSync(
                    userId, Streak.TYPE_RECORDING, periodStartDate);
            if (streak != null) {
                streak.decrementProgress();
                streakDAO.updateStreak(streak);
            }
        });
    }

    /**
     * Registra un día dentro del presupuesto, incluyendo los días sin gastos.
     */
    public Streak recordBudgetActivity(long userId) {
        return recordBudgetActivity(userId, LocalDate.now());
    }

    public Streak recordBudgetActivity(long userId, @NonNull LocalDate activityDate) {
        return recordBudgetResult(userId, activityDate, true, true);
    }

    public Streak recordBudgetResult(
            long userId,
            @NonNull LocalDate activityDate,
            boolean hasExpenses,
            boolean withinBudget) {
        Streak[] updatedStreak = new Streak[1];
        database.runInTransaction(() -> {
            updatedStreak[0] = recordBudgetResultInternal(userId, activityDate, hasExpenses, withinBudget);
        });
        return updatedStreak[0];
    }

    private Streak recordBudgetResultInternal(
            long userId,
            @NonNull LocalDate activityDate,
            boolean hasExpenses,
            boolean withinBudget) {
        String periodStartDate = Streak.getPeriodStartDate(activityDate);
        String currentPeriodStartDate = Streak.getPeriodStartDate(LocalDate.now());

        streakDAO.archiveExpiredPeriods(userId, currentPeriodStartDate);
        Streak streak = streakDAO.getStreakByTypeAndPeriodSync(
                userId, Streak.TYPE_BUDGET, periodStartDate);
        if (streak == null) {
            streak = createStreak(userId, Streak.TYPE_BUDGET, periodStartDate,
                    currentPeriodStartDate.equals(periodStartDate));
        }

        if (!hasExpenses || withinBudget) {
            streak.recordQualifyingBudgetDay(activityDate);
        } else {
            streak.breakBudgetSequence();
        }
        streak.setActive(currentPeriodStartDate.equals(periodStartDate));
        persistStreak(streak);
        return streak;
    }

    /**
     * Recalcula la racha de presupuesto para la semana actual desde el lunes hasta hoy,
     * teniendo en cuenta la adición, edición o borrado de gastos con fechas pasadas.
     */
    public void recalculateCurrentBudgetStreak(long userId) {
        LocalDate monday = LocalDate.now().with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY));
        LocalDate today = LocalDate.now();

        database.runInTransaction(() -> {
            String periodStartDate = Streak.getPeriodStartDate(today);
            Streak existing = streakDAO.getStreakByTypeAndPeriodSync(userId, Streak.TYPE_BUDGET, periodStartDate);
            if (existing != null) {
                streakDAO.deleteStreak(existing);
            }

            Budget budget = database.budgetDao().getActiveBudgetSync();
            if (budget == null || budget.getDailyBudget() <= 0) {
                return;
            }

            LocalDate cursor = monday;
            while (!cursor.isAfter(today)) {
                long dayStart = cursor.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
                long dayEnd = cursor.atTime(23, 59, 59, 999_000_000).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();

                List<Expense> dayExpenses = database.expenseDao().getExpensesInRange(dayStart, dayEnd);
                double dayTotal = 0;
                boolean hasExpenses = false;
                if (dayExpenses != null) {
                    for (Expense e : dayExpenses) {
                        if (Constants.TYPE_EXPENSE.equals(e.getType())) {
                            dayTotal += e.getAmount();
                            hasExpenses = true;
                        }
                    }
                }

                boolean withinBudget = (dayTotal <= budget.getDailyBudget());
                recordBudgetResultInternal(userId, cursor, hasExpenses, withinBudget);

                cursor = cursor.plusDays(1);
            }
        });
    }

    private Streak recordActivityStreak(
            long userId, String type, @NonNull LocalDate activityDate) {
        Streak[] updatedStreak = new Streak[1];
        String periodStartDate = Streak.getPeriodStartDate(activityDate);
        String currentPeriodStartDate = Streak.getPeriodStartDate(LocalDate.now());
        database.runInTransaction(() -> {
            streakDAO.archiveExpiredPeriods(userId, currentPeriodStartDate);
            Streak streak = streakDAO.getStreakByTypeAndPeriodSync(
                    userId, type, periodStartDate);
            if (streak == null) {
                streak = createStreak(
                        userId, type, periodStartDate,
                        currentPeriodStartDate.equals(periodStartDate));
            }

            streak.incrementProgress(activityDate);
            streak.setActive(currentPeriodStartDate.equals(periodStartDate));
            persistStreak(streak);
            updatedStreak[0] = streak;
        });
        return updatedStreak[0];
    }

    private Streak createStreak(
            long userId, String type, String periodStartDate, boolean activePeriod) {
        Streak streak = new Streak();
        streak.setUserId(userId);
        streak.setType(type);
        streak.setPeriodStartDate(periodStartDate);
        streak.setTargetProgress(7);
        streak.setActive(activePeriod);
        return streak;
    }

    private void persistStreak(Streak streak) {
        if (streak.getId() == 0) {
            long id = streakDAO.insertStreak(streak);
            if (id == -1) {
                Streak existing = streakDAO.getStreakByTypeAndPeriodSync(
                        streak.getUserId(), streak.getType(), streak.getPeriodStartDate());
                if (existing == null) {
                    throw new IllegalStateException("Unable to create the streak period");
                }
                existing.setCurrentProgress(streak.getCurrentProgress());
                existing.setLastQualifyingActivityDate(streak.getLastQualifyingActivityDate());
                existing.setTargetProgress(streak.getTargetProgress());
                existing.setMaxStreakRecord(streak.getMaxStreakRecord());
                existing.setActive(streak.isActive());
                streakDAO.updateStreak(existing);
            } else {
                streak.setId(id);
            }
        } else {
            streakDAO.updateStreak(streak);
        }
    }

    public void archiveExpiredPeriods(long userId, @NonNull String currentPeriodStartDate) {
        streakDAO.archiveExpiredPeriods(userId, currentPeriodStartDate);
    }

    /**
     * Actualizar racha existente en background usando ExecutorService.
     * @param streak Racha a actualizar
     */
    public void updateStreak(@NonNull Streak streak) {
        executorService.execute(() -> streakDAO.updateStreak(streak));
    }

    /**
     * Eliminar racha en background usando ExecutorService.
     * @param streak Racha a eliminar
     */
    public void deleteStreak(@NonNull Streak streak) {
        executorService.execute(() -> streakDAO.deleteStreak(streak));
    }

    /**
     * Archivar la racha del periodo actual sin borrar su progreso histórico.
     * @param userId ID del usuario
     * @param type Tipo de racha a resetear
     */
    public void resetStreak(long userId, String type) {
        executorService.execute(() -> {
            Streak streak = getStreakByTypeSync(userId, type);
            if (streak != null) {
                streak.reset();
                streakDAO.updateStreak(streak);
            }
        });
    }

    /**
     * Obtener todas las rachas del usuario
     * @param userId ID del usuario
     * @return LiveData con lista de rachas
     */
    public LiveData<java.util.List<Streak>> getUserStreaks(long userId) {
        return streakDAO.getUserStreaks(userId);
    }

    /**
     * Libera recursos del ExecutorService cuando ya no se necesite.
     * Se recomienda llamar desde onDestroy() de la Activity que use este repositorio.
     */
    public void shutdown() {
        if (executorService != null && !executorService.isShutdown()) {
            executorService.shutdown();
        }
    }
}
