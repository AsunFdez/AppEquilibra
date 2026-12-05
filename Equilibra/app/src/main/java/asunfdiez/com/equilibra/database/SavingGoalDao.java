package asunfdiez.com.equilibra.database;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

import asunfdiez.com.equilibra.models.SavingGoal;
import asunfdiez.com.equilibra.utils.Constants;

/**
 * DAO para la gestión de las metas y objetivos de ahorro.
 * 
 * <p>Define las operaciones para crear, actualizar y consultar las metas financieras 
 * del usuario. Incluye lógica para recuperar la meta activa de un usuario específico 
 * y realizar el seguimiento de su progreso acumulado.</p>
 */
@Dao
public interface SavingGoalDao {

    /**
     * Inserta o actualiza una meta de ahorro.
     */
    @Insert (onConflict = OnConflictStrategy.REPLACE)
    void insertOrUpdateSavingGoal(SavingGoal savingGoal);

    /**
     * Actualiza la información de una meta de ahorro existente.
     */
    @Update
    void updateSavingGoal(SavingGoal savingGoal);

    @Delete
    void deleteSavingGoal(SavingGoal savingGoal);

    @Query("DELETE FROM " + Constants.TABLE_SAVING_GOALS)
    void deleteAll();

    @Query("SELECT * FROM "+ Constants.TABLE_SAVING_GOALS+" WHERE userId = :userId and completed = 0 ORDER BY createdAt DESC LIMIT 1")
    SavingGoal getFirstSavingGoalActiveByUserId(long userId);

    @Query("SELECT * FROM " + Constants.TABLE_SAVING_GOALS)
    List<SavingGoal> getAllSavingGoalsSync();

}
