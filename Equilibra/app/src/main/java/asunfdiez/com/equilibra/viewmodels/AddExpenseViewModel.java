package asunfdiez.com.equilibra.viewmodels;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Observer;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import asunfdiez.com.equilibra.R;
import asunfdiez.com.equilibra.controllers.ExpenseController;
import asunfdiez.com.equilibra.models.Expense;
import asunfdiez.com.equilibra.models.ExpenseCategory;
import asunfdiez.com.equilibra.models.InterventionLog;
import asunfdiez.com.equilibra.models.SmartReminder;
import asunfdiez.com.equilibra.models.UserProfile;
import asunfdiez.com.equilibra.utils.Constants;

/**
 * ViewModel que gestiona el estado y la lógica para la creación de nuevos gastos.
 * 
 * <p>Mantiene los datos temporales del formulario de creación, valida la integridad 
 * de la información ingresada y coordina con el controlador de gastos para persistir 
 * los datos. También gestiona la lógica de selección de categorías y fechas.</p>
 */
public class AddExpenseViewModel extends AndroidViewModel {

    // Controlador que gestiona la lógica de negocio de gastos
    private final ExpenseController expenseController;

    // Estado del importe ingresado actualmente (formato String para facilitar el input)
    private MutableLiveData<String> currentAmount = new MutableLiveData<>("");
    private final Observer<String> amountObserver = amount -> validateForm();

    // Referencia a la categoría seleccionada por el usuario
    private MutableLiveData<ExpenseCategory> selectedCategory = new MutableLiveData<>();

    // Lista de categorías disponibles para el usuario
    private MutableLiveData<List<ExpenseCategory>> categories = new MutableLiveData<>();

    // Texto descriptivo del gasto
    private MutableLiveData<String> description = new MutableLiveData<>("");

    // Indicador reactivo que habilita o deshabilita la acción de guardar
    private MutableLiveData<Boolean> isFormValid = new MutableLiveData<>(false);

    // ID del gasto actual (si se está editando uno existente)
    private long currentExpenseId = 0;


    // Tipo de transacción: true para gasto, false para ingreso
    private MutableLiveData<Boolean> isExpense = new MutableLiveData<>(true);

    public final MutableLiveData<Calendar> selectedDateTime = new MutableLiveData<>(Calendar.getInstance(TimeZone.getDefault(), Locale.getDefault()));

    public LiveData<Calendar> getSelectedDateTime() {
        return selectedDateTime;
    }

    // LiveData para mostrar diálogos
    private MutableLiveData<SmartReminder> showSmartReminder = new MutableLiveData<>();
    private MutableLiveData<Boolean> showConfirmExpense = new MutableLiveData<>(false);
    private MutableLiveData<Boolean> showImportantExpense = new MutableLiveData<>(false);

    // LiveData para el estado de guardado
    private MutableLiveData<Boolean> expenseSaved = new MutableLiveData<>();
    private MutableLiveData<String> errorMessage = new MutableLiveData<>();

    // LiveData para datos de los diálogos
    private MutableLiveData<Integer> budgetPercentage = new MutableLiveData<>(0);
    private MutableLiveData<String> goalImpact = new MutableLiveData<>("");
    private MutableLiveData<List<String>> alternatives = new MutableLiveData<>();

    private MutableLiveData<Boolean> showHousingExpenseDialog = new MutableLiveData<>(false);
    private MutableLiveData<String> housingExpenseType = new MutableLiveData<>(); // "alquiler", "hipoteca", etc.


    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public AddExpenseViewModel(@NonNull Application application) {
        super(application);
        expenseController = new ExpenseController(application);
        initializeCategories();
        // Observar cambios para validar el formulario automáticamente
        currentAmount.observeForever(amountObserver);
    }


    /**
     * Carga un gasto existente para editar
     */
    public void loadExpense(long expenseId) {
        if (expenseId <= 0) return;
        this.currentExpenseId = expenseId;

        executor.execute(() -> {
            Expense expense = expenseController.getExpenseById(expenseId);
            if (expense != null) {
                // Actualizar datos en el hilo principal
                new Handler(Looper.getMainLooper()).post(() -> {
                    currentAmount.setValue(String.valueOf(expense.getAmount()));
                    description.setValue(expense.getDescription());
                    isExpense.setValue(expense.isExpense());

                    Calendar cal = Calendar.getInstance();
                    cal.setTimeInMillis(expense.getTimestamp());
                    selectedDateTime.setValue(cal);

                    // Buscar y seleccionar la categoría
                    List<ExpenseCategory> categoryList = categories.getValue();
                    if (categoryList != null) {
                        for (ExpenseCategory cat : categoryList) {
                            if (expense.getCategory() != null &&
                                    cat.getId() == expense.getCategory()) {
                                cat.setSelected(true);
                                selectedCategory.setValue(cat);
                                break;
                            }
                        }
                        categories.setValue(categoryList);
                    }

                    validateForm();
                });
            }
        });
    }

