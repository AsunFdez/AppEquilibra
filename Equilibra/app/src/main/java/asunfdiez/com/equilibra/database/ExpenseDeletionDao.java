package asunfdiez.com.equilibra.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

import asunfdiez.com.equilibra.models.ExpenseDeletion;

@Dao
public interface ExpenseDeletionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(ExpenseDeletion deletion);

    @Query("SELECT * FROM expense_deletions WHERE userId = :userId")
    List<ExpenseDeletion> getPendingDeletions(long userId);

    @Query("DELETE FROM expense_deletions WHERE userId = :userId AND expenseId = :expenseId")
    void delete(long userId, long expenseId);
}
