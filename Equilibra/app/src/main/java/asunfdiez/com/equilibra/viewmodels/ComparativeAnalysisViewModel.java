package asunfdiez.com.equilibra.viewmodels;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.Executors;

import asunfdiez.com.equilibra.R;
import asunfdiez.com.equilibra.controllers.AnalyticsController;
import asunfdiez.com.equilibra.controllers.UserProfileController;
import asunfdiez.com.equilibra.models.CategoryAnalysis;
import asunfdiez.com.equilibra.models.ComparativeAnalysisState;
import asunfdiez.com.equilibra.models.ExpenseWithCategory;
import asunfdiez.com.equilibra.models.UserProfile;

/**
 * ViewModel encargado de preparar y exponer los datos del análisis financiero comparativo.
 *
 * <p>Gestiona la alternancia entre periodos semanales y mensuales, genera las opciones de
 * selección disponibles para los últimos 12 periodos, carga de forma asíncrona el estado
 * comparativo del periodo elegido junto con los dos periodos inmediatamente anteriores y
 * permite obtener el desglose de gastos asociado a cada categoría de las gráficas circulares.</p>
 */
public class ComparativeAnalysisViewModel extends AndroidViewModel {

    private final AnalyticsController analyticsController;
    private final UserProfileController userProfileController;

    private final MutableLiveData<Boolean> isWeekly = new MutableLiveData<>(true);
    private final MutableLiveData<List<String>> periodOptions = new MutableLiveData<>();
    private final MutableLiveData<Integer> selectedPeriodIndex = new MutableLiveData<>(0);
    private final List<Calendar> periodStartDates = new ArrayList<>();