    /**
     * Inicializa las categorías desde la base de datos
     */
    private void initializeCategories() {
        executor.execute(() -> {
            try {
                List<ExpenseCategory> categoryList = expenseController.getCategories();
                categories.postValue(categoryList);
            } catch (Exception e) {
                errorMessage.postValue("Error al cargar categorías");
            }
        });
    }

    /**
     * Selecciona una categoría
     */
    public void selectCategory(ExpenseCategory category) {
        // Desmarcar todas las categorías
        List<ExpenseCategory> categoryList = categories.getValue();
        if (categoryList != null) {
            for (ExpenseCategory cat : categoryList) {
                cat.setSelected(false);
            }
        }

        // Marcar la seleccionada
        category.setSelected(true);
        selectedCategory.setValue(category);
        categories.setValue(categoryList);
        validateForm();
    }

    /**
     * Actualiza la descripción
     */
    public void updateDescription(String desc) {
        description.setValue(desc);
    }

    /**
     * Valida el formulario
     */
    public void validateForm() {
        String amount = currentAmount.getValue();
        ExpenseCategory category = selectedCategory.getValue();
        Boolean isExpenseValue = isExpense.getValue();

        boolean valid = false;

        if (amount != null && !amount.isEmpty() && !amount.equals("0")) {
            try {
                // Reemplazar coma por punto si el teclado del usuario usa coma
                String amountStr = amount.replace(',', '.');
                double amountValue = Double.parseDouble(amountStr);
                
                if (isExpenseValue != null && isExpenseValue) {
                    // Si es gasto, requiere importe > 0 y categoría
                    valid = amountValue > 0 && category != null;
                } else {
                    // Si es ingreso, solo requiere importe > 0
                    valid = amountValue > 0;
                }
            } catch (NumberFormatException e) {
                Log.d("AddExpenseViewModel", "Error al validar el importe: " + e.getMessage());
            }
        }

        isFormValid.setValue(valid);
    }

    /**
     * Guardala fecha introducida
     */
    public void setDateTime(Calendar calendar) {
        selectedDateTime.setValue(calendar);
    }

    /**
     * Guarda el gasto - verifica patrones primero
     */


