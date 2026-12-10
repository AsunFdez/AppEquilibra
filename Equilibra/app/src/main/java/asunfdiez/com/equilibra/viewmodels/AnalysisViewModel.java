// Nuevo archivo: viewmodels/AnalysisViewModel.java
package asunfdiez.com.equilibra.viewmodels;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import asunfdiez.com.equilibra.R;
import asunfdiez.com.equilibra.controllers.AnalyticsController;
import asunfdiez.com.equilibra.controllers.UserProfileController;
import asunfdiez.com.equilibra.controllers.WellbeingController;
import asunfdiez.com.equilibra.models.AnalysisState;
import asunfdiez.com.equilibra.models.CategoryAnalysis;
import asunfdiez.com.equilibra.models.ExpenseWithCategory;
import asunfdiez.com.equilibra.models.UserProfile;

/**
 * ViewModel que gestiona la lógica de análisis financiero y datos estadísticos.
 * 
 * <p>Coordina la obtención y el procesamiento de los datos de gastos para generar 
 * el estado de análisis, el cual incluye los totales para los gráficos de barras 
 * y circulares. Permite alternar entre vistas semanales y mensuales.</p>
 */
public class AnalysisViewModel extends AndroidViewModel {

    // Controlador de análisis para acceder a los datos de la base de datos
    private final AnalyticsController analyticsController;

    private final UserProfileController userProfileController;
    private final WellbeingController wellbeingController;
    
    // Estado consolidado del análisis (totales, porcentajes, datos de gráficos)
    private final MutableLiveData<AnalysisState> analysisState = new MutableLiveData<>();
    
    // Indicador de la escala temporal del análisis (verdadero para semanal)
    private final MutableLiveData<Boolean> isWeekly = new MutableLiveData<>(true);

    // Estados de carga o disponibilidad de datos para los gráficos
    private final MutableLiveData<Boolean> pieChartData = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> barChartData = new MutableLiveData<>(false);

    private final MutableLiveData<String[]> chartLabels = new MutableLiveData<>();
    private final MutableLiveData<Double[]> chartValues = new MutableLiveData<>();
    private final MutableLiveData<String> expenseListError = new MutableLiveData<>();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final MutableLiveData<Integer> wellbeingScore = new MutableLiveData<>(0);
    private final MutableLiveData<String> wellbeingMessage = new MutableLiveData<>("");

    // Nuevos campos para selección de período concreto
    private final MutableLiveData<List<String>> periodOptions = new MutableLiveData<>();
    private final MutableLiveData<Integer> selectedPeriodIndex = new MutableLiveData<>(0);
    private final List<Calendar> periodStartDates = new ArrayList<>();

    public AnalysisViewModel(@NonNull Application application) {
        super(application);
        this.analyticsController = new AnalyticsController(application);
        this.userProfileController = new UserProfileController(application);
        this.wellbeingController = new WellbeingController(application);
        setupPeriods();
        loadData();
    }

