package asunfdiez.com.equilibra.models;

import androidx.room.Entity;

@Entity(tableName = "expense_deletions", primaryKeys = {"userId", "expenseId"})
public class ExpenseDeletion {
    private long userId;
    private long expenseId;

    public ExpenseDeletion() {
    }

    public ExpenseDeletion(long userId, long expenseId) {
        this.userId = userId;
        this.expenseId = expenseId;
    }

    public long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
    }

    public long getExpenseId() {
        return expenseId;
    }

    public void setExpenseId(long expenseId) {
        this.expenseId = expenseId;
    }
}
