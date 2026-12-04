package asunfdiez.com.equilibra.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import asunfdiez.com.equilibra.R;
import asunfdiez.com.equilibra.databinding.ActivitySoftInterventionBinding;
import asunfdiez.com.equilibra.models.FinancialData;
import asunfdiez.com.equilibra.models.InterventionMessage;
import asunfdiez.com.equilibra.utils.AnimationHelper;
import asunfdiez.com.equilibra.utils.ExpenseListDialog;
import asunfdiez.com.equilibra.viewmodels.SoftInterventionViewModel;

/**
 * Actividad diseñada para proporcionar una "intervención suave" al usuario.
 * 
 * <p>Se activa cuando se detectan patrones de gasto inusuales o elevados. Muestra alertas 
 * amigables, estadísticas rápidas y ofrece alternativas o consejos personalizados para 
 * ayudar al usuario a retomar el control de sus finanzas sin ser intrusivo.</p>
 */

public class SoftInterventionActivity extends AppCompatActivity {

    // Vinculación de Vistas (View Binding)
    private ActivitySoftInterventionBinding binding;
    
    // Modelo de Vista (ViewModel)
    private SoftInterventionViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySoftInterventionBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(SoftInterventionViewModel.class);

        setupToolbar();
        setupObservers();
        setupListeners();
        handleBackPressed();
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
    }

    private void setupObservers() {
        // Observar datos financieros
        viewModel.getFinancialData().observe(this, data -> {
            binding.tvExpenseAmount.setText(String.format("%,.2f €", data.expenses));
            int percentage = (int) Math.round(data.percentage);
            binding.tvExpensePercentage.setText(data.income > 0 ?
                    percentage + "% de tu presupuesto mensual" : "No hay datos de ingresos");

            AnimationHelper.animateProgressBar(binding.progressExpense, percentage);
            updateFirstSuggestion(data);
        });


        viewModel.getSecondFinancialData().observe(this, data -> {
            updateSecondSuggestion(data);
        });

        // Observar mensajes de intervención
        viewModel.getInterventionMessage().observe(this, message -> {
            if (message != null) {
                binding.tvInterventionTitle.setText(message.getTitle());
                binding.tvInterventionSubtitle.setText(message.getMessage());
                updateUIBySeverity(message);
            }
        });

        viewModel.getErrorMessage().observe(this, error -> {
            if (error != null) {
                Toast.makeText(this, error, Toast.LENGTH_SHORT).show();
                viewModel.clearErrorMessage();
            }
        });
    }

    private void updateFirstSuggestion(FinancialData data) {
        if (data.topCategory != null && !data.topCategory.isEmpty()) {
            binding.tvSuggestion1Title.setText(getString(R.string.suggestion_review_category, data.topCategory));
            binding.tvSuggestion1Description.setText(getString(R.string.total_expense_in_category, data.topCategoryAmount) );
        }
    }

    private void updateSecondSuggestion(FinancialData data) {
        if (data.topCategory != null && !data.topCategory.isEmpty()) {
            binding.tvSuggestion2Title.setText(getString(R.string.suggestion_review_category, data.topCategory));
            binding.tvSuggestion2Description.setText(getString(R.string.total_expense_in_category, data.topCategoryAmount) );
        }
    }

    private void updateUIBySeverity(InterventionMessage message) {
        int colorRes = switch (message.getSeverity()) {
            case "high" -> R.color.error;
            case "medium" -> R.color.accent;
            default -> R.color.warning;
        };
        binding.ivInterventionIcon.setColorFilter(getColor(colorRes));
        AnimationHelper.applyScaleAnimation(binding.ivInterventionIcon);
    }

    private void setupListeners() {
        binding.toolbar.setNavigationOnClickListener(v -> closeActivity());
        binding.btnDismiss.setOnClickListener(v -> closeActivity());
        binding.tvSuggestion1Title.setOnClickListener(v ->
                showCategoryExpenses(viewModel.getFinancialData().getValue()));
        binding.tvSuggestion2Title.setOnClickListener(v ->
                showCategoryExpenses(viewModel.getSecondFinancialData().getValue()));

        binding.btnViewDetails.setOnClickListener(v -> {
            viewModel.markAsSeen();
            navigateTo(AnalysisActivity.class, "highlight_expenses", true);
        });

        binding.btnAdjustBudget.setOnClickListener(v -> {
            viewModel.markAsSeen();
            navigateTo(SettingsActivity.class, "show_budget_settings", true);
        });
    }

    private void showCategoryExpenses(FinancialData data) {
        if (data == null || data.topCategory == null || data.topCategory.isEmpty()) return;

        String title = getString(R.string.expenses_list_dialog_title, data.topCategory);
        viewModel.loadExpensesForCategory(data.topCategory).observe(this, expenses ->
                ExpenseListDialog.show(this, title, expenses));
    }

    private void handleBackPressed() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                closeActivity();
            }
        });
    }

    private void closeActivity() {
        viewModel.markAsSeen();
        finish();
        AnimationHelper.applyTransition(this, false, R.anim.fade_in, R.anim.fade_out);
    }

    private void navigateTo(Class<?> cls, String extraKey, boolean extraValue) {
        Intent intent = new Intent(this, cls);
        intent.putExtra(extraKey, extraValue);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onResume() {
        super.onResume();
        viewModel.loadData();
    }
}
