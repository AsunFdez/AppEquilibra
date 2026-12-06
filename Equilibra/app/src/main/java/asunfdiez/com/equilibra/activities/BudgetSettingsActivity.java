package asunfdiez.com.equilibra.activities;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AnimationUtils;
import android.view.inputmethod.InputMethodManager;
import android.graphics.Rect;
import android.widget.LinearLayout;
import android.widget.PopupWindow;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.databinding.DataBindingUtil;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import asunfdiez.com.equilibra.R;
import asunfdiez.com.equilibra.databinding.ActivityBudgetSettingsBinding;
import asunfdiez.com.equilibra.databinding.ItemSelectorPopupBinding;
import asunfdiez.com.equilibra.models.Budget;
import asunfdiez.com.equilibra.utils.AchievementUnlockHelper;
import asunfdiez.com.equilibra.utils.AnimationHelper;
import asunfdiez.com.equilibra.utils.CoachMarkOverlay;
import asunfdiez.com.equilibra.utils.DecimalSeparatorWatcher;
import asunfdiez.com.equilibra.utils.SharedPrefsManager;
import asunfdiez.com.equilibra.viewmodels.BudgetSettingsViewModel;
import asunfdiez.com.equilibra.viewmodels.GamificationViewModel;

/**
 * Actividad para la configuración y gestión de presupuestos financieros.
 * 
 * <p>Permite al usuario establecer límites de gasto mensuales, seleccionar la moneda 
 * de la aplicación y gestionar su presupuesto actual. Utiliza Data Binding para 
 * sincronizar los valores ingresados con el ViewModel y el repositorio de datos.</p>
 */
public class BudgetSettingsActivity extends AppCompatActivity {

    // Vinculación de Datos (Data Binding)
    private ActivityBudgetSettingsBinding binding;

    // Modelo de Vista (ViewModel)
    private BudgetSettingsViewModel viewModel;

    // Indicador para evitar bucles infinitos en los observadores de texto
    private boolean isUpdatingFromViewModel = false;
    private long currentBudgetId = 0;

    // Selector de moneda (Popup)
    private PopupWindow currencySelectorPopup;
    private AlertDialog budgetGuideOfferDialog;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean budgetGuidePromptScheduled;
    private final Runnable budgetGuideOfferRunnable = this::offerBudgetGuideIfNeeded;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Inicializar Data Binding
        binding = DataBindingUtil.setContentView(this, R.layout.activity_budget_settings);
        binding.setLifecycleOwner(this);

        // Inicializar ViewModel
        viewModel = new ViewModelProvider(this).get(BudgetSettingsViewModel.class);
        binding.setViewModel(viewModel);

        // Configurar UI
        setupToolbar();
        setupTextWatchers();
        setupListeners();
        setupObservers();

        GamificationViewModel gamificationViewModel = new ViewModelProvider(this).get(GamificationViewModel.class);
        gamificationViewModel.getAchievementUnlocked().observe(this, achievement -> {
            if (achievement != null) {
                AchievementUnlockHelper.showUnlockDialog(BudgetSettingsActivity.this, achievement, null);
                gamificationViewModel.consumeAchievementUnlockedEvent();
            }
        });

