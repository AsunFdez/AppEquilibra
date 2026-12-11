package asunfdiez.com.equilibra.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.databinding.DataBindingUtil;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.highlight.Highlight;
import com.github.mikephil.charting.listener.OnChartValueSelectedListener;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

import asunfdiez.com.equilibra.R;
import asunfdiez.com.equilibra.databinding.ActivityAnalysisBinding;
import asunfdiez.com.equilibra.databinding.BottomNavigationBinding;
import asunfdiez.com.equilibra.models.AnalysisState;
import asunfdiez.com.equilibra.models.CategoryAnalysis;
import asunfdiez.com.equilibra.models.ExpenseWithCategory;
import asunfdiez.com.equilibra.utils.AnimationHelper;
import asunfdiez.com.equilibra.utils.BottomNavigationHandler;
import asunfdiez.com.equilibra.utils.CoachMarkOverlay;
import asunfdiez.com.equilibra.utils.Constants;
import asunfdiez.com.equilibra.utils.ExpenseListDialog;
import asunfdiez.com.equilibra.utils.SharedPrefsManager;
import asunfdiez.com.equilibra.utils.SystemBarInsets;
import asunfdiez.com.equilibra.viewmodels.AnalysisViewModel;

/**
 * Actividad que proporciona análisis visuales y estadísticos de los gastos.
 * 
 * <p>Esta clase utiliza la librería MPAndroidChart para mostrar gráficos de barras y de pastel
 * que representan la distribución de los gastos por categoría y su evolución temporal. 
 * Permite al usuario visualizar su comportamiento financiero de forma intuitiva.</p>
 */
public class AnalysisActivity extends AppCompatActivity implements BottomNavigationHandler {

    // Vinculación de Datos (Data Binding)
    private ActivityAnalysisBinding binding;
    
    // Modelo de Vista (ViewModel)
    private AnalysisViewModel viewModel;

