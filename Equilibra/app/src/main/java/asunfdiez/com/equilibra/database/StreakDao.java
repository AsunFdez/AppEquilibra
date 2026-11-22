package asunfdiez.com.equilibra.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

import asunfdiez.com.equilibra.models.Streak;
import asunfdiez.com.equilibra.utils.Constants;

/**
 * DAO para la gestión de las rachas de uso y actividad del usuario.
 * 
 * <p>Proporciona acceso al historial semanal y consulta reactiva de las rachas
 * para alimentar el sistema de gamificación.</p>
 */
@Dao
public interface StreakDao {

    /**
     * Inserta una nueva racha o actualiza una existente.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    long insertStreak(Streak streak);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertListOfStreak (List<Streak> streak);

    @Update
    void updateStreak(Streak streak);

    @Delete
    void deleteStreak(Streak streak);

    @Query("SELECT * FROM " + Constants.TABLE_STREAK
            + " WHERE userId = :userId ORDER BY periodStartDate DESC, type LIMIT 1")
    Streak getStreakByUserId(long userId);

    @Query("DELETE FROM " + Constants.TABLE_STREAK)
    void deleteAll();


    @Query("SELECT * FROM " + Constants.TABLE_STREAK
            + " WHERE userId = :userId AND type = :type AND periodStartDate = :periodStartDate LIMIT 1")
    LiveData<Streak> getStreakByTypeAndPeriod(
            long userId, String type, String periodStartDate);

    @Query("SELECT * FROM " + Constants.TABLE_STREAK
            + " WHERE userId = :userId AND type = :type AND periodStartDate = :periodStartDate LIMIT 1")
    Streak getStreakByTypeAndPeriodSync(
            long userId, String type, String periodStartDate);

    @Query("SELECT * FROM " + Constants.TABLE_STREAK
            + " WHERE userId = :userId ORDER BY periodStartDate DESC, type")
    LiveData<List<Streak>> getUserStreaks(long userId);

    @Query("SELECT * FROM " + Constants.TABLE_STREAK)
    List<Streak> getAllStreaks();

    @Query("UPDATE " + Constants.TABLE_STREAK
            + " SET isActive = 0 WHERE userId = :userId"
            + " AND periodStartDate < :currentPeriodStartDate AND isActive = 1")
    void archiveExpiredPeriods(long userId, String currentPeriodStartDate);

    @Query("DELETE FROM " + Constants.TABLE_STREAK
            + " WHERE userId = :userId AND periodStartDate != :currentPeriodStartDate")
    void deleteNonCurrentStreaks(long userId, String currentPeriodStartDate);
}
