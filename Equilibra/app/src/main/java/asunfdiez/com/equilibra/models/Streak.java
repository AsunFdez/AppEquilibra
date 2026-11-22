package asunfdiez.com.equilibra.models;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import com.google.gson.annotations.SerializedName;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;

import asunfdiez.com.equilibra.utils.Constants;

/**
 * Modelo de datos que representa el progreso semanal de una racha del usuario.
 * 
 * <p>Guarda el progreso de registro de gastos o de días consecutivos bajo presupuesto
 * para una semana concreta.</p>
 */
@Entity(
        tableName = Constants.TABLE_STREAK,
        foreignKeys = @ForeignKey(
                entity = UserProfile.class,
                parentColumns = "id",
                childColumns = "userId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {
                @Index("userId"),
                @Index(value = {"userId", "type", "periodStartDate"}, unique = true)
        }
)
public class Streak {

    @PrimaryKey (autoGenerate = true)
    @NonNull
    private long id;
    
    // ID del usuario asociado a la racha
    private long userId;
    
    // Progreso semanal: gastos registrados o días consecutivos bajo presupuesto.
    @SerializedName(value = "currentProgress", alternate = {"consecutiveDays"})
    private int currentProgress;

    // Tipo de racha (registro de gastos o cumplimiento de presupuesto).
    private String type;

    @SerializedName(value = "periodStartDate", alternate = {"startDate"})
    private String periodStartDate; // Lunes de la semana, formato yyyy-MM-dd
    @SerializedName(value = "lastQualifyingActivityDate", alternate = {"lastActivityDate"})
    private String lastQualifyingActivityDate; // Formato: yyyy-MM-dd
    private int targetProgress = 7;
    private int maxStreakRecord;
    private boolean isActive;

    // Formateador de fechas
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public static final String TYPE_RECORDING = "recording";
    public static final String TYPE_BUDGET = "budget";

    // Constructor vacío
    public Streak() {
    }

    // Getters y Setters
    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
    }

    public int getCurrentProgress() {
        return currentProgress;
    }

    public void setCurrentProgress(int currentProgress) {
        this.currentProgress = currentProgress;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getPeriodStartDate() {
        return periodStartDate;
    }

    public void setPeriodStartDate(String periodStartDate) {
        this.periodStartDate = periodStartDate;
    }

    public String getLastQualifyingActivityDate() {
        return lastQualifyingActivityDate;
    }

    public void setLastQualifyingActivityDate(String lastQualifyingActivityDate) {
        this.lastQualifyingActivityDate = lastQualifyingActivityDate;
    }

    public int getTargetProgress() {
        return targetProgress;
    }

    public void setTargetProgress(int targetProgress) {
        this.targetProgress = targetProgress;
    }

    public int getMaxStreakRecord() {
        return maxStreakRecord;
    }

    public void setMaxStreakRecord(int maxStreakRecord) {
        this.maxStreakRecord = maxStreakRecord;
    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        isActive = active;
    }

    /**
     * Incrementa el contador de la racha sin aplicar lógica de días consecutivos.
     * Útil para conteos semanales (ej. número de gastos).
     */
    public void incrementProgress(LocalDate activityDate) {
        currentProgress++;
        lastQualifyingActivityDate = activityDate.format(DATE_FORMATTER);
        updateMaxRecord();
    }

    /**
     * Registra un día que cumplió el presupuesto, sin contar dos veces la misma fecha.
     */
    public void recordQualifyingBudgetDay(LocalDate activityDate) {
        String activityDateValue = activityDate.format(DATE_FORMATTER);
        if (activityDateValue.equals(lastQualifyingActivityDate)) {
            return;
        }

        LocalDate previousQualifyingDate = parseDate(lastQualifyingActivityDate);
        if (currentProgress > 0 && previousQualifyingDate != null
                && previousQualifyingDate.plusDays(1).equals(activityDate)) {
            currentProgress++;
        } else {
            currentProgress = 1;
        }
        lastQualifyingActivityDate = activityDateValue;
        updateMaxRecord();
    }

    /**
     * Decrementa el progreso de gastos al eliminar un gasto.
     */
    public void decrementProgress() {
        if (currentProgress > 0) {
            currentProgress--;
        }
    }

    /**
     * Rompe la secuencia de días bajo presupuesto sin borrar el historial de la semana.
     */
    public void breakBudgetSequence() {
        currentProgress = 0;
    }

    public static String getPeriodStartDate(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                .format(DATE_FORMATTER);
    }

    private static LocalDate parseDate(String value) {
        return value == null ? null : LocalDate.parse(value, DATE_FORMATTER);
    }

    private void updateMaxRecord() {
        if (currentProgress > maxStreakRecord) {
            maxStreakRecord = currentProgress;
        }
    }

    @Override
    public String toString() {
        return "Streak{" +
                "id=" + id +
                ", userId=" + userId +
                ", type='" + type + '\'' +
                ", periodStartDate='" + periodStartDate + '\'' +
                ", lastQualifyingActivityDate='" + lastQualifyingActivityDate + '\'' +
                ", currentProgress=" + currentProgress +
                ", targetProgress=" + targetProgress +
                ", maxRecord=" + maxStreakRecord +
                ", isActive=" + isActive +
                '}';
    }

    /** Marca el periodo como inactivo sin borrar el progreso histórico. */
    public void reset() {
        isActive = false;
    }
}