    private final NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("es", "ES"));

    private final Handler handler = new Handler();
    private AlertDialog analysisGuideOfferDialog;
    private boolean analysisGuidePromptScheduled;
    private boolean hasResumedOnce;
    private final Runnable analysisGuideOfferRunnable = this::offerAnalysisGuideIfNeeded;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAnalysisBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        SystemBarInsets.apply(this, binding.getRoot(), R.id.headerSection);

        viewModel = new ViewModelProvider(this).get(AnalysisViewModel.class);
        binding.setViewModel(viewModel);
        binding.setLifecycleOwner(this);
        setupBottomNavigation();

        setupUI();
        setupChartListeners();
        setObservers();
    }

    private void setupUI() {
        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnGuide.setOnClickListener(v -> openAnalysisGuide());

        binding.btnComparativeAnalysis.setOnClickListener(v -> {
            Intent intent = new Intent(this, ComparativeAnalysisActivity.class);
            startActivity(intent);
        });

        binding.togglePeriod.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                viewModel.setPeriod(checkedId == R.id.btnWeekly);
            }
        });

        viewModel.getPeriodOptions().observe(this, options -> {
            ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                    android.R.layout.simple_spinner_item, options);
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            binding.spinnerPeriod.setAdapter(adapter);
        });

        viewModel.getSelectedPeriodIndex().observe(this, index -> {
            if (binding.spinnerPeriod.getSelectedItemPosition() != index) {
                binding.spinnerPeriod.setSelection(index);
            }
        });

        binding.spinnerPeriod.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                viewModel.selectPeriod(position);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void setObservers() {
        viewModel.getAnalysisState().observe(this, state -> {
            if (state != null) {
                updateSummaryCards(state.totalExpenses, state.savings);
            }
        });

        viewModel.getExpenseListError().observe(this, error -> {
            if (error != null) {
                Toast.makeText(this, error, Toast.LENGTH_SHORT).show();
                viewModel.clearExpenseListError();
            }
        });
    }

    private void setupChartListeners() {
        binding.cardPieChart.pieChart.setOnChartValueSelectedListener(new OnChartValueSelectedListener() {
            @Override
            public void onValueSelected(Entry entry, Highlight highlight) {
                if (!(entry.getData() instanceof CategoryAnalysis)) return;

                AnalysisState state = viewModel.getAnalysisState().getValue();
                CategoryAnalysis category = (CategoryAnalysis) entry.getData();
                List<CategoryAnalysis> entries = state != null ? state.pieEntries : null;
                showExpenses(
                        viewModel.loadExpensesForPieCategory(category, entries),
                        getString(R.string.expenses_list_dialog_title, category.getCategory()));
            }

            @Override
            public void onNothingSelected() {
            }
        });

        binding.cardBarChart.barChart.setOnChartValueSelectedListener(new OnChartValueSelectedListener() {
            @Override
            public void onValueSelected(Entry entry, Highlight highlight) {
                int index = Math.round(highlight.getX());
                String label = viewModel.getUnabbreviatedBarPeriodLabel(index);
                showExpenses(
                        viewModel.loadExpensesForBarIndex(index),
                        getString(R.string.expenses_period_dialog_title, label));
            }

            @Override
            public void onNothingSelected() {
            }
        });
    }

    private void showExpenses(LiveData<List<ExpenseWithCategory>> expenses, String title) {
        Observer<List<ExpenseWithCategory>> observer = new Observer<List<ExpenseWithCategory>>() {
            @Override
            public void onChanged(List<ExpenseWithCategory> result) {
                if (result == null) return;
                expenses.removeObserver(this);
                ExpenseListDialog.show(AnalysisActivity.this, title, result);
            }
        };
        expenses.observe(this, observer);
    }

    private void updateSummaryCards(double expenses, double savings) {
        binding.cardExpenses.tvSummaryValue.setText(currencyFormat.format(expenses));
        binding.cardExpenses.tvSummaryLabel.setText(R.string.label_expenses);
        binding.cardExpenses.ivSummaryIcon.setImageResource(R.drawable.ic_ana_chart_column_decreasing);
        binding.cardExpenses.ivSummaryIcon.setColorFilter(ContextCompat.getColor(this, R.color.red));

        binding.cardSavings.tvSummaryValue.setText(currencyFormat.format(savings));
        binding.cardSavings.tvSummaryLabel.setText(R.string.label_saved);
        binding.cardSavings.ivSummaryIcon.setImageResource(R.drawable.ic_nav_trending_up);
        binding.cardSavings.ivSummaryIcon.setColorFilter(ContextCompat.getColor(this, R.color.primary));
    }

    private void setupBottomNavigation() {
        if (binding.bottomNav != null) {
            BottomNavigationBinding navBinding = DataBindingUtil.getBinding(binding.bottomNav.bottomNavigation);
            if (navBinding != null) {
                navBinding.setActiveTab("analysis");
                navBinding.setHandler(this);
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (viewModel != null && hasResumedOnce) {
            viewModel.loadData();
        }
        hasResumedOnce = true;
        scheduleAnalysisGuideOffer();
    }

    private void scheduleAnalysisGuideOffer() {
        SharedPrefsManager prefsManager = SharedPrefsManager.getInstance(this);
        if (analysisGuidePromptScheduled || prefsManager.wasAnalysisGuideOffered()) {
            return;
        }
        analysisGuidePromptScheduled = true;
        handler.postDelayed(analysisGuideOfferRunnable, 700);
    }

    private void offerAnalysisGuideIfNeeded() {
        analysisGuidePromptScheduled = false;
        if (isFinishing() || isDestroyed()
                || !getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)) {
            return;
        }

        SharedPrefsManager prefsManager = SharedPrefsManager.getInstance(this);
        if (prefsManager.wasAnalysisGuideOffered()) {
            return;
        }

        analysisGuideOfferDialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.analysis_guide_offer_title)
                .setMessage(R.string.analysis_guide_offer_message)
                .setNegativeButton(R.string.tour_later, null)
                .setPositiveButton(R.string.tour_start, (dialog, which) -> showAnalysisGuide())
                .setOnDismissListener(dialog -> {
                    if (!isChangingConfigurations()) {
                        prefsManager.setAnalysisGuideOffered(true);
                    }
                })
                .create();
        analysisGuideOfferDialog.show();
    }

    private void openAnalysisGuide() {
        handler.removeCallbacks(analysisGuideOfferRunnable);
        analysisGuidePromptScheduled = false;
        SharedPrefsManager.getInstance(this).setAnalysisGuideOffered(true);
        showAnalysisGuide();
    }

    private void showAnalysisGuide() {
        if (binding == null || isFinishing() || isDestroyed()) {
            return;
        }
        CoachMarkOverlay.show(this, binding.contentScroll,
                new CoachMarkOverlay.Step(
                        binding.togglePeriod,
                        R.string.analysis_guide_period_title,
                        R.string.analysis_guide_period_description),
                new CoachMarkOverlay.Step(
                        binding.periodSelector,
                        R.string.analysis_guide_range_title,
                        R.string.analysis_guide_range_description),
                new CoachMarkOverlay.Step(
                        binding.summaryCardsRow,
                        R.string.analysis_guide_summary_title,
                        R.string.analysis_guide_summary_description),
                new CoachMarkOverlay.Step(
                        binding.wellbeingProgress.getRoot(),
                        R.string.analysis_guide_wellbeing_title,
                        R.string.analysis_guide_wellbeing_description),
                new CoachMarkOverlay.Step(
                        binding.cardPieChart.pieChart.getVisibility() == View.VISIBLE
                                ? binding.cardPieChart.pieChart
                                : binding.cardPieChart.getRoot(),
                        R.string.analysis_guide_categories_title,
                        R.string.analysis_guide_categories_description),
                new CoachMarkOverlay.Step(
                        binding.cardBarChart.getRoot(),
                        R.string.analysis_guide_trend_title,
                        R.string.analysis_guide_trend_description),
                new CoachMarkOverlay.Step(
                        binding.btnComparativeAnalysis,
                        R.string.analysis_guide_compare_title,
                        R.string.analysis_guide_compare_description));
    }

    @Override
    public void onHomeClick() {
        navigateTo(MainActivity.class);
    }

    @Override
    public void onAnalysisClick() {
        binding.contentScroll.smoothScrollTo(0, 0);
    }

    @Override
    public void onAddExpenseClick(View v) {
        AnimationHelper.animateFABPress(v);
        handler.postDelayed(() -> navigateTo(AddExpenseActivity.class), Constants.FAB_ANIM_DURATION + 50);
    }

    @Override
    public void onAchievementsClick() {
        navigateTo(AchievementsActivity.class);
    }

    @Override
    public void onSettingsClick() {
        navigateTo(SettingsActivity.class);
    }

    private void navigateTo(Class<?> activityClass) {
        Intent intent = new Intent(this, activityClass);
        startActivity(intent);
        AnimationHelper.transitionFade(this);
        if (activityClass != AddExpenseActivity.class) {
            finish();
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (analysisGuideOfferDialog != null && analysisGuideOfferDialog.isShowing()) {
            analysisGuideOfferDialog.dismiss();
        }
        super.onDestroy();
        binding = null;
    }
}