    private void setupPeriods() {
        periodOptions.setValue(new ArrayList<>());
        periodStartDates.clear();
        List<String> options = new ArrayList<>();
        Calendar cal = Calendar.getInstance();

        Boolean isWeeklyVal = isWeekly.getValue();
        boolean weekly = isWeeklyVal != null && isWeeklyVal;

        if (weekly) {
            // Generar últimas 12 semanas
            cal.setFirstDayOfWeek(Calendar.MONDAY);
            for (int i = 0; i < 12; i++) {
                cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
                cal.set(Calendar.HOUR_OF_DAY, 0);
                cal.set(Calendar.MINUTE, 0);
                cal.set(Calendar.SECOND, 0);
                cal.set(Calendar.MILLISECOND, 0);
                
                Calendar start = (Calendar) cal.clone();
                periodStartDates.add(start);
                
                Calendar end = (Calendar) cal.clone();
                end.add(Calendar.DAY_OF_MONTH, 6);
                
                String label = String.format(Locale.getDefault(), "%02d/%02d - %02d/%02d",
                        start.get(Calendar.DAY_OF_MONTH), start.get(Calendar.MONTH) + 1,
                        end.get(Calendar.DAY_OF_MONTH), end.get(Calendar.MONTH) + 1);
                options.add(i == 0 ? getApplication().getString(R.string.this_week) : label);
                
                cal.add(Calendar.WEEK_OF_YEAR, -1);
            }
        } else {
            // Generar últimos 12 meses
            for (int i = 0; i < 12; i++) {
                cal.set(Calendar.DAY_OF_MONTH, 1);
                cal.set(Calendar.HOUR_OF_DAY, 0);
                cal.set(Calendar.MINUTE, 0);
                cal.set(Calendar.SECOND, 0);
                cal.set(Calendar.MILLISECOND, 0);
                
                periodStartDates.add((Calendar) cal.clone());
                
                String monthName = cal.getDisplayName(Calendar.MONTH, Calendar.LONG, Locale.getDefault());
                if (monthName != null && !monthName.isEmpty()) {
                    monthName = monthName.substring(0, 1).toUpperCase() + monthName.substring(1);
                }
                String label = monthName + " " + cal.get(Calendar.YEAR);
                options.add(i == 0 ? getApplication().getString(R.string.this_month) : label);
                
                cal.add(Calendar.MONTH, -1);
            }
        }
        periodOptions.setValue(options);
        selectedPeriodIndex.setValue(0);
    }

    public LiveData<List<String>> getPeriodOptions() {
        return periodOptions;
    }

    public MutableLiveData<Integer> getSelectedPeriodIndex() {
        return selectedPeriodIndex;
    }

    public void selectPeriod(int index) {
        if (selectedPeriodIndex.getValue() != null && selectedPeriodIndex.getValue() != index) {
            selectedPeriodIndex.setValue(index);
            loadData();
        }
    }

    public LiveData<AnalysisState> getAnalysisState() {
        return analysisState;
    }

    public LiveData<Integer> getWellbeingScore() {
        return wellbeingScore;
    }

    public LiveData<String> getWellbeingMessage() {
        return wellbeingMessage;
    }

    public LiveData<Boolean> getIsWeekly() {
        return isWeekly;
    }

    public LiveData<Boolean> getPieChartData() {
        return pieChartData;
    }

    public LiveData<Boolean> getBarChartData() {
        return barChartData;
    }

    public LiveData<String[]> getChartLabels() {
        return chartLabels;
    }

    public LiveData<Double[]> getChartValues() {
        return chartValues;
    }

    public LiveData<String> getExpenseListError() {
        return expenseListError;
    }

    public void clearExpenseListError() {
        expenseListError.setValue(null);
    }

    public LiveData<List<ExpenseWithCategory>> loadExpensesForPieCategory(
            CategoryAnalysis selectedCategory,
            List<CategoryAnalysis> pieEntries) {
        Calendar selectedStart = getSelectedPeriodStart();
        long start = selectedStart.getTimeInMillis();
        Calendar selectedEnd = (Calendar) selectedStart.clone();
        selectedEnd.set(Calendar.DAY_OF_MONTH, selectedEnd.getActualMaximum(Calendar.DAY_OF_MONTH));
        selectedEnd.set(Calendar.HOUR_OF_DAY, 23);
        selectedEnd.set(Calendar.MINUTE, 59);
        selectedEnd.set(Calendar.SECOND, 59);
        selectedEnd.set(Calendar.MILLISECOND, 999);

        Boolean weeklyValue = isWeekly.getValue();
        if (Boolean.TRUE.equals(weeklyValue)) {
            selectedEnd = (Calendar) selectedStart.clone();
            selectedEnd.add(Calendar.DAY_OF_MONTH, 6);
            selectedEnd.set(Calendar.HOUR_OF_DAY, 23);
            selectedEnd.set(Calendar.MINUTE, 59);
            selectedEnd.set(Calendar.SECOND, 59);
            selectedEnd.set(Calendar.MILLISECOND, 999);
        }

        boolean restCategory = selectedCategory != null
                && getApplication().getString(R.string.rest_category).equals(selectedCategory.getCategory());
        Set<Long> visibleCategoryIds = new HashSet<>();
        if (pieEntries != null) {
            for (CategoryAnalysis entry : pieEntries) {
                if (!getApplication().getString(R.string.rest_category).equals(entry.getCategory())) {
                    visibleCategoryIds.add(entry.getCategoryId());
                }
            }
        }

        return loadExpenses(start, selectedEnd.getTimeInMillis(), expense -> {
            Long expenseCategoryId = expense.getExpense().getCategory();
            if (restCategory) {
                return expenseCategoryId == null || !visibleCategoryIds.contains(expenseCategoryId);
            }
            return selectedCategory != null
                    && expenseCategoryId != null
                    && expenseCategoryId == selectedCategory.getCategoryId();
        });
    }

