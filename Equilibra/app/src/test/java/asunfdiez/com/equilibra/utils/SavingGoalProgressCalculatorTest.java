package asunfdiez.com.equilibra.utils;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class SavingGoalProgressCalculatorTest {

    @Test
    public void calculateProratesRecordedMonthlyIncomeAndSubtractsExpenses() {
        long calculatedAt = 100_000_000L;
        double averageMonthMillis = 30.436875 * 24 * 60 * 60 * 1000;
        long createdAt = (long) (calculatedAt - (averageMonthMillis / 4.0)); // ~7.6 days (1 quarter month)

        double savings = SavingGoalProgressCalculator.calculate(
                1200.0, 142.70, 0, createdAt, calculatedAt);

        assertEquals(157.30, savings, 0.01);
    }

    @Test
    public void calculateUsesRecordedIncomeAndExpensesSinceGoalCreation() {
        double averageMonthMillis = 30.436875 * 24 * 60 * 60 * 1000;
        long createdAt = 0L;
        long calculatedAt = (long) averageMonthMillis;

        double savings = SavingGoalProgressCalculator.calculate(
                1500, 425.50, 2000, createdAt, calculatedAt);

        assertEquals(1074.50, savings, 0.001);
    }

    @Test
    public void calculateUsesProratedBudgetWhenThereAreNoRecordedIncomes() {
        long calculatedAt = 31_556_952_000L;
        long createdAt = (long) (calculatedAt - (30.436875 * 24 * 60 * 60 * 1000));
        double savings = SavingGoalProgressCalculator.calculate(
                0, 250, 1200, createdAt, calculatedAt);

        assertEquals(950, savings, 0.01);
    }

    @Test
    public void calculateNeverReturnsNegativeSavings() {
        double averageMonthMillis = 30.436875 * 24 * 60 * 60 * 1000;
        long createdAt = 0L;
        long calculatedAt = (long) averageMonthMillis;

        double savings = SavingGoalProgressCalculator.calculate(
                100, 250, 0, createdAt, calculatedAt);

        assertEquals(0, savings, 0);
    }
}
