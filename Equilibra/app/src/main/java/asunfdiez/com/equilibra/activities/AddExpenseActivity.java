package asunfdiez.com.equilibra.activities;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.Window;
import android.view.MotionEvent;
import android.graphics.Rect;
import android.view.inputmethod.InputMethodManager;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;
import androidx.databinding.DataBindingUtil;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.PagerSnapHelper;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

import asunfdiez.com.equilibra.R;
import asunfdiez.com.equilibra.adapters.CategoryAdapter;
import asunfdiez.com.equilibra.databinding.ActivityAddExpenseBinding;
import asunfdiez.com.equilibra.databinding.DialogConfirmExpenseBinding;
import asunfdiez.com.equilibra.databinding.DialogHousingExpenseBinding;
import asunfdiez.com.equilibra.databinding.DialogImportantExpenseBinding;
import asunfdiez.com.equilibra.databinding.DialogSmartReminderBinding;
import asunfdiez.com.equilibra.models.Achievement;
import asunfdiez.com.equilibra.models.SmartReminder;
import asunfdiez.com.equilibra.utils.AchievementUnlockHelper;
import asunfdiez.com.equilibra.utils.AnimationHelper;
import asunfdiez.com.equilibra.utils.CoachMarkOverlay;
import asunfdiez.com.equilibra.utils.DecimalSeparatorWatcher;
import asunfdiez.com.equilibra.utils.SharedPrefsManager;
import asunfdiez.com.equilibra.utils.DatePickerHelper;
import asunfdiez.com.equilibra.viewmodels.AddExpenseViewModel;
import asunfdiez.com.equilibra.viewmodels.GamificationViewModel;


/**
 * Actividad para la creación y registro de nuevos gastos.
 * 
 * <p>Esta clase permite al usuario ingresar el importe, categoría, fecha y notas de un gasto.
 * Implementa una arquitectura MVVM y utiliza Data Binding. Incluye características
 * avanzadas como detección inteligente de patrones de gasto, recordatorios y diálogos 
 * de confirmación para gastos importantes.</p>
 */
public class AddExpenseActivity extends AppCompatActivity {

    // Vinculación de Vistas (View Binding)
    private ActivityAddExpenseBinding binding;

    // Modelo de Vista (ViewModel)
    private AddExpenseViewModel viewModel;
    private GamificationViewModel gamificationViewModel;

    // Diálogos de intervención y confirmación
    private Dialog smartReminderDialog;
    private Dialog confirmExpenseDialog;
    private Dialog importantExpenseDialog;

    private Dialog housingExpenseDialog;
    private AlertDialog expenseGuideOfferDialog;


    // Utilidad para la selección de fechas
    private DatePickerHelper datePickerHelper;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean expenseGuidePromptScheduled;
    private final Runnable expenseGuideOfferRunnable = this::offerExpenseGuideIfNeeded;
    private final Runnable showAmountKeyboardRunnable = this::showAmountKeyboard;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Inicializar Data Binding
        binding = DataBindingUtil.setContentView(this, R.layout.activity_add_expense);

        // Inicializar ViewModels
        viewModel = new ViewModelProvider(this).get(AddExpenseViewModel.class);
        gamificationViewModel = new ViewModelProvider(this).get(GamificationViewModel.class);

        // Configurar UI
        setupCategoryRecyclerView();
        initDateTimePickers();

        // Vincular ViewModel con el binding
        binding.setViewModel(viewModel);
        binding.setLifecycleOwner(this);

        setupListeners();
        setupObservers();
        applyAnimations();
        DecimalSeparatorWatcher.applyTo(binding.etAmount);

        // Cargar gasto si se pasa un ID (Modo Edición)
        long expenseId = getIntent().getLongExtra("expense_id", -1);
        if (expenseId != -1) {
            viewModel.loadExpense(expenseId);
            binding.tvTitle.setText(getString(R.string.edit_expense));
            binding.btnSaveExpense.setText(getString(R.string.save_changes));
        } else {
            binding.btnSaveExpense.setText(getString(R.string.add_expense));
        }

        // Solicitar el foco explícitamente para el importe
        binding.etAmount.requestFocus();

