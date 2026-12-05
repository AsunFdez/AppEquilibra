package asunfdiez.com.equilibra.models;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class SavingGoalTest {

    @Test
    public void progressPercentageUsesUpdatedTargetAndStaysWithinBounds() {
        SavingGoal goal = new SavingGoal();
        goal.setCurrentAmount(500);
        goal.setTargetAmount(1000);
        assertEquals(50, goal.getProgressPercentage(), 0);

        goal.setTargetAmount(250);
        assertEquals(100, goal.getProgressPercentage(), 0);

        goal.setCurrentAmount(-10);
        assertEquals(0, goal.getProgressPercentage(), 0);
    }
}
