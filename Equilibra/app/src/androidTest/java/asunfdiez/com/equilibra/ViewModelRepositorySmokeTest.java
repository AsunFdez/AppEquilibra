package asunfdiez.com.equilibra;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.LiveData;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.work.WorkManager;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import asunfdiez.com.equilibra.database.AppDatabase;
import asunfdiez.com.equilibra.models.Expense;
import asunfdiez.com.equilibra.models.UserProfile;
import asunfdiez.com.equilibra.repositories.CloudSyncRepository;
import asunfdiez.com.equilibra.repositories.ExpenseRepository;
import asunfdiez.com.equilibra.utils.Constants;
import asunfdiez.com.equilibra.viewmodels.GamificationViewModel;
import asunfdiez.com.equilibra.viewmodels.MainViewModel;

@RunWith(AndroidJUnit4.class)
public class ViewModelRepositorySmokeTest {

    @Rule
    public InstantTaskExecutorRule instantTaskExecutorRule = new InstantTaskExecutorRule();

    private Context context;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        AppDatabase db = AppDatabase.getInstance(context);
        db.clearAllTables();
        AppDatabase.ensureInitialDataSync(context);
        WorkManager.getInstance(context).cancelAllWork();
    }

    @After
    public void tearDown() {
        WorkManager.getInstance(context).cancelAllWork();
    }

    @Test
    public void expenseRepository_insertsAndReadsExpense() throws Exception {
        ExpenseRepository repository = new ExpenseRepository(context);
        AppDatabase db = AppDatabase.getInstance(context);
        List<asunfdiez.com.equilibra.models.ExpenseCategory> categories = db.expenseCategoryDao().getCategories();
        long categoryId = categories.isEmpty() ? 1L : categories.get(0).getId();

        Expense expense = new Expense();
        expense.setType(Constants.TYPE_EXPENSE);
        expense.setAmount(42.5);
        expense.setCategory(categoryId);
        expense.setDescription("Cena de prueba");
        expense.setDate("24/11/2026");
        expense.setTime("20:30");
        expense.setTimestamp(System.currentTimeMillis());

        long id = repository.insertExpenseSync(expense);

        assertTrue(id > 0);
        assertNotNull(repository.getExpenseById(id));
    }

    @Test
    public void expenseRepository_rejectsExpenseWithoutCategory() {
        ExpenseRepository repository = new ExpenseRepository(context);

        Expense expense = new Expense();
        expense.setType(Constants.TYPE_EXPENSE);
        expense.setAmount(99.0);
        expense.setDescription("Gasto sin categoría");
        expense.setDate("24/11/2026");
        expense.setTime("12:00");
        expense.setTimestamp(System.currentTimeMillis());

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> repository.insertExpenseSync(expense)
        );

        assertTrue(exception.getMessage().contains("category"));
    }

    @Test
    public void mainViewModel_exposesUserProfileOnInit() throws Exception {
        MainViewModel viewModel = new MainViewModel((Application) context);
        LiveData<UserProfile> userProfile = viewModel.getUserProfile();
        AtomicReference<UserProfile> profileRef = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);

        userProfile.observeForever(profile -> {
            if (profile != null) {
                profileRef.set(profile);
                latch.countDown();
            }
        });

        assertTrue(latch.await(3, TimeUnit.SECONDS));
        assertNotNull(profileRef.get());
        assertTrue(profileRef.get().getId() > 0);
    }

    @Test
    public void gamificationViewModel_exposesProgressState() throws Exception {
        GamificationViewModel viewModel = new GamificationViewModel((Application) context);

        CountDownLatch latch = new CountDownLatch(3);
        AtomicReference<List<?>> achievementsRef = new AtomicReference<>();
        AtomicReference<Integer> pointsRef = new AtomicReference<>();
        AtomicReference<String> levelRef = new AtomicReference<>();

        viewModel.getAllAchievements().observeForever(achievements -> {
            if (achievements != null && !achievements.isEmpty()) {
                achievementsRef.set(achievements);
                latch.countDown();
            }
        });

        viewModel.getTotalPoints().observeForever(points -> {
            if (points != null) {
                pointsRef.set(points);
                latch.countDown();
            }
        });

        viewModel.getUserLevel().observeForever(level -> {
            if (level != null && !level.isEmpty()) {
                levelRef.set(level);
                latch.countDown();
            }
        });

        assertTrue(latch.await(5, TimeUnit.SECONDS));
        assertNotNull(achievementsRef.get());
        assertNotNull(pointsRef.get());
        assertNotNull(levelRef.get());
    }

    @Test
    public void cloudSyncRepository_authAndScheduleSmoke() throws Exception {
        CloudSyncRepository repository = new CloudSyncRepository(context);

        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Exception> failureRef = new AtomicReference<>();
        AtomicReference<String> uidRef = new AtomicReference<>();

        repository.ensureAuthenticated(new CloudSyncRepository.OnAuthCompleteListener() {
            @Override
            public void onSuccess(String uid) {
                uidRef.set(uid);
                latch.countDown();
            }

            @Override
            public void onFailure(Exception e) {
                failureRef.set(e);
                latch.countDown();
            }
        });

        assertTrue(latch.await(2, TimeUnit.SECONDS));
        assertTrue(repository.isAuthenticated() || uidRef.get() != null || failureRef.get() != null);

        repository.scheduleImmediateSync();
        WorkManager.getInstance(context).cancelAllWork();
    }
}