    private final MutableLiveData<List<ComparativeAnalysisState>> comparativeStates = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);

    /**
     * Inicializa el ViewModel, instancia los controladores necesarios y carga la configuración
     * inicial de periodos junto con sus datos comparativos.
     *
     * @param application Contexto de aplicación requerido por {@link AndroidViewModel}.
     */
    public ComparativeAnalysisViewModel(@NonNull Application application) {
        super(application);
        this.analyticsController = new AnalyticsController(application);
        this.userProfileController = new UserProfileController(application);
        setupPeriods();
        loadComparativeData();
    }

    /**
     * Cambia el tipo de agrupación temporal entre vista semanal y mensual y recarga los datos
     * comparativos si el modo seleccionado ha cambiado.
     *
     * @param weekly {@code true} para comparar por semanas; {@code false} para comparar por meses.
     */
    public void setPeriodType(boolean weekly) {
        if (Boolean.TRUE.equals(isWeekly.getValue()) != weekly) {
            isWeekly.setValue(weekly);
            setupPeriods();
            loadComparativeData();
        }
    }

    /**
     * Selecciona un periodo concreto de la lista de opciones disponibles y actualiza la
     * comparativa mostrada si el índice es distinto al actual.
     *
     * @param index Posición del periodo seleccionado dentro de {@link #getPeriodOptions()}.
     */
    public void selectPeriod(int index) {
        if (selectedPeriodIndex.getValue() != null && selectedPeriodIndex.getValue() != index) {
            selectedPeriodIndex.setValue(index);
            loadComparativeData();
        }
    }

    /**
     * Carga en un hilo secundario los estados financieros del periodo seleccionado y de los dos
     * periodos inmediatamente anteriores, publicando el resultado en
     * {@link #getComparativeStates()}.
     */
    public void loadComparativeData() {
        isLoading.setValue(true);
        Executors.newSingleThreadExecutor().execute(() -> {
            Integer indexVal = selectedPeriodIndex.getValue();
            int baseIndex = (indexVal != null) ? indexVal : 0;
            boolean weekly = Boolean.TRUE.equals(isWeekly.getValue());

            List<ComparativeAnalysisState> results = new ArrayList<>();

            // Cargar el periodo seleccionado y los dos anteriores
            for (int i = 0; i < 3; i++) {
                int currentIndex = baseIndex + i;
                if (currentIndex >= periodStartDates.size()) break;

                Calendar startCal = (Calendar) periodStartDates.get(currentIndex).clone();
                long start = startCal.getTimeInMillis();
                long end;

                if (weekly) {
                    startCal.add(Calendar.DAY_OF_MONTH, 6);
                } else {
                    startCal.set(Calendar.DAY_OF_MONTH, startCal.getActualMaximum(Calendar.DAY_OF_MONTH));
                }
                startCal.set(Calendar.HOUR_OF_DAY, 23);
                startCal.set(Calendar.MINUTE, 59);
                startCal.set(Calendar.SECOND, 59);
                startCal.set(Calendar.MILLISECOND, 999);
                end = startCal.getTimeInMillis();

                results.add(fetchStateForPeriod(start, end, weekly, currentIndex));
            }

            comparativeStates.postValue(results);
            isLoading.postValue(false);
        });
    }

    /**
     * Obtiene de forma asíncrona la lista de gastos perteneciente a una categoría seleccionada en
     * la gráfica circular dentro del rango temporal indicado.
     *
     * <p>Si la porción seleccionada corresponde a la categoría agrupada «Resto», devuelve todos
     * los gastos del periodo cuyas categorías no formen parte de las porciones individuales
     * visibles en la gráfica.</p>
     *
     * @param selectedCategory Categoría pulsada en la gráfica circular.
     * @param pieEntries       Lista completa de porciones mostradas en la gráfica de ese periodo.
     * @param start            Marca de tiempo inicial del periodo (en milisegundos).
     * @param end              Marca de tiempo final del periodo (en milisegundos).
     * @return {@link LiveData} que emitirá los gastos filtrados con su categoría asociada.
     */
    @NonNull
    public LiveData<List<ExpenseWithCategory>> loadExpensesForPieCategory(
            @Nullable CategoryAnalysis selectedCategory,
            @Nullable List<CategoryAnalysis> pieEntries,
            long start,
            long end) {
        MutableLiveData<List<ExpenseWithCategory>> result = new MutableLiveData<>();
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                List<ExpenseWithCategory> expenses =
                        analyticsController.getExpensesWithCategoryInRange(start, end);
                List<ExpenseWithCategory> selected = new ArrayList<>();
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

                for (ExpenseWithCategory expense : expenses) {
                    if (expense.getExpense() != null && expense.getExpense().isExpense()) {
                        Long expenseCategoryId = expense.getExpense().getCategory();
                        boolean match = false;
                        if (restCategory) {
                            match = expenseCategoryId == null || !visibleCategoryIds.contains(expenseCategoryId);
                        } else {
                            match = selectedCategory != null
                                    && expenseCategoryId != null
                                    && expenseCategoryId == selectedCategory.getCategoryId();
                        }
                        if (match) {
                            selected.add(expense);
                        }
                    }
                }
                result.postValue(selected);
            } catch (RuntimeException e) {
                android.util.Log.e("ComparativeAnalysisViewModel", "Error loading selected expenses", e);
            }
        });
        return result;
    }

    /**
     * Devuelve la lista observable de etiquetas de periodos disponibles para seleccionar.
     *
     * @return {@link LiveData} con los nombres de los últimos 12 periodos.
     */
    @NonNull
    public LiveData<List<String>> getPeriodOptions() {
        return periodOptions;
    }

    /**
     * Devuelve el índice observable del periodo actualmente seleccionado en el desplegable.
     *
     * @return {@link LiveData} con la posición seleccionada en base cero.
     */
    @NonNull
    public LiveData<Integer> getSelectedPeriodIndex() {
        return selectedPeriodIndex;
    }

    /**
     * Indica de forma observable si la comparativa está configurada por semanas o por meses.
     *
     * @return {@link LiveData} con {@code true} para vista semanal y {@code false} para mensual.
     */
    @NonNull
    public LiveData<Boolean> getIsWeekly() {
        return isWeekly;
    }

    /**
     * Devuelve la lista observable de estados comparativos calculados para mostrar en la vista.
     *
     * @return {@link LiveData} con hasta tres {@link ComparativeAnalysisState} consecutivos.
     */
    @NonNull
    public LiveData<List<ComparativeAnalysisState>> getComparativeStates() {
        return comparativeStates;
    }

    /**
     * Indica de forma observable si hay una carga de datos comparativos en curso.
     *
     * @return {@link LiveData} booleano con el estado de carga.
     */
    @NonNull
    public LiveData<Boolean> getIsLoading() {
        return isLoading;
    }

    /**
     * Construye las fechas de inicio y las etiquetas descriptivas de los últimos 12 periodos
     * (semanales o mensuales) y reinicia el índice seleccionado al periodo actual.
     */
    private void setupPeriods() {
        periodOptions.setValue(new ArrayList<>());
        periodStartDates.clear();
        List<String> options = new ArrayList<>();
        Calendar cal = Calendar.getInstance();

        boolean weekly = Boolean.TRUE.equals(isWeekly.getValue());

        if (weekly) {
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

    /**
     * Calcula los totales de ingresos, gastos, balance y las categorías principales para un rango
     * temporal concreto.
     *
     * <p>Si no existen ingresos registrados en el rango, utiliza como respaldo el ingreso mensual
     * configurado en el perfil del usuario (dividido entre cuatro en modo semanal).</p>
     *
     * @param start  Marca de tiempo inicial del periodo (en milisegundos).
     * @param end    Marca de tiempo final del periodo (en milisegundos).
     * @param weekly {@code true} si el periodo corresponde a una semana; {@code false} si es un mes.
     * @param index  Índice del periodo para recuperar su etiqueta en {@link #periodOptions}.
     * @return Estado resumen {@link ComparativeAnalysisState} del periodo evaluado.
     */
    @NonNull
    private ComparativeAnalysisState fetchStateForPeriod(long start, long end, boolean weekly, int index) {
        double totalExpenses = analyticsController.getTotalExpensesInRange(start, end);
        double totalIncome = analyticsController.getTotalIncomeInRange(start, end);

        // Si no hay ingresos registrados en el periodo, tomar el ingreso base del perfil
        if (totalIncome == 0) {
            UserProfile profile = userProfileController.getUserProfileSync();
            if (profile != null && profile.getMonthlyIncome() != null) {
                totalIncome = profile.getMonthlyIncome();
                if (weekly) totalIncome /= 4.0;
            }
        }

        List<CategoryAnalysis> pieEntries = analyticsController.getTopCategoriesAnalysis(start, end, 5);
        for (CategoryAnalysis entry : pieEntries) {
            if (totalExpenses > 0) {
                entry.setPercentage((entry.getAmount() / totalExpenses) * 100);
            }
        }

        List<String> options = periodOptions.getValue();
        String label = (options != null && index >= 0 && index < options.size()) ? options.get(index) : "";
        return new ComparativeAnalysisState(label, totalExpenses, totalIncome, totalIncome - totalExpenses, pieEntries, totalExpenses > 0, start, end);
    }
}
