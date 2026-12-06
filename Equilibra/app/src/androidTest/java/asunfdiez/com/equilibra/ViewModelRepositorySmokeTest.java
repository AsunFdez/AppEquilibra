package asunfdiez.com.equilibra;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.work.WorkManager;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Calendar;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import asunfdiez.com.equilibra.controllers.BudgetController;
import asunfdiez.com.equilibra.database.AppDatabase;
import asunfdiez.com.equilibra.models.Achievement;
import asunfdiez.com.equilibra.models.Budget;
import asunfdiez.com.equilibra.models.CategoryAnalysis;
import asunfdiez.com.equilibra.models.Expense;
import asunfdiez.com.equilibra.models.ExpenseCategory;
import asunfdiez.com.equilibra.models.ExpenseWithCategory;
import asunfdiez.com.equilibra.models.FinancialData;
import asunfdiez.com.equilibra.models.UserProfile;
import asunfdiez.com.equilibra.repositories.AchievementRepository;
import asunfdiez.com.equilibra.repositories.CloudSyncRepository;
import asunfdiez.com.equilibra.repositories.ExpenseRepository;
import asunfdiez.com.equilibra.utils.Constants;
import asunfdiez.com.equilibra.viewmodels.AddExpenseViewModel;
import asunfdiez.com.equilibra.viewmodels.AnalysisViewModel;
import asunfdiez.com.equilibra.viewmodels.GamificationViewModel;
import asunfdiez.com.equilibra.viewmodels.MainViewModel;
import asunfdiez.com.equilibra.viewmodels.SoftInterventionViewModel;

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
    public void achievementRepository_exposesSeededAndLockedAchievements() throws Exception {
        AchievementRepository repository = new AchievementRepository(context);
        CountDownLatch allAchievementsLoaded = new CountDownLatch(1);
        CountDownLatch lockedAchievementsLoaded = new CountDownLatch(1);
        AtomicReference<List<Achievement>> allAchievementsRef = new AtomicReference<>();
        AtomicReference<List<Achievement>> lockedAchievementsRef = new AtomicReference<>();
        Observer<List<Achievement>> allObserver = achievements -> {
            if (achievements != null && !achievements.isEmpty()) {
                allAchievementsRef.set(achievements);
                allAchievementsLoaded.countDown();
            }
        };
        Observer<List<Achievement>> lockedObserver = achievements -> {
            if (achievements != null && !achievements.isEmpty()) {
                lockedAchievementsRef.set(achievements);
                lockedAchievementsLoaded.countDown();
            }
        };

        LiveData<List<Achievement>> allAchievements = repository.getAllAchievements();
        LiveData<List<Achievement>> lockedAchievements = repository.getLockedAchievements();
        allAchievements.observeForever(allObserver);
        lockedAchievements.observeForever(lockedObserver);

        try {
            assertTrue(allAchievementsLoaded.await(5, TimeUnit.SECONDS));
            assertTrue(lockedAchievementsLoaded.await(5, TimeUnit.SECONDS));
            assertFalse(allAchievementsRef.get().isEmpty());
            assertEquals(allAchievementsRef.get().size(), lockedAchievementsRef.get().size());
        } finally {
            allAchievements.removeObserver(allObserver);
            lockedAchievements.removeObserver(lockedObserver);
            repository.close();
        }
    }

    @Test
    public void budgetController_savesBudgetWhenCalledFromMainThread() throws Exception {
        BudgetController controller = new BudgetController(context);
        Budget budget = new Budget();
        budget.setMonthlyBudget(1200);
        budget.setWeeklyBudget(300);
        budget.setDailyBudget(40);
        budget.setCurrency(Constants.CURRENCY_EUR);
        budget.setEnabled(false);

        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Boolean> savedRef = new AtomicReference<>();
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() ->
                controller.saveBudget(budget, saved -> {
                    savedRef.set(saved);
                    latch.countDown();
                }));

        assertTrue(latch.await(5, TimeUnit.SECONDS));
        assertTrue(Boolean.TRUE.equals(savedRef.get()));
        assertNotNull(AppDatabase.getInstance(context).budgetDao().getActiveOrLastBudgetSync());
    }

    @Test
    public void housingExpenseShowsGoalImpactAndReviewDoesNotOpenAnotherDialog() throws Exception {
        AddExpenseViewModel viewModel = new AddExpenseViewModel((Application) context);
        ExpenseCategory housing = new ExpenseCategory();
        housing.setName(context.getString(R.string.category_home));

        CountDownLatch housingDialogShown = new CountDownLatch(1);
        CountDownLatch importantDialogShown = new CountDownLatch(1);
        AtomicReference<String> impactWhenHousingDialogShown = new AtomicReference<>();
        Observer<Boolean> housingDialogObserver = show -> {
            if (Boolean.TRUE.equals(show)) {
                impactWhenHousingDialogShown.set(viewModel.getGoalImpact().getValue());
                housingDialogShown.countDown();
            }
        };
        Observer<Boolean> importantDialogObserver = show -> {
            if (Boolean.TRUE.equals(show)) {
                importantDialogShown.countDown();
            }
        };

        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            viewModel.getShowHousingExpenseDialog().observeForever(housingDialogObserver);
            viewModel.getShowImportantExpense().observeForever(importantDialogObserver);
            viewModel.getCurrentAmount().setValue("500");
            viewModel.selectCategory(housing);
            viewModel.saveExpense();
        });

        assertTrue(housingDialogShown.await(5, TimeUnit.SECONDS));
        assertNotNull(impactWhenHousingDialogShown.get());
        assertFalse(impactWhenHousingDialogShown.get().isEmpty());

        InstrumentationRegistry.getInstrumentation().runOnMainSync(() ->
                viewModel.handleHousingExpenseResponse(false));
        assertFalse(Boolean.TRUE.equals(viewModel.getShowHousingExpenseDialog().getValue()));
        assertFalse(importantDialogShown.await(1, TimeUnit.SECONDS));

        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            viewModel.getShowHousingExpenseDialog().removeObserver(housingDialogObserver);
            viewModel.getShowImportantExpense().removeObserver(importantDialogObserver);
        });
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
    public void mainViewModelPublishesWellbeingAfterBackgroundCheck() throws Exception {
        AppDatabase db = AppDatabase.getInstance(context);
        UserProfile profile = db.userProfileDao().getUserProfileSync();
        long categoryId = db.expenseCategoryDao().getCategories().get(0).getId();
        long timestamp = System.currentTimeMillis();

        Expense income = new Expense();
        income.setUserId(profile.getId());
        income.setType(Constants.TYPE_INCOME);
        income.setAmount(1000);
        income.setTimestamp(timestamp);
        db.expenseDao().insertExpense(income);

        Expense expenses = new Expense();
        expenses.setUserId(profile.getId());
        expenses.setType(Constants.TYPE_EXPENSE);
        expenses.setAmount(800);
        expenses.setCategory(categoryId);
        expenses.setTimestamp(timestamp);
        db.expenseDao().insertExpense(expenses);

        context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(Constants.KEY_INTERVENTION_LAST_SEEN)
                .apply();

        MainViewModel viewModel = new MainViewModel((Application) context);
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Boolean> interventionRef = new AtomicReference<>();
        Observer<Boolean> observer = shouldShow -> {
            if (shouldShow != null) {
                interventionRef.set(shouldShow);
                latch.countDown();
            }
        };
        viewModel.getShouldShowIntervention().observeForever(observer);

        assertTrue(latch.await(5, TimeUnit.SECONDS));
        assertTrue(Boolean.TRUE.equals(interventionRef.get()));

        viewModel.getShouldShowIntervention().removeObserver(observer);
    }

    @Test
    public void softInterventionViewModelPublishesTopCategoryName() throws Exception {
        AppDatabase db = AppDatabase.getInstance(context);
        UserProfile profile = db.userProfileDao().getUserProfileSync();
        ExpenseCategory category = db.expenseCategoryDao().getCategories().get(0);

        Expense expense = new Expense();
        expense.setUserId(profile.getId());
        expense.setType(Constants.TYPE_EXPENSE);
        expense.setAmount(100);
        expense.setCategory(category.getId());
        expense.setTimestamp(System.currentTimeMillis());
        db.expenseDao().insertExpense(expense);

        SoftInterventionViewModel viewModel = new SoftInterventionViewModel((Application) context);
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<FinancialData> financialDataRef = new AtomicReference<>();
        Observer<FinancialData> observer = data -> {
            if (data != null) {
                financialDataRef.set(data);
                latch.countDown();
            }
        };
        viewModel.getFinancialData().observeForever(observer);

        assertTrue(latch.await(5, TimeUnit.SECONDS));
        assertEquals(category.getName(), financialDataRef.get().topCategory);

        viewModel.getFinancialData().removeObserver(observer);
    }

    @Test
    public void analysisViewModelLoadsExpensesForPieCategoryAndSelectedBarDay() throws Exception {
        AppDatabase db = AppDatabase.getInstance(context);
        UserProfile profile = db.userProfileDao().getUserProfileSync();
        List<ExpenseCategory> categories = db.expenseCategoryDao().getCategories();
        ExpenseCategory selectedCategory = categories.get(0);
        ExpenseCategory otherCategory = categories.get(1);
        long timestamp = System.currentTimeMillis();

        Expense selectedExpense = new Expense();
        selectedExpense.setUserId(profile.getId());
        selectedExpense.setType(Constants.TYPE_EXPENSE);
        selectedExpense.setAmount(42);
        selectedExpense.setCategory(selectedCategory.getId());
        selectedExpense.setTimestamp(timestamp);
        db.expenseDao().insertExpense(selectedExpense);

        Expense otherExpense = new Expense();
        otherExpense.setUserId(profile.getId());
        otherExpense.setType(Constants.TYPE_EXPENSE);
        otherExpense.setAmount(18);
        otherExpense.setCategory(otherCategory.getId());
        otherExpense.setTimestamp(timestamp);
        db.expenseDao().insertExpense(otherExpense);

        AnalysisViewModel viewModel = new AnalysisViewModel((Application) context);
        CategoryAnalysis pieCategory = new CategoryAnalysis();
        pieCategory.setCategoryId(selectedCategory.getId());
        pieCategory.setCategory(selectedCategory.getName());

        AtomicReference<List<ExpenseWithCategory>> categoryExpensesRef = new AtomicReference<>();
        CountDownLatch categoryExpensesLatch = new CountDownLatch(1);
        LiveData<List<ExpenseWithCategory>> categoryExpenses =
                viewModel.loadExpensesForPieCategory(pieCategory, java.util.Collections.singletonList(pieCategory));
        Observer<List<ExpenseWithCategory>> categoryObserver = expenses -> {
            if (expenses != null) {
                categoryExpensesRef.set(expenses);
                categoryExpensesLatch.countDown();
            }
        };
        categoryExpenses.observeForever(categoryObserver);

        assertTrue(categoryExpensesLatch.await(5, TimeUnit.SECONDS));
        assertEquals(1, categoryExpensesRef.get().size());
        assertEquals(selectedCategory.getName(), categoryExpensesRef.get().get(0).getCategoryName());
        categoryExpenses.removeObserver(categoryObserver);

        Calendar calendar = Calendar.getInstance();
        int dayIndex = (calendar.get(Calendar.DAY_OF_WEEK) + 5) % 7;
        AtomicReference<List<ExpenseWithCategory>> dayExpensesRef = new AtomicReference<>();
        CountDownLatch dayExpensesLatch = new CountDownLatch(1);
        LiveData<List<ExpenseWithCategory>> dayExpenses = viewModel.loadExpensesForBarIndex(dayIndex);
        Observer<List<ExpenseWithCategory>> dayObserver = expenses -> {
            if (expenses != null) {
                dayExpensesRef.set(expenses);
                dayExpensesLatch.countDown();
            }
        };
        dayExpenses.observeForever(dayObserver);

        assertTrue(dayExpensesLatch.await(5, TimeUnit.SECONDS));
        assertEquals(2, dayExpensesRef.get().size());
        dayExpenses.removeObserver(dayObserver);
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