    public void saveExpense() {
        String amount = currentAmount.getValue();
        ExpenseCategory category = selectedCategory.getValue();
        Boolean isExpenseValue = isExpense.getValue();

        if (amount == null || amount.isEmpty()) {
            errorMessage.setValue(getApplication().getString(R.string.complete_all_fields));
            return;
        }

        // Si es gasto, verificar que la categoría no sea nula
        if (isExpenseValue != null && isExpenseValue && category == null) {
            errorMessage.setValue(getApplication().getString(R.string.complete_all_fields));
            return;
        }

        try {
            double amountValue = Double.parseDouble(amount.replace(',', '.'));

            // Si es un ingreso, guardar directamente sin intervenciones
            if (isExpenseValue != null && !isExpenseValue) {
                saveExpenseDirectly();
                return;
            }

            executor.execute(() -> {
                try {
                    // Si llegamos aquí es un gasto (isExpenseValue es true) y category no es null
                    // Detectar si es gasto de Vivienda importante
                    if (isHousingCategory(category) && expenseController.isImportantExpense(amountValue)) {
                        String expenseType = detectHousingExpenseType(description.getValue());
                        housingExpenseType.postValue(expenseType);
                        showHousingExpenseDialog.postValue(true);
                        return;
                    }

                    long userId = 0L;
                    UserProfile currentUser = new asunfdiez.com.equilibra.repositories.UserProfileRepository(getApplication())
                            .getUserProfileSync();
                    if (currentUser != null) {
                        userId = currentUser.getId();
                    }

                    // Verificar si es un gasto importante (muy alto)
                    if (expenseController.isImportantExpense(amountValue)) {
                        Expense expense = new Expense();
                        expense.setId(currentExpenseId);
                        expense.setType(isExpenseValue != null && isExpenseValue ? Constants.TYPE_EXPENSE : Constants.TYPE_INCOME);
                        expense.setAmount(amountValue);
                        expense.setCategory(category != null ? category.getId() : null);
                        expense.setDescription(description.getValue() != null ? description.getValue() : "");

                        SimpleDateFormat sdfDate = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
                        SimpleDateFormat sdfTime = new SimpleDateFormat("HH:mm", Locale.getDefault());
                        Calendar calendar = selectedDateTime.getValue();
                        expense.setDate(sdfDate.format((calendar != null) ? calendar.getTime() : Calendar.getInstance().getTime()));
                        expense.setTime(sdfTime.format((calendar != null) ? calendar.getTime() : Calendar.getInstance().getTime()));
                        expense.setTimestamp((calendar != null) ? calendar.getTimeInMillis() : System.currentTimeMillis());

                        long expenseId = expenseController.insertExpenseSync(expense);
                        currentExpenseId = expenseId;

                        String impact = expenseController.calculateGoalImpact(amountValue);
                        List<String> alts = expenseController.generateAlternatives(
                                category.getId(), amountValue, description.getValue()
                        );
                        InterventionLog interventionLog = expenseController.buildImportantExpenseLog(
                                userId,
                                expenseId,
                                amountValue,
                                category,
                                description.getValue()
                        );
                        expenseController.saveInterventionLog(interventionLog);

                        goalImpact.postValue(impact);
                        alternatives.postValue(alts);
                        showImportantExpense.postValue(true);


                        return;
                    }

                    // Verificar patrones de gastos repetitivos
                    SmartReminder reminder = expenseController.detectExpensePattern(
                            category.getId(), amountValue
                    );
                    if (reminder != null) {
                        Expense expense = new Expense();
                        expense.setId(currentExpenseId);
                        expense.setType(isExpenseValue != null && isExpenseValue ? Constants.TYPE_EXPENSE : Constants.TYPE_INCOME);
                        expense.setAmount(amountValue);
                        expense.setCategory(category != null ? category.getId() : null);
                        expense.setDescription(description.getValue() != null ? description.getValue() : "");

                        SimpleDateFormat sdfDate = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
                        SimpleDateFormat sdfTime = new SimpleDateFormat("HH:mm", Locale.getDefault());
                        Calendar calendar = selectedDateTime.getValue();
                        expense.setDate(sdfDate.format((calendar != null) ? calendar.getTime() : Calendar.getInstance().getTime()));
                        expense.setTime(sdfTime.format((calendar != null) ? calendar.getTime() : Calendar.getInstance().getTime()));
                        expense.setTimestamp((calendar != null) ? calendar.getTimeInMillis() : System.currentTimeMillis());

                        long expenseId = expenseController.insertExpenseSync(expense);
                        currentExpenseId = expenseId;

                        showSmartReminder.postValue(reminder);
                        InterventionLog interventionLog = expenseController.buildSmartReminderLog(
                                userId,
                                expenseId,
                                reminder
                        );
                        expenseController.saveInterventionLog(interventionLog);
                        return;
                    }

                    // Verificar confirmación
                    if (expenseController.shouldShowConfirmation(amountValue)) {
                        int percentage = expenseController.calculateBudgetPercentage(amountValue);
                        budgetPercentage.postValue(percentage);
                        showConfirmExpense.postValue(true);
                        return;
                    }

                    // Si no hay alertas, guardar directamente
                    saveExpenseDirectly();
                } catch (Exception e) {
                    Log.e("AddExpenseViewModel", "Error al guardar gasto: " + e.getMessage());
                    errorMessage.postValue(getApplication().getString(R.string.saving_expense_error));
                }
            });

        } catch (NumberFormatException e) {
            errorMessage.setValue(getApplication().getString(R.string.invalid_input_number));
        }
    }

    /**
     * Verifica si la categoría es Vivienda
     */
    private boolean isHousingCategory(ExpenseCategory category) {
        // Comparar con el string de categoría "Vivienda"
        String housingName = getApplication().getString(R.string.category_home); // "Vivienda"
        return category.getName().equalsIgnoreCase(housingName);
    }

    /**
     * Detecta el tipo de gasto de vivienda basándose en la descripción
     */
    private String detectHousingExpenseType(String description) {
        if (description == null) return "vivienda";

        String desc = description.toLowerCase();
        if (desc.contains("alquiler") || desc.contains("rent")) {
            return "alquiler";
        } else if (desc.contains("hipoteca") || desc.contains("mortgage")) {
            return "hipoteca";
        } else if (desc.contains("agua") || desc.contains("water")) {
            return "agua";
        } else if (desc.contains("luz") || desc.contains("electricity") || desc.contains("electricidad")) {
            return "electricidad";
        } else if (desc.contains("gas")) {
            return "gas";
        } else if (desc.contains("internet") || desc.contains("wifi")) {
            return "internet";
        }
        return "vivienda";
    }