        // Mostrar el teclado de forma programática
        // Usamos un pequeño post para asegurar que la vista esté lista
        if (!isExpenseGuideOfferNeeded()) {
            binding.etAmount.postDelayed(showAmountKeyboardRunnable, 200);
        }

    }

    /**
     * Configura el RecyclerView de categorías
     */
    private void setupCategoryRecyclerView() {
        // Configurar GridLayoutManager horizontal con 2 filas ( matriz 3x2 con scroll hacia los lados)
        GridLayoutManager layoutManager = new GridLayoutManager(this, 2, GridLayoutManager.HORIZONTAL, false);
        binding.rvCategories.setLayoutManager(layoutManager);

        // Añadir PagerSnapHelper para que el scroll sea por "páginas" de la matriz
        PagerSnapHelper snapHelper = new PagerSnapHelper();
        snapHelper.attachToRecyclerView(binding.rvCategories);

        // Al hacer click en una categoría
        // Adaptador para las categorías (Adapter)
        CategoryAdapter categoryAdapter = new CategoryAdapter(this, category -> {
            // Al hacer click en una categoría
            viewModel.selectCategory(category);
            AnimationHelper.applyScaleAnimation(binding.rvCategories);
        });

        binding.rvCategories.setAdapter(categoryAdapter);

        // --- LÓGICA DEL INDICADOR DE SCROLL ---
        binding.rvCategories.addOnScrollListener(new androidx.recyclerview.widget.RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@androidx.annotation.NonNull androidx.recyclerview.widget.RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);

                // CanScrollHorizontally(1) devuelve false si no se puede hacer más scroll a la derecha (fin)
                if (recyclerView.canScrollHorizontally(1)) {
                    binding.ivScrollIndicatorRight.setVisibility(View.VISIBLE);
                } else {
                    binding.ivScrollIndicatorRight.setVisibility(View.GONE);
                }

                if (recyclerView.canScrollHorizontally(-1)) {
                    binding.ivScrollIndicatorLeft.setVisibility(View.VISIBLE);
                } else {
                    binding.ivScrollIndicatorLeft.setVisibility(View.GONE);
                }

            }
        });

        // Comprobación inicial: esperar a que el adapter tenga datos para mostrar u ocultar la flecha
        binding.rvCategories.post(() -> {
            if (binding.rvCategories.canScrollHorizontally(1)) {
                binding.ivScrollIndicatorRight.setVisibility(View.VISIBLE);
            }
        });
    }


    private void initDateTimePickers() {
        datePickerHelper = new DatePickerHelper(this);

        // Listener para FECHA
        binding.etDate.setOnClickListener(v -> {
            datePickerHelper.showDatePicker(binding.etDate, viewModel.getSelectedDateTime().getValue(), newCalendar -> {
                // Al actualizar el ViewModel, LiveData notificará a los observadores
                viewModel.setDateTime(newCalendar);
            });
        });

        // Listener para HORA
        binding.etTime.setOnClickListener(v -> {
            datePickerHelper.showTimePicker(binding.etTime, viewModel.getSelectedDateTime().getValue(), newCalendar -> {
                viewModel.setDateTime(newCalendar);
            });
        });


        // Observamos cambios para actualizar la UI si fuera necesario
        viewModel.getSelectedDateTime().observe(this, cal -> {
            binding.etDate.setText(datePickerHelper.formatDate(cal));
            binding.etTime.setText(datePickerHelper.formatTime(cal));
        });
    }

    /**
     * Configura los listeners de los botones y campos de texto
     */
    private void setupListeners() {

        binding.btnGuide.setOnClickListener(v -> openExpenseGuide());

        binding.btnBack.setOnClickListener(v -> {
            finish();
            AnimationHelper.applyTransition(this, false, R.anim.slide_in_left, R.anim.slide_out_right);
        });

        binding.toggleType.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                viewModel.setIsExpense(checkedId == R.id.btnExpense);
            }
        });


        binding.ivScrollIndicatorLeft.setOnClickListener(v -> {
            if (binding.rvCategories.canScrollHorizontally(-1)) {
                binding.rvCategories.smoothScrollBy(-binding.rvCategories.getWidth(), 0);
            }
        });

        binding.ivScrollIndicatorRight.setOnClickListener(v -> {
            if (binding.rvCategories.canScrollHorizontally(1)) {
                binding.rvCategories.smoothScrollBy(binding.rvCategories.getWidth(), 0);
            }
        });
        // Botón guardar
        binding.btnSaveExpense.setOnClickListener(v -> {
            AnimationHelper.applyScaleAnimation(v);
            viewModel.saveExpense();
        });

        // Descripción
        binding.etDescription.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                viewModel.updateDescription(s.toString());
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {}
        });

        binding.etDescription.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                binding.contentScroll.post(this::keepDescriptionVisible);
            }
        });

        binding.contentScroll.addOnLayoutChangeListener((v, left, top, right, bottom,
                                                         oldLeft, oldTop, oldRight, oldBottom) -> {
            if (binding.etDescription.hasFocus()
                    && (bottom - top) != (oldBottom - oldTop)) {
                binding.contentScroll.post(this::keepDescriptionVisible);
            }
        });

        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, windowInsets) -> {
            if (windowInsets.getInsets(WindowInsetsCompat.Type.ime()).bottom > 0
                    && binding.etDescription.hasFocus()) {
                binding.contentScroll.post(this::keepDescriptionVisible);
            }
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(binding.getRoot());

        // Asegurar que el teclado numérico se muestra al hacer focus en el importe
        binding.etAmount.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                AnimationHelper.applyScaleAnimation(binding.cardAmount);
            }
        });
    }

    private void keepDescriptionVisible() {
        if (binding == null || !binding.etDescription.hasFocus()) {
            return;
        }

        Rect descriptionBounds = new Rect();
        binding.etDescription.getDrawingRect(descriptionBounds);
        binding.contentScroll.requestChildRectangleOnScreen(
                binding.etDescription, descriptionBounds, true);
    }

    /**
     * Configura los observadores de LiveData
     */
    private void setupObservers() {
        // Observar cuando se guarda el gasto
        viewModel.getExpenseSaved().observe(this, saved -> {
            if (saved != null && saved) {
                boolean isExpense = viewModel.getIsExpense().getValue() != null && viewModel.getIsExpense().getValue();
                int messageRes = isExpense ? R.string.expense_saved_ok : R.string.income_saved_ok;
                Toast.makeText(this, messageRes, Toast.LENGTH_SHORT).show();
                // Limpiar el estado en el ViewModel para que no se dispare otra vez
                viewModel.consumeExpenseSavedEvent();

                Achievement achievement = gamificationViewModel.getAchievementUnlocked().getValue();
                if (achievement != null) {
                    gamificationViewModel.consumeAchievementUnlockedEvent();
                    AchievementUnlockHelper.showUnlockDialog(this, achievement, () -> {
                        finish();
                        AnimationHelper.applyTransition(this, false, R.anim.slide_in_left, R.anim.slide_out_right);
                    });
                } else {
                    finish();
                    AnimationHelper.applyTransition(this, false, R.anim.slide_in_left, R.anim.slide_out_right);
                }
            }
        });

        // Observar errores
        viewModel.getErrorMessage().observe(this, error -> {
            if (error != null && !error.isEmpty()) {
                Toast.makeText(this, error, Toast.LENGTH_SHORT).show();
                viewModel.consumeErrorMessage();
            }
        });

        // Observar Smart Reminder
        viewModel.getShowSmartReminder().observe(this, reminder -> {
            if (reminder != null) {
                showSmartReminderDialog(reminder);
            }
        });

        // Observar confirmación de gasto
        viewModel.getShowConfirmExpense().observe(this, show -> {
            if (show != null && show) {
                showConfirmExpenseDialog();
            }
        });

        // Observar gasto importante
        viewModel.getShowImportantExpense().observe(this, show -> {
            if (show != null && show) {
                showImportantExpenseDialog();
            }
        });

        viewModel.getShowHousingExpenseDialog().observe(this, show -> {
            if (show != null && show) {
                showHousingExpenseDialog();
            }
        });

        // Observar tipo de transacción (Gasto o Ingreso)
        viewModel.getIsExpense().observe(this, isExpense -> {
            boolean isEditMode = getIntent().getLongExtra("expense_id", -1) != -1;
            
            if (isExpense) {
                binding.toggleType.check(R.id.btnExpense);
                binding.tvAmountLabel.setText(R.string.expense_amount);
                
                if (isEditMode) {
                    binding.tvTitle.setText(R.string.edit_expense);
                    binding.btnSaveExpense.setText(R.string.save_changes);
                } else {
                    binding.tvTitle.setText(R.string.add_expense_title);
                    binding.btnSaveExpense.setText(R.string.add_expense);
                }
            } else {
                binding.toggleType.check(R.id.btnIncome);
                binding.tvAmountLabel.setText(R.string.income_amount);
                
                if (isEditMode) {
                    binding.tvTitle.setText(R.string.edit_income);
                    binding.btnSaveExpense.setText(R.string.save_changes);
                } else {
                    binding.tvTitle.setText(R.string.add_income);
                    binding.btnSaveExpense.setText(R.string.add_income);
                }
            }
        });
    }

    /**
     * Aplica animaciones iniciales
     */
    private void applyAnimations() {
        AnimationHelper.fadeIn(binding.cardAmount);
        AnimationHelper.slideInRight(binding.rvCategories);
    }

    @Override
    protected void onResume() {
        super.onResume();
        scheduleExpenseGuideOffer();
    }

    /**
     * Programa la oferta de la guía de gastos
     */
    private void scheduleExpenseGuideOffer() {
        if (!isExpenseGuideOfferNeeded()) {
            return;
        }
        if (expenseGuidePromptScheduled) {
            return;
        }
        expenseGuidePromptScheduled = true;
        handler.postDelayed(expenseGuideOfferRunnable, 700);
    }

    /**
     * Determina si es necesario ofrecer la guía de gastos al usuario.
     * @return true si el usuario no ha visto la guía y está creando un nuevo gasto, false en caso contrario.
     */
    private boolean isExpenseGuideOfferNeeded() {
        return getIntent().getLongExtra("expense_id", -1) == -1
                && !SharedPrefsManager.getInstance(this).wasExpenseGuideOffered();
    }

    /**
     * Ofrece la guía de gastos si es necesario.
     */
    private void offerExpenseGuideIfNeeded() {
        expenseGuidePromptScheduled = false;
        if (isFinishing() || isDestroyed()
                || !getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)
                || !isExpenseGuideOfferNeeded()) {
            return;
        }

        hideExpenseKeyboard();
        expenseGuideOfferDialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.expense_guide_offer_title)
                .setMessage(R.string.expense_guide_offer_message)
                .setNegativeButton(R.string.tour_later, (dialog, which) -> restoreExpenseKeyboard())
                .setPositiveButton(R.string.tour_start, (dialog, which) -> launchExpenseGuide())
                .setOnCancelListener(dialog -> restoreExpenseKeyboard())
                .setOnDismissListener(dialog -> {
                    if (!isChangingConfigurations()) {
                        SharedPrefsManager.getInstance(this).setExpenseGuideOffered(true);
                    }
                })
                .create();
        expenseGuideOfferDialog.show();
    }

    /**
     * Abre la guía de gastos.
     */
    private void openExpenseGuide() {
        handler.removeCallbacks(expenseGuideOfferRunnable);
        expenseGuidePromptScheduled = false;
        SharedPrefsManager.getInstance(this).setExpenseGuideOffered(true);
        launchExpenseGuide();
    }

    /**
     * Lanza la guía de gastos mostrando los pasos interactivos.
     */
    private void launchExpenseGuide() {
        if (binding == null || isFinishing() || isDestroyed()) {
            return;
        }
        hideExpenseKeyboard();
        binding.getRoot().postDelayed(() -> {
            if (binding == null || isFinishing() || isDestroyed()) {
                return;
            }

            List<CoachMarkOverlay.Step> steps = new ArrayList<>();
            steps.add(new CoachMarkOverlay.Step(
                    binding.toggleType,
                    R.string.expense_guide_type_title,
                    R.string.expense_guide_type_description));
            steps.add(new CoachMarkOverlay.Step(
                    binding.cardAmount,
                    R.string.expense_guide_amount_title,
                    R.string.expense_guide_amount_description));
            if (Boolean.TRUE.equals(viewModel.getIsExpense().getValue())) {
                steps.add(new CoachMarkOverlay.Step(
                        binding.rvCategories,
                        R.string.expense_guide_category_title,
                        R.string.expense_guide_category_description));
            }
            steps.add(new CoachMarkOverlay.Step(
                    binding.etDescription,
                    R.string.expense_guide_description_title,
                    R.string.expense_guide_description_text));
            steps.add(new CoachMarkOverlay.Step(
                    binding.dateTimeFields,
                    R.string.expense_guide_datetime_title,
                    R.string.expense_guide_datetime_description));
            steps.add(new CoachMarkOverlay.Step(
                    binding.btnSaveExpense,
                    R.string.expense_guide_save_title,
                    R.string.expense_guide_save_description));

            CoachMarkOverlay.show(this, binding.contentScroll, this::restoreExpenseKeyboard,
                    steps.toArray(new CoachMarkOverlay.Step[0]));
        }, 250);
    }

    /**
     * Oculta el teclado del importe si está visible.
     */
    private void hideExpenseKeyboard() {
        if (binding == null) {
            return;
        }
        binding.etAmount.removeCallbacks(showAmountKeyboardRunnable);
        InputMethodManager inputMethodManager =
                (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (inputMethodManager != null) {
            inputMethodManager.hideSoftInputFromWindow(binding.etAmount.getWindowToken(), 0);
        }
    }

    /**
     * Restaura el teclado del importe.
     */
    private void restoreExpenseKeyboard() {
        if (binding == null || isFinishing() || isDestroyed()) {
            return;
        }
        binding.etAmount.requestFocus();
        binding.etAmount.removeCallbacks(showAmountKeyboardRunnable);
        binding.etAmount.postDelayed(showAmountKeyboardRunnable, 200);
    }

    /**
     * Muestra el teclado del importe.
     */
    private void showAmountKeyboard() {
        if (binding == null || isFinishing() || isDestroyed()) {
            return;
        }
        InputMethodManager inputMethodManager =
                (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (inputMethodManager != null) {
            inputMethodManager.showSoftInput(binding.etAmount, InputMethodManager.SHOW_IMPLICIT);
        }
    }

    /**
     * Muestra el diálogo de Smart Reminder (Recordatorio Inteligente)
     */
    private void showSmartReminderDialog(SmartReminder reminder) {
        if (smartReminderDialog != null && smartReminderDialog.isShowing()) {
            smartReminderDialog.dismiss();
        }

        smartReminderDialog = new Dialog(this);
        smartReminderDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        smartReminderDialog.setCancelable(false);

        // Inflar el layout con Data Binding
        DialogSmartReminderBinding dialogBinding = DataBindingUtil.inflate(
                getLayoutInflater(),
                R.layout.dialog_smart_reminder,
                null,
                false
        );

        dialogBinding.setReminder(reminder);
        dialogBinding.setLifecycleOwner(this);
        smartReminderDialog.setContentView(dialogBinding.getRoot());

        // Configurar ventana del diálogo
        Window window = smartReminderDialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        // Configurar botones
        dialogBinding.btnAdjust.setOnClickListener(v -> {
            smartReminderDialog.dismiss();
            viewModel.deleteCurrentExpenseIfAny();
            viewModel.resetDialogStates();
        });

        dialogBinding.btnConfirm.setOnClickListener(v -> {
            smartReminderDialog.dismiss();
            viewModel.resetDialogStates();
            viewModel.saveExpenseDirectly();
        });

        smartReminderDialog.show();
    }

    /**
     * Muestra el diálogo de confirmación de gasto (Intervención suave)
     */
    private void showConfirmExpenseDialog() {
        if (confirmExpenseDialog != null && confirmExpenseDialog.isShowing()) {
            confirmExpenseDialog.dismiss();
        }

        confirmExpenseDialog = new Dialog(this);
        confirmExpenseDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        confirmExpenseDialog.setCancelable(false);

        // Inflar el layout con Data Binding
        DialogConfirmExpenseBinding dialogBinding = DataBindingUtil.inflate(
                getLayoutInflater(),
                R.layout.dialog_confirm_expense,
                null,
                false
        );

        // Configurar datos
        dialogBinding.setViewModel(viewModel);
        dialogBinding.setLifecycleOwner(this);

        confirmExpenseDialog.setContentView(dialogBinding.getRoot());

        // Configurar ventana del diálogo
        Window window = confirmExpenseDialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        // Configurar botones
        dialogBinding.btnCancel.setOnClickListener(v -> {
            confirmExpenseDialog.dismiss();
            viewModel.resetDialogStates();
        });

        dialogBinding.btnConfirmExpense.setOnClickListener(v -> {
            confirmExpenseDialog.dismiss();
            viewModel.resetDialogStates();
            viewModel.saveExpenseDirectly();
        });

        confirmExpenseDialog.show();
    }

    /**
     * Muestra el diálogo de gasto importante
     */
    private void showImportantExpenseDialog() {
        if (importantExpenseDialog != null && importantExpenseDialog.isShowing()) {
            importantExpenseDialog.dismiss();
        }

        importantExpenseDialog = new Dialog(this);
        importantExpenseDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        importantExpenseDialog.setCancelable(false);

        // Inflar el layout con Data Binding
        DialogImportantExpenseBinding dialogBinding = DataBindingUtil.inflate(
                getLayoutInflater(),
                R.layout.dialog_important_expense,
                null,
                false
        );

        // Configurar datos
        dialogBinding.setViewModel(viewModel);
        dialogBinding.setLifecycleOwner(this);

        importantExpenseDialog.setContentView(dialogBinding.getRoot());

        // Configurar ventana del diálogo
        Window window = importantExpenseDialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        // Configurar botones
        dialogBinding.btnBuyAnyway.setOnClickListener(v -> {
            importantExpenseDialog.dismiss();
            viewModel.resetDialogStates();
            viewModel.saveExpenseDirectly();
        });

        dialogBinding.btnThinkAboutIt.setOnClickListener(v -> {
            importantExpenseDialog.dismiss();
            viewModel.deleteCurrentExpenseIfAny();
            viewModel.resetDialogStates();
        });


        importantExpenseDialog.show();
    }


    /**
     * Muestra diálogo específico para gastos de vivienda
     */
    private void showHousingExpenseDialog() {
        if (housingExpenseDialog != null && housingExpenseDialog.isShowing()) {
            housingExpenseDialog.dismiss();
        }

        housingExpenseDialog = new Dialog(this);
        housingExpenseDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        housingExpenseDialog.setCancelable(false);

        // Obtener el tipo de gasto
        String expenseType = viewModel.getHousingExpenseType().getValue();
        if (expenseType == null) expenseType = "vivienda";

        // Crear binding con datos
        DialogHousingExpenseBinding dialogBinding = DataBindingUtil.inflate(
                getLayoutInflater(),
                R.layout.dialog_housing_expense,  // Nuevo layout
                null,
                false
        );

        // Pasar datos al diálogo
        dialogBinding.setExpenseType(expenseType);
        dialogBinding.setViewModel(viewModel);
        dialogBinding.setLifecycleOwner(this);

        housingExpenseDialog.setContentView(dialogBinding.getRoot());

        Window window = housingExpenseDialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        // Botón: Sí, es necesario
        dialogBinding.btnYesNecessary.setOnClickListener(v -> {
            housingExpenseDialog.dismiss();
            viewModel.handleHousingExpenseResponse(true); // Guardar directamente
        });

        // Botón: No, quiero revisarlo
        dialogBinding.btnNoReview.setOnClickListener(v -> {
            housingExpenseDialog.dismiss();
            viewModel.handleHousingExpenseResponse(false); // Dejar que el usuario revise el formulario
        });

        housingExpenseDialog.show();
    }

    /**
     * Detecta toques fuera de los EditText para ocultar el teclado.
     */
    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (ev.getAction() == MotionEvent.ACTION_DOWN) {
            View v = getCurrentFocus();
            if (v instanceof android.widget.EditText) {
                Rect outRect = new Rect();
                v.getGlobalVisibleRect(outRect);
                if (!outRect.contains((int) ev.getRawX(), (int) ev.getRawY())) {
                    v.clearFocus();
                    InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
                    if (imm != null) {
                        imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
                    }
                }
            }
        }
        return super.dispatchTouchEvent(ev);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (binding != null) {
            binding.etAmount.removeCallbacks(showAmountKeyboardRunnable);
        }
        if (expenseGuideOfferDialog != null && expenseGuideOfferDialog.isShowing()) {
            expenseGuideOfferDialog.dismiss();
        }
        super.onDestroy();

        // Cerrar diálogos si están abiertos
        if (smartReminderDialog != null && smartReminderDialog.isShowing()) {
            smartReminderDialog.dismiss();
        }
        if (confirmExpenseDialog != null && confirmExpenseDialog.isShowing()) {
            confirmExpenseDialog.dismiss();
        }
        if (importantExpenseDialog != null && importantExpenseDialog.isShowing()) {
            importantExpenseDialog.dismiss();
        }
    }
}
