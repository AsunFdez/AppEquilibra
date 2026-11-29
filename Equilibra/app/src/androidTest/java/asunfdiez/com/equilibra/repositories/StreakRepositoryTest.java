package asunfdiez.com.equilibra.repositories;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;
import java.time.LocalDate;

import asunfdiez.com.equilibra.database.AppDatabase;
import asunfdiez.com.equilibra.database.StreakDao;
import asunfdiez.com.equilibra.database.UserProfileDao;
import asunfdiez.com.equilibra.models.Streak;
import asunfdiez.com.equilibra.models.UserProfile;

@RunWith(AndroidJUnit4.class)
public class StreakRepositoryTest {
    private AppDatabase database;
    private StreakRepository repository;

    @Before
    public void createDatabase() {
        Context context = ApplicationProvider.getApplicationContext();
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase.class).build();
        repository = new StreakRepository(database);

        UserProfile profile = new UserProfile();
        profile.setId(1);
        database.userProfileDao().insertOrUpdate(profile);
    }

    @After
    public void closeDatabase() {
        repository.shutdown();
        database.close();
    }

    @Test
    public void recordExpenseActivityCreatesAndUpdatesOneStreak() {
        Streak firstUpdate = repository.recordExpenseActivity(1);
        Streak secondUpdate = repository.recordExpenseActivity(1);
        Streak budgetUpdate = repository.recordBudgetActivity(1);

        List<Streak> streaks = database.streakDao().getAllStreaks();
        assertEquals(2, streaks.size());
        assertEquals(firstUpdate.getId(), secondUpdate.getId());
        assertEquals(2, secondUpdate.getCurrentProgress());
        assertEquals(7, secondUpdate.getTargetProgress());
        assertEquals(1, budgetUpdate.getCurrentProgress());
    }

    @Test
    public void onlyOneStreakPerTypeAndWeekCanBeInserted() {
        String currentWeek = Streak.getPeriodStartDate(LocalDate.now());
        Streak recording = new Streak();
        recording.setUserId(1);
        recording.setType(Streak.TYPE_RECORDING);
        recording.setCurrentProgress(3);
        recording.setTargetProgress(7);
        recording.setPeriodStartDate(currentWeek);
        assertTrue(database.streakDao().insertStreak(recording) > 0);

        Streak duplicateRecording = new Streak();
        duplicateRecording.setUserId(1);
        duplicateRecording.setType(Streak.TYPE_RECORDING);
        duplicateRecording.setCurrentProgress(99);
        duplicateRecording.setTargetProgress(7);
        duplicateRecording.setPeriodStartDate(currentWeek);
        assertEquals(-1, database.streakDao().insertStreak(duplicateRecording));

        Streak previousWeek = new Streak();
        previousWeek.setUserId(1);
        previousWeek.setType(Streak.TYPE_RECORDING);
        previousWeek.setCurrentProgress(6);
        previousWeek.setTargetProgress(7);
        previousWeek.setPeriodStartDate(
                Streak.getPeriodStartDate(LocalDate.now().minusWeeks(1)));
        assertTrue(database.streakDao().insertStreak(previousWeek) > 0);

        Streak budget = new Streak();
        budget.setUserId(1);
        budget.setType(Streak.TYPE_BUDGET);
        budget.setPeriodStartDate(currentWeek);
        budget.setTargetProgress(7);
        assertTrue(database.streakDao().insertStreak(budget) > 0);

        StreakDao streakDao = database.streakDao();
        assertNotNull(streakDao.getStreakByTypeAndPeriodSync(
                1, Streak.TYPE_RECORDING, currentWeek));
        assertEquals(3, streakDao.getAllStreaks().size());
        assertEquals(3, streakDao.getStreakByTypeAndPeriodSync(
                1, Streak.TYPE_RECORDING, currentWeek).getCurrentProgress());
    }

    @Test
    public void budgetDaysCountExpenseFreeDatesAndRequireConsecutiveQualifyingDates() {
        LocalDate monday = LocalDate.of(2026, 11, 16);
        Streak streak = repository.recordBudgetResult(1, monday, false, false);
        assertEquals(1, streak.getCurrentProgress());

        streak = repository.recordBudgetResult(1, monday.plusDays(1), true, true);
        assertEquals(2, streak.getCurrentProgress());

        streak = repository.recordBudgetResult(1, monday.plusDays(2), false, false);
        assertEquals(3, streak.getCurrentProgress());

        streak = repository.recordBudgetResult(1, monday.plusDays(3), true, false);
        assertEquals(0, streak.getCurrentProgress());

        streak = repository.recordBudgetResult(1, monday.plusDays(4), true, true);
        assertEquals(1, streak.getCurrentProgress());

        streak = repository.recordBudgetResult(1, monday.plusDays(4), true, true);
        assertEquals(1, streak.getCurrentProgress());
        assertEquals(1, database.streakDao().getAllStreaks().size());
    }

    @Test
    public void recordingActivityCreatesASeparateArchivedRowForEachWeek() {
        LocalDate currentMonday = LocalDate.now()
                .with(java.time.temporal.TemporalAdjusters.previousOrSame(
                        java.time.DayOfWeek.MONDAY));
        LocalDate previousMonday = currentMonday.minusWeeks(1);

        Streak previousWeek = repository.recordExpenseActivity(1, previousMonday);
        Streak currentWeek = repository.recordExpenseActivity(1, currentMonday);

        assertEquals(2, database.streakDao().getAllStreaks().size());
        assertFalse(previousWeek.isActive());
        assertTrue(currentWeek.isActive());
        assertEquals(1, previousWeek.getCurrentProgress());
        assertEquals(1, currentWeek.getCurrentProgress());
    }
}