    /**
     * Maneja la respuesta del diálogo de gasto de vivienda
     * @param isNecessary true si el usuario confirma que es necesario
     */
    public void handleHousingExpenseResponse(boolean isNecessary) {
        if (isNecessary) {
            // Es un gasto necesario, guardar directamente
            saveExpenseDirectly();
        } else {
            // No es necesario, mostrar el diálogo de gasto importante
            // Importante: No llamar a resetDialogStates aquí porque resetearía showImportantExpense después de ponerlo a true
            showHousingExpenseDialog.postValue(false);

            String amount = currentAmount.getValue();
            ExpenseCategory category = selectedCategory.getValue();

            if (amount != null && category != null) {
                try {
                    double amountValue = Double.parseDouble(amount.replace(',', '.'));
                    executor.execute(() -> {
                        String impact = expenseController.calculateGoalImpact(amountValue);
                        List<String> alts = expenseController.generateAlternatives(
                                category.getId(), amountValue, description.getValue()
                        );
                        goalImpact.postValue(impact);
                        alternatives.postValue(alts);
                        showImportantExpense.postValue(true);
                    });
                } catch (NumberFormatException e) {
                    Log.e("AddExpenseViewModel", "Error: " + e.getMessage());
                }
            }
        }
    }


    /**
     * Guarda el gasto directamente sin mostrar diálogos
     */
    public void saveExpenseDirectly() {
        Calendar calendar = selectedDateTime.getValue();
        String amount = currentAmount.getValue();
        ExpenseCategory category = selectedCategory.getValue();
        String desc = description.getValue();
        Boolean isExpenseValue = isExpense.getValue();

        if (amount == null || amount.isEmpty()) {
            errorMessage.setValue(getApplication().getString(R.string.complete_all_fields));
            return;
        }

        try {
            double amountValue = Double.parseDouble(amount.replace(',', '.'));

            Expense expense = new Expense();
            expense.setId(currentExpenseId);
            expense.setType(isExpenseValue != null && isExpenseValue ? Constants.TYPE_EXPENSE : Constants.TYPE_INCOME);
            expense.setAmount(amountValue);
            expense.setCategory(category != null ? category.getId() : null);
            expense.setDescription(desc != null ? desc : "");

            SimpleDateFormat sdfDate = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
            SimpleDateFormat sdfTime = new SimpleDateFormat("HH:mm", Locale.getDefault());

            expense.setDate(sdfDate.format( (calendar != null) ? calendar.getTime() : null ));
            expense.setTime(sdfTime.format( (calendar != null) ? calendar.getTime() : null ));
            expense.setTimestamp( (calendar!=null) ? calendar.getTimeInMillis() : null );

            executor.execute(() -> {
                try {
                    expenseController.saveExpenseSync(expense);
                    expenseSaved.postValue(true);
                } catch (RuntimeException e) {
                    Log.e("AddExpenseViewModel", "Error al guardar gasto", e);
                    errorMessage.postValue(getApplication().getString(R.string.saving_expense_error));
                }
            });

        } catch (NumberFormatException e) {
            errorMessage.setValue(getApplication().getString(R.string.invalid_input_number));
        }
    }

    @Override
    protected void onCleared() {
        currentAmount.removeObserver(amountObserver);
        super.onCleared();
    }

    // Getters para LiveData
    public MutableLiveData<String> getCurrentAmount() {
        return currentAmount;
    }

    public LiveData<ExpenseCategory> getSelectedCategory() {
        return selectedCategory;
    }

    public LiveData<List<ExpenseCategory>> getCategories() {
        return categories;
    }

    public MutableLiveData<String> getDescription() {
        return description;
    }

    public LiveData<Boolean> getIsFormValid() {
        return isFormValid;
    }

    public LiveData<SmartReminder> getShowSmartReminder() {
        return showSmartReminder;
    }

    public LiveData<Boolean> getShowConfirmExpense() {
        return showConfirmExpense;
    }

    public LiveData<Boolean> getShowImportantExpense() {
        return showImportantExpense;
    }

    public LiveData<Boolean> getExpenseSaved() {
        return expenseSaved;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public LiveData<Integer> getBudgetPercentage() {
        return budgetPercentage;
    }

    public LiveData<String> getGoalImpact() {
        return goalImpact;
    }

    public LiveData<List<String>> getAlternatives() {
        return alternatives;
    }
    public LiveData<Boolean> getShowHousingExpenseDialog() {
        return showHousingExpenseDialog;
    }

    public LiveData<String> getHousingExpenseType() {
        return housingExpenseType;
    }

    public void setIsExpense(boolean isExpense) {
        this.isExpense.setValue(isExpense);
        validateForm();
    }

    public LiveData<Boolean> getIsExpense() {
        return isExpense;
    }

    /**
     * Actualiza el estado de los diálogos
     */
    public void resetDialogStates() {
        showSmartReminder.setValue(null);
        showConfirmExpense.setValue(false);
        showImportantExpense.setValue(false);
        showHousingExpenseDialog.setValue(false);
    }

    public void consumeExpenseSavedEvent() {
        expenseSaved.setValue(null);
    }

    public void consumeErrorMessage() {
        errorMessage.setValue(null);
    }

    public void deleteCurrentExpenseIfAny() {
        if (currentExpenseId > 0) {
            long idToDelete = currentExpenseId;
            currentExpenseId = 0;
            expenseController.deleteExpenseById(idToDelete);
        }
    }
}