        // El botón de guardado se gestiona vía LiveData en el layout

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                finish();
                AnimationHelper.applyTransition(BudgetSettingsActivity.this, false, R.anim.slide_in_left, R.anim.slide_out_right);
            }
        });

        // Animación de entrada
        binding.getRoot().startAnimation(
                AnimationUtils.loadAnimation(this, R.anim.fade_in));
    }

    /**
     * Configura el Toolbar
     */
    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_budget_settings, menu);
        return true;
    }

    /**
     * Configura los TextWatchers para actualizar en tiempo real
     */
    private void setupTextWatchers() {
        DecimalSeparatorWatcher.applyTo(binding.etMonthlyBudget);
        // TextWatcher para presupuesto mensual
        binding.etMonthlyBudget.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                if (isUpdatingFromViewModel) return;

                String amountStr = s.toString().trim().replace(',', '.');
                if (amountStr.isEmpty()) return;

                if (viewModel.isValidAmount(amountStr)) {
                    double amount = viewModel.parseAmount(amountStr);
                    // IMPORTANTE: Solo llamar si el valor realmente ha cambiado para evitar bucles de redondeo
                    if (Math.abs(viewModel.getMonthlyAmount().getValue() - amount) > 0.001) {
                        viewModel.calculateFromMonthly(amount);
                    }
                }
            }
        });
    }

    /**
     * Configura los listeners
     */
    private void setupListeners() {
        // Switch para habilitar/deshabilitar presupuesto
        binding.cardBudgetActivate.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (buttonView.isPressed()) { // Solo si es acción del usuario
                viewModel.setBudgetEnabled(isChecked, currentBudgetId);
            }
        });

        // Selector de moneda
        binding.selectorCurrency.setOnClickListener(v -> showCurrencySelector() );

        // Botón guardar
        binding.btnSave.setOnClickListener(v -> saveBudget());
    }

    public void showCurrencySelector() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        String[] currencyModes = getResources().getStringArray(R.array.currency_codes);
        String[] currencyNames = getResources().getStringArray(R.array.currencies);

        for (int i = 0; i < currencyModes.length; i++) {
            final String currencyValue = currencyModes[i];
            ItemSelectorPopupBinding itemBinding = ItemSelectorPopupBinding.inflate(getLayoutInflater(), container, false);
            itemBinding.setText(currencyNames[i]);
            itemBinding.setSelected(currencyValue.equals(viewModel.getCurrency().getValue()));
            if (i == currencyModes.length - 1) itemBinding.divider.setVisibility(View.GONE);
            itemBinding.executePendingBindings();
            itemBinding.getRoot().setOnClickListener(v -> {
                viewModel.updateCurrency(currencyValue, currentBudgetId);
                if (currencySelectorPopup != null) currencySelectorPopup.dismiss();
            });
            container.addView(itemBinding.getRoot());
        }

        currencySelectorPopup = createPopup(container, binding.selectorCurrency);
        binding.selectorCurrency.rotateArrow(180f);
        currencySelectorPopup.setOnDismissListener(() -> binding.selectorCurrency.rotateArrow(0f));

    }
    private PopupWindow createPopup(View content, View anchor) {
        androidx.cardview.widget.CardView cardView = new androidx.cardview.widget.CardView(this);
        cardView.setRadius(getResources().getDimension(R.dimen.card_corner_radius));
        cardView.setCardElevation(12f);
        cardView.addView(content);

        PopupWindow popup = new PopupWindow(this);
        popup.setContentView(cardView);
        popup.setWidth(anchor.getWidth());
        popup.setHeight(ViewGroup.LayoutParams.WRAP_CONTENT);
        popup.setFocusable(true);
        popup.setOutsideTouchable(true);
        popup.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));

        popup.showAsDropDown(anchor, 0, 10);
        return popup;
    }


    /**
     * Configura los observadores
     */
    private void setupObservers() {
        // Observar presupuesto activo
        viewModel.getBudget().observe(this, budget -> {

            if (budget != null) {
                currentBudgetId = budget.getId();
                isUpdatingFromViewModel = true; // Bloqueamos los textwatchers
                // Solo actualizamos el texto si el campo NO tiene el foco
                // (es decir, viene de la DB, no del teclado del usuario)
                if (!binding.etMonthlyBudget.hasFocus()) {
                    binding.etMonthlyBudget.setText(
                            String.format("%.2f", budget.getMonthlyBudget()));
                }
                binding.etWeeklyBudget.setText(String.format("%.2f", budget.getWeeklyBudget()));
                binding.etDailyBudget.setText(String.format("%.2f", budget.getDailyBudget()));

                binding.setBudget(budget);
                isUpdatingFromViewModel = false;
            }
        });

        // Observar estado de guardado
        viewModel.getIsSaving().observe(this, isSaving -> {
            if (isSaving) {
                binding.btnSave.setText(R.string.saving);
            } else {
                binding.btnSave.setText(R.string.save);
            }
        });

        // Observar mensajes
        viewModel.getSaveMessage().observe(this, message -> {
            if (message != null && !message.isEmpty()) {
                Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_SHORT).show();
            }
        });

        // Observar símbolo de moneda
        viewModel.getCurrencySymbol().observe(this, symbol -> {
            binding.tvCurrencySymbolMonthly.setText(symbol);
            binding.tvCurrencySymbolWeekly.setText(symbol);
            binding.tvCurrencySymbolDaily.setText(symbol);
        });

        viewModel.getMonthlyAmount().observe(this, amount -> {
            if (isUpdatingFromViewModel) return;
            
            // Verificamos si el valor mostrado es diferente al nuevo (considerando precisión)
            String currentText = binding.etMonthlyBudget.getText().toString().replace(',', '.');
            double currentVal = viewModel.parseAmount(currentText);
            
            if (Math.abs(currentVal - amount) > 0.001 && !binding.etMonthlyBudget.hasFocus()) {
                isUpdatingFromViewModel = true;
                binding.etMonthlyBudget.setText(String.format("%.2f", amount));
                isUpdatingFromViewModel = false;
            }
        });

        viewModel.getWeeklyAmount().observe(this, amount -> {
            if (isUpdatingFromViewModel) return;
            isUpdatingFromViewModel = true;
            binding.etWeeklyBudget.setText(String.format("%.2f", amount));
            isUpdatingFromViewModel = false;
        });

        viewModel.getDailyAmount().observe(this, amount -> {
            if (isUpdatingFromViewModel) return;
            isUpdatingFromViewModel = true;
            binding.etDailyBudget.setText(String.format("%.2f", amount));
            isUpdatingFromViewModel = false;
        });
    }

    /**
     * Guarda el presupuesto
     */
    private void saveBudget() {
        String monthlyStr = binding.etMonthlyBudget.getText().toString();
        String weeklyStr = binding.etWeeklyBudget.getText().toString();
        String dailyStr = binding.etDailyBudget.getText().toString();

        if (!viewModel.isValidAmount(monthlyStr)) {
            Snackbar.make(binding.getRoot(),
                    R.string.invalid_monthly_budget, Snackbar.LENGTH_SHORT).show();
            return;
        }

        double monthlyBudget = viewModel.parseAmount(monthlyStr);
        double weeklyBudget = viewModel.parseAmount(weeklyStr);
        double dailyBudget = viewModel.parseAmount(dailyStr);
        String currency = viewModel.getCurrency().getValue();

        Budget budget = new Budget();
        budget.setMonthlyBudget(monthlyBudget);
        budget.setWeeklyBudget(weeklyBudget);
        budget.setDailyBudget(dailyBudget);
        budget.setCurrency(currency);
        budget.setEnabled(binding.cardBudgetActivate.isChecked());
        viewModel.saveBudget(budget);
        binding.etMonthlyBudget.clearFocus();
    }


    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_budget_guide) {
            openBudgetGuide();
            return true;
        }
        if (item.getItemId() == android.R.id.home) {
            getOnBackPressedDispatcher().onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onResume() {
        super.onResume();
        scheduleBudgetGuideOffer();
    }

    private void scheduleBudgetGuideOffer() {
        SharedPrefsManager prefsManager = SharedPrefsManager.getInstance(this);
        if (budgetGuidePromptScheduled || prefsManager.wasBudgetGuideOffered()) {
            return;
        }
        budgetGuidePromptScheduled = true;
        handler.postDelayed(budgetGuideOfferRunnable, 700);
    }

    private void offerBudgetGuideIfNeeded() {
        budgetGuidePromptScheduled = false;
        if (isFinishing() || isDestroyed()
                || !getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)) {
            return;
        }

        SharedPrefsManager prefsManager = SharedPrefsManager.getInstance(this);
        if (prefsManager.wasBudgetGuideOffered()) {
            return;
        }

        budgetGuideOfferDialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.budget_guide_offer_title)
                .setMessage(R.string.budget_guide_offer_message)
                .setNegativeButton(R.string.tour_later, null)
                .setPositiveButton(R.string.tour_start, (dialog, which) -> showBudgetGuide())
                .setOnDismissListener(dialog -> {
                    if (!isChangingConfigurations()) {
                        prefsManager.setBudgetGuideOffered(true);
                    }
                })
                .create();
        budgetGuideOfferDialog.show();
    }

    private void openBudgetGuide() {
        handler.removeCallbacks(budgetGuideOfferRunnable);
        budgetGuidePromptScheduled = false;
        SharedPrefsManager.getInstance(this).setBudgetGuideOffered(true);
        showBudgetGuide();
    }

    private void showBudgetGuide() {
        if (binding == null || isFinishing() || isDestroyed()) {
            return;
        }
        CoachMarkOverlay.show(this, binding.contentScroll,

                new CoachMarkOverlay.Step(
                        binding.cardBudgetAmounts,
                        R.string.budget_guide_amounts_title,
                        R.string.budget_guide_amounts_description),
                new CoachMarkOverlay.Step(
                        binding.selectorCurrency,
                        R.string.budget_guide_currency_title,
                        R.string.budget_guide_currency_description),
                new CoachMarkOverlay.Step(
                        binding.btnSave,
                        R.string.budget_guide_save_title,
                        R.string.budget_guide_save_description),
                new CoachMarkOverlay.Step(
                        binding.cardBudgetActivate,
                        R.string.budget_guide_enable_title,
                        R.string.budget_guide_enable_description));
    }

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
        if (budgetGuideOfferDialog != null && budgetGuideOfferDialog.isShowing()) {
            budgetGuideOfferDialog.dismiss();
        }
        super.onDestroy();
        binding = null;
    }
}
