package asunfdiez.com.equilibra.utils;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class SavingGoalProgressCalculatorTest {

    @Test
    public void calculateUsesRecordedIncomeAndExpensesSinceGoalCreation() {
        double savings = SavingGoalProgressCalculator.calculate(
                1500, 425.50, 2000, 1000, 31_557_000_000L);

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
        double savings = SavingGoalProgressCalculator.calculate(
                100, 150, 0, 0, 31_556_952_000L);

        assertEquals(0, savings, 0);
    }
}