    public LiveData<List<ExpenseWithCategory>> loadExpensesForBarIndex(int index) {
        Calendar periodStart = getSelectedPeriodStart();
        Boolean weeklyValue = isWeekly.getValue();
        boolean weekly = Boolean.TRUE.equals(weeklyValue);
        Calendar start = (Calendar) periodStart.clone();
        Calendar end;

        if (weekly) {
            if (index < 0 || index >= 7) return loadExpenses(0, 0, expense -> false);
            start.add(Calendar.DAY_OF_MONTH, index);
            end = (Calendar) start.clone();
            end.set(Calendar.HOUR_OF_DAY, 23);
            end.set(Calendar.MINUTE, 59);
            end.set(Calendar.SECOND, 59);
            end.set(Calendar.MILLISECOND, 999);
        } else {
            if (index < 0 || index >= 12) return loadExpenses(0, 0, expense -> false);
            start.set(Calendar.MONTH, index);
            start.set(Calendar.DAY_OF_MONTH, 1);
            start.set(Calendar.HOUR_OF_DAY, 0);
            start.set(Calendar.MINUTE, 0);
            start.set(Calendar.SECOND, 0);
            start.set(Calendar.MILLISECOND, 0);
            end = (Calendar) start.clone();
            end.set(Calendar.DAY_OF_MONTH, end.getActualMaximum(Calendar.DAY_OF_MONTH));
            end.set(Calendar.HOUR_OF_DAY, 23);
            end.set(Calendar.MINUTE, 59);
            end.set(Calendar.SECOND, 59);
            end.set(Calendar.MILLISECOND, 999);
        }

        return loadExpenses(start.getTimeInMillis(), end.getTimeInMillis(), expense -> true);
    }

    public String getBarPeriodLabel(int index) {
        String[] labels = chartLabels.getValue();
        return labels != null && index >= 0 && index < labels.length
                ? labels[index]
                : "";
    }

    public String getUnabbreviatedBarPeriodLabel(int index) {
        Boolean isWeeklyVal = isWeekly.getValue();
        boolean weekly = isWeeklyVal != null && isWeeklyVal;
        if (weekly) {
            return asunfdiez.com.equilibra.utils.ExpenseListDialog.getUnabbreviatedDayLabel(getApplication(), index);
        } else {
            return asunfdiez.com.equilibra.utils.ExpenseListDialog.getUnabbreviatedMonthLabel(getApplication(), index);
        }
    }


    public void setPeriod(boolean weekly) {
        if (this.isWeekly.getValue() != null && this.isWeekly.getValue() != weekly) {
            this.isWeekly.setValue(weekly);
            setupPeriods();
            loadData();
        }
    }

