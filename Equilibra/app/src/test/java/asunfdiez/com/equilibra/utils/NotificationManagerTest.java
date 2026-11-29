package asunfdiez.com.equilibra.utils;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class NotificationManagerTest {

    @Test
    public void budgetThresholdIsReachedAtEightyPercent() {
        assertTrue(NotificationManager.isBudgetThresholdReached(800, 1000));
    }

    @Test
    public void budgetThresholdIsNotReachedBelowEightyPercentOrWithoutBudget() {
        assertFalse(NotificationManager.isBudgetThresholdReached(799.99, 1000));
        assertFalse(NotificationManager.isBudgetThresholdReached(100, 0));
        assertFalse(NotificationManager.isBudgetThresholdReached(100, -100));
    }
}
