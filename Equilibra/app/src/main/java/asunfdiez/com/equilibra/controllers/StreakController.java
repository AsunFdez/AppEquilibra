package asunfdiez.com.equilibra.controllers;

import android.content.Context;
import android.util.Log;

import androidx.lifecycle.LiveData;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import asunfdiez.com.equilibra.models.Streak;
import asunfdiez.com.equilibra.repositories.StreakRepository;
import asunfdiez.com.equilibra.repositories.UserXPRepository;

/**
 * Controlador de racha de usuarios.
 * 
 * <p>Gestiona la lógica de negocio para las rachas de registro de gastos 
 * y presupuesto. Coordina la actualización de rachas cuando el usuario 
 * realiza actividades importantes.</p>
 */
public class StreakController {

    private final StreakRepository streakRepository;
    private final UserXPRepository userXPRepository;

    public StreakController(Context context) {
        this.streakRepository = new StreakRepository(context);
        this.userXPRepository = new UserXPRepository(context);
    }

    /**
     * Obtiene una racha por tipo como LiveData reactivo
     */
    public LiveData<Streak> getStreakByType(long userId, String type) {
        return streakRepository.getStreakByType(userId, type);
    }

    /**
     * Obtiene una racha por tipo de forma síncrona
     */
    public Streak getStreakByTypeSync(long userId, String type) {
        return streakRepository.getStreakByTypeSync(userId, type);
    }

    /**
     * Actualiza una racha existente
     */
    public void updateStreak(Streak streak) {
        streakRepository.updateStreak(streak);
    }

    public void recordExpenseActivity(long userId, long expenseTimestamp) {
        LocalDate expenseDate = toLocalDate(expenseTimestamp);
        Streak streak = streakRepository.recordExpenseActivity(userId, expenseDate);
        userXPRepository.addXp(userId, 10, "Registro de gasto");
        Log.d("StreakController", "Recording streak progress: "
                + streak.getCurrentProgress());
    }

    /**
     * Decrementa el contador de la racha de registro (al borrar un gasto)
     */
    public void decrementActivity(long userId, long expenseTimestamp) {
        streakRepository.decrementExpenseActivity(userId, toLocalDate(expenseTimestamp));
    }

    /**
     * Archiva los registros de semanas anteriores.
     */
    public void resetWeeklyStreaks(long userId) {
        streakRepository.archiveExpiredPeriods(
                userId, Streak.getPeriodStartDate(LocalDate.now()));
        Log.d("StreakController", "Previous weekly streaks archived for user: " + userId);
    }

    /**
     * Archiva las rachas de semanas anteriores sin crear periodos vacíos.
     */
    public void ensureStreaksExist(long userId) {
        new Thread(() -> {
            try {
                streakRepository.archiveExpiredPeriods(
                        userId, Streak.getPeriodStartDate(LocalDate.now()));
            } catch (Exception e) {
                Log.e("StreakController", "Error archiving old streak periods", e);
            }
        }).start();
    }

    /**
     * Inicializa las rachas por defecto para un nuevo usuario
     */
    public void initializeDefaultStreaks(long userId) {
        Log.d("StreakController",
                "Streaks for user " + userId + " will be created on qualifying activity");
    }

    private LocalDate toLocalDate(long timestamp) {
        if (timestamp <= 0) {
            return LocalDate.now();
        }
        return Instant.ofEpochMilli(timestamp)
                .atZone(ZoneId.systemDefault())
                .toLocalDate();
    }
}