    public void loadData() {
        executor.execute(() -> {
            long start, end;
            
            Integer indexVal = selectedPeriodIndex.getValue();
            int index = (indexVal != null) ? indexVal : 0;
            
            Calendar cal;
            if (index < periodStartDates.size()) {
                cal = (Calendar) periodStartDates.get(index).clone();
            } else {
                cal = Calendar.getInstance();
            }
            
            start = cal.getTimeInMillis();

            Boolean isWeeklyVal = isWeekly.getValue();
            boolean weekly = isWeeklyVal != null && isWeeklyVal;

            if (weekly) {
                // Mover al final de la semana el domingo a las 23:59:59
                cal.add(Calendar.DAY_OF_MONTH, 6);
                cal.set(Calendar.HOUR_OF_DAY, 23);
                cal.set(Calendar.MINUTE, 59);
                cal.set(Calendar.SECOND, 59);
                cal.set(Calendar.MILLISECOND, 999);
                end = cal.getTimeInMillis();
            } else {
                // Mover al final del mes a las 23:59:59
                cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH));
                cal.set(Calendar.HOUR_OF_DAY, 23);
                cal.set(Calendar.MINUTE, 59);
                cal.set(Calendar.SECOND, 59);
                cal.set(Calendar.MILLISECOND, 999);
                end = cal.getTimeInMillis();
            }

            double totalExpenses = analyticsController.getTotalExpensesInRange(start, end);
            double totalIncome;
            if (weekly) {
                Calendar monthCal;
                if (index < periodStartDates.size()) {
                    monthCal = (Calendar) periodStartDates.get(index).clone();
                } else {
                    monthCal = Calendar.getInstance();
                }
                monthCal.set(Calendar.DAY_OF_MONTH, 1);
                monthCal.set(Calendar.HOUR_OF_DAY, 0);
                monthCal.set(Calendar.MINUTE, 0);
                monthCal.set(Calendar.SECOND, 0);
                monthCal.set(Calendar.MILLISECOND, 0);
                long monthStart = monthCal.getTimeInMillis();

                monthCal.set(Calendar.DAY_OF_MONTH, monthCal.getActualMaximum(Calendar.DAY_OF_MONTH));
                monthCal.set(Calendar.HOUR_OF_DAY, 23);
                monthCal.set(Calendar.MINUTE, 59);
                monthCal.set(Calendar.SECOND, 59);
                monthCal.set(Calendar.MILLISECOND, 999);
                long monthEnd = monthCal.getTimeInMillis();

                totalIncome = analyticsController.getTotalIncomeInRange(monthStart, monthEnd);
            } else {
                totalIncome = analyticsController.getTotalIncomeInRange(start, end);
            }

            // Si el totalIncome es 0, intentar usar el ingreso mensual del perfil
            if (totalIncome == 0) {
                UserProfile profile = userProfileController.getUserProfileSync();
                if (profile != null && profile.getMonthlyIncome() != null) {
                    totalIncome = profile.getMonthlyIncome();
                }

            }
            if (weekly) totalIncome = totalIncome /4;
            int currentWellbeingScore = wellbeingController.getWellbeingScore(
                    totalIncome, totalExpenses);
            String currentWellbeingMessage = wellbeingController.getWellbeingMessage(
                    currentWellbeingScore);
            wellbeingScore.postValue(currentWellbeingScore);
            wellbeingMessage.postValue(getApplication().getString(
                    R.string.wellbeing_score_progress,
                    currentWellbeingScore,
                    currentWellbeingMessage));
            double savings = Math.max(0, totalIncome - totalExpenses);

            // Obtener todos los análisis de categoría para agrupar el "Resto"
            List<CategoryAnalysis> allEntries = analyticsController.getTopCategoriesAnalysis(start, end, 100); // Suficientemente grande para traer todos
            List<CategoryAnalysis> pieEntries;

            if (allEntries.size() > 5) {
                pieEntries = new java.util.ArrayList<>(allEntries.subList(0, 5));
                double otherAmount = 0;
                int otherCount = 0;
                for (int i = 5; i < allEntries.size(); i++) {
                    otherAmount += allEntries.get(i).getAmount();
                    otherCount += allEntries.get(i).getCount();
                }
                CategoryAnalysis others = new CategoryAnalysis();
                others.setCategory(getApplication().getString(asunfdiez.com.equilibra.R.string.rest_category));
                others.setAmount(otherAmount);
                others.setCount(otherCount);
                pieEntries.add(others);
            } else {
                pieEntries = allEntries;
            }

            // Calcular porcentajes
            for (CategoryAnalysis entry : pieEntries) {
                if (totalExpenses > 0) {
                    entry.setPercentage((entry.getAmount() / totalExpenses) * 100);
                } else {
                    entry.setPercentage(0);
                }
            }

            pieChartData.postValue(!pieEntries.isEmpty());

            double[] barValues = weekly ? analyticsController.getWeeklyExpenses(start) : analyticsController.getMonthlyExpenses(start);
            
            // Verificar si hay datos significativos (mayores a cero)
            boolean hasBarData = false;
            if (barValues != null) {
                for (double val : barValues) {
                    if (val > 0) {
                        hasBarData = true;
                        break;
                    }
                }
            }

            barChartData.postValue(hasBarData);

            if (barValues != null) {
                Double[] barValuesDouble = new Double[barValues.length];
                for (int i = 0; i < barValues.length; i++) {
                    barValuesDouble[i] = barValues[i];
                }
                chartValues.postValue(barValuesDouble);
            }

            String[] labels = weekly
                    ? new String[]{
                    getApplication().getString(asunfdiez.com.equilibra.R.string.day_mon),
                    getApplication().getString(asunfdiez.com.equilibra.R.string.day_tue),
                    getApplication().getString(asunfdiez.com.equilibra.R.string.day_wed),
                    getApplication().getString(asunfdiez.com.equilibra.R.string.day_thu),
                    getApplication().getString(asunfdiez.com.equilibra.R.string.day_fri),
                    getApplication().getString(asunfdiez.com.equilibra.R.string.day_sat),
                    getApplication().getString(asunfdiez.com.equilibra.R.string.day_sun)}
                    : new String[]{
                    getApplication().getString(asunfdiez.com.equilibra.R.string.month_jan),
                    getApplication().getString(asunfdiez.com.equilibra.R.string.month_feb),
                    getApplication().getString(asunfdiez.com.equilibra.R.string.month_mar),
                    getApplication().getString(asunfdiez.com.equilibra.R.string.month_apr),
                    getApplication().getString(asunfdiez.com.equilibra.R.string.month_may),
                    getApplication().getString(asunfdiez.com.equilibra.R.string.month_jun),
                    getApplication().getString(asunfdiez.com.equilibra.R.string.month_jul),
                    getApplication().getString(asunfdiez.com.equilibra.R.string.month_aug),
                    getApplication().getString(asunfdiez.com.equilibra.R.string.month_sep),
                    getApplication().getString(asunfdiez.com.equilibra.R.string.month_oct),
                    getApplication().getString(asunfdiez.com.equilibra.R.string.month_nov),
                    getApplication().getString(asunfdiez.com.equilibra.R.string.month_dec)};

            chartLabels.postValue(labels);

            analysisState.postValue(new AnalysisState(totalExpenses, totalIncome, savings, pieEntries, barValues));

        });
    }

    private Calendar getSelectedPeriodStart() {
        Integer selectedIndex = selectedPeriodIndex.getValue();
        int index = selectedIndex != null ? selectedIndex : 0;
        if (index >= 0 && index < periodStartDates.size()) {
            return (Calendar) periodStartDates.get(index).clone();
        }
        return Calendar.getInstance();
    }

    private LiveData<List<ExpenseWithCategory>> loadExpenses(
            long start,
            long end,
            java.util.function.Predicate<ExpenseWithCategory> filter) {
        MutableLiveData<List<ExpenseWithCategory>> result = new MutableLiveData<>();
        executor.execute(() -> {
            try {
                List<ExpenseWithCategory> expenses =
                        analyticsController.getExpensesWithCategoryInRange(start, end);
                List<ExpenseWithCategory> selected = new ArrayList<>();
                for (ExpenseWithCategory expense : expenses) {
                    if (expense.getExpense() != null
                            && expense.getExpense().isExpense()
                            && filter.test(expense)) {
                        selected.add(expense);
                    }
                }
                result.postValue(selected);
            } catch (RuntimeException e) {
                android.util.Log.e("AnalysisViewModel", "Error loading selected expenses", e);
                expenseListError.postValue(getApplication().getString(R.string.error_loading_expenses));
            }
        });
        return result;
    }

    @Override
    protected void onCleared() {
        executor.shutdown();
        super.onCleared();
    }
}

