package asunfdiez.com.equilibra.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.animation.AnimationUtils;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.databinding.DataBindingUtil;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import asunfdiez.com.equilibra.R;
import asunfdiez.com.equilibra.adapters.AchievementAdapter;
import asunfdiez.com.equilibra.databinding.ActivityAchievementsBinding;
import asunfdiez.com.equilibra.databinding.BottomNavigationBinding;
import asunfdiez.com.equilibra.models.Achievement;
import asunfdiez.com.equilibra.models.UserProfile;
import asunfdiez.com.equilibra.models.XPAuditLog;
import asunfdiez.com.equilibra.repositories.UserProfileRepository;
import asunfdiez.com.equilibra.repositories.XPAuditLogRepository;
import asunfdiez.com.equilibra.utils.AnimationHelper;
import asunfdiez.com.equilibra.utils.BottomNavigationHandler;
import asunfdiez.com.equilibra.utils.CoachMarkOverlay;
import asunfdiez.com.equilibra.utils.Constants;
import asunfdiez.com.equilibra.utils.SharedPrefsManager;
import asunfdiez.com.equilibra.utils.SystemBarInsets;
import asunfdiez.com.equilibra.viewmodels.AchievementsViewModel;

/**
 * Actividad que gestiona los logros del usuario y el progreso de gamificación.
 *
 * <p>Esta clase muestra una cuadrícula de logros (bloqueados y desbloqueados), permite filtrar 
 * por estado y proporciona feedback visual cuando se obtienen nuevos logros. Se integra 
 * con {@link AchievementsViewModel} para la gestión de datos y utiliza Data Binding para las 
 * actualizaciones de la interfaz de usuario.</p>
 *
 * @see AchievementAdapter
 * @see AchievementsViewModel
 */

public class AchievementsActivity extends AppCompatActivity implements AchievementAdapter.OnAchievementClickListener, BottomNavigationHandler {

    // Vinculación de Datos (Data Binding)
    private ActivityAchievementsBinding binding;

    // ViewModel
    private AchievementsViewModel viewModel;

    // Adaptador (Adapter)
    private AchievementAdapter adapter;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private AlertDialog achievementsGuideOfferDialog;
    private boolean achievementsGuidePromptScheduled;
    private final Runnable achievementsGuideOfferRunnable = this::offerAchievementsGuideIfNeeded;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Inicializar Data Binding
        binding = DataBindingUtil.setContentView(this, R.layout.activity_achievements);
        SystemBarInsets.apply(this, binding.getRoot(), R.id.appBarLayout);
        binding.setLifecycleOwner(this);

        // Inicializar ViewModel
        viewModel = new ViewModelProvider(this).get(AchievementsViewModel.class);
        binding.setViewModel(viewModel);

        // Configurar UI
        setupToolbar();
        setupRecyclerView();
        setupFilters();
        setupObservers();
        setupListeners();
        setupBottomNavigation();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                finish();
                AnimationHelper.applyTransition(AchievementsActivity.this, false, R.anim.slide_in_left, R.anim.slide_out_right);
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
        getMenuInflater().inflate(R.menu.menu_tour_help, menu);
        return true;
    }

    /**
     * Configura el RecyclerView
     */
    private void setupRecyclerView() {
        adapter = new AchievementAdapter(this, this);
        // Configurar el Grid de 2 columnas
        binding.rvAchievements.setLayoutManager(new GridLayoutManager(this, 2));
        binding.rvAchievements.setAdapter(adapter);
    }

    // método de la interfaz
    @Override
    public void onAchievementClick(Achievement achievement) {
        showAchievementDetails(achievement);
    }


    /**
     * Configura los filtros (Chips)
     */
    private void setupFilters() {
        binding.chipGroupFilters.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.chipAll) {
                viewModel.setFilter(AchievementsViewModel.FilterType.ALL);
            } else if (checkedId == R.id.chipUnlocked) {
                viewModel.setFilter(AchievementsViewModel.FilterType.UNLOCKED);
            } else if (checkedId == R.id.chipLocked) {
                viewModel.setFilter(AchievementsViewModel.FilterType.LOCKED);
            }
        });
    }

    /**
     * Configura los observadores de LiveData
     */
    private void setupObservers() {
        // Observar logros filtrados
        viewModel.getFilteredAchievements().observe(this, achievements -> {
            if (achievements != null) {
                adapter.setAchievements(achievements);
                
                // Solo animar si hay elementos para mostrar
                if (!achievements.isEmpty()) {
                    binding.rvAchievements.post(() -> {
                        binding.rvAchievements.scheduleLayoutAnimation();
                    });
                }
            }
        });

        // Observar nuevos logros desbloqueados
        viewModel.getNewlyUnlockedAchievement().observe(this, achievement -> {
            if (achievement != null) {
                showUnlockedAchievementDialog(achievement);
            }
        });

        // Observar estado de carga
        viewModel.getIsLoading().observe(this, isLoading -> {
            if (!isLoading) {
                // Detener animación del FAB si estaba rotando
                binding.fabRefresh.clearAnimation();
            }
        });
    }

    /**
     * Configura los listeners de botones
     */
    private void setupListeners() {
        // FAB para refrescar
        binding.fabRefresh.setOnClickListener(v -> {
            // Animar FAB
            v.startAnimation(AnimationUtils.loadAnimation(this, R.anim.rotate_360));

            // Verificar logros
            viewModel.checkAchievements();

            // Feedback
            Snackbar.make(binding.getRoot(),
                    R.string.checking_achievements,
                    Snackbar.LENGTH_SHORT).show();
        });

        binding.tvUserLevel.setOnClickListener(v -> showXpAuditDialog());
    }

    private void showXpAuditDialog() {
        new Thread(() -> {
            XPAuditLogRepository repo = new XPAuditLogRepository(this);
            UserProfileRepository userRepo = new UserProfileRepository(this);
            UserProfile profile = userRepo.getUserProfileSync();
            if (profile == null) return;
            List<XPAuditLog> logs = repo.getLogsSync(profile.getId());

            runOnUiThread(() -> {
                if (logs == null || logs.isEmpty()) {
                    new MaterialAlertDialogBuilder(this)
                            .setTitle("Auditoría de XP")
                            .setMessage("No hay registros de XP aún.")
                            .setPositiveButton(R.string.ok, null)
                            .show();
                    return;
                }

                StringBuilder sb = new StringBuilder();
                SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
                for (XPAuditLog log : logs) {
                    String dateStr = sdf.format(new Date(log.getTimestamp()));
                    sb.append("• +").append(log.getXpAmount()).append(" XP\n")
                      .append("  ").append(log.getDescription()).append("\n")
                      .append("  [").append(dateStr).append("]\n\n");
                }

                new MaterialAlertDialogBuilder(this)
                        .setTitle("⭐ Auditoría de XP")
                        .setMessage(sb.toString().trim())
                        .setPositiveButton(R.string.ok, null)
                        .show();
            });
        }).start();
    }

    /**
     * Configura la navegación inferior (Bottom Navigation)
     */
    private void setupBottomNavigation() {

        if (binding.bottomNav != null) {
            BottomNavigationBinding navBinding = DataBindingUtil.getBinding(binding.bottomNav.bottomNavigation);
            if (navBinding != null) {
                navBinding.setActiveTab("achievements");
                navBinding.setHandler(this);
            }
        }
    }

    /**
     * Muestra el diálogo de detalles de un logro
     */
    private void showAchievementDetails(Achievement achievement) {
        String message = achievement.getDescription() + "\n\n" +
                "Puntos: " + achievement.getPoints();

        if (achievement.isUnlocked()) {
            message += "\n\nDesbloqueado el " +
                    android.text.format.DateFormat.format("dd/MM/yyyy HH:mm",
                            achievement.getUnlockedAt());
        } else {
            message += "\n\n🔒 Aún no desbloqueado";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(achievement.getTitle())
                .setMessage(message)
                .setIcon(achievement.isUnlocked() ?
                        R.drawable.ic_achievement_unlocked :
                        R.drawable.ic_achievement_locked)
                .setPositiveButton(R.string.ok, null)
                .show();
    }

    /**
     * Muestra un diálogo animado cuando se desbloquea un nuevo logro
     */
    private void showUnlockedAchievementDialog(Achievement achievement) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("🎉 ¡Logro Desbloqueado!")
                .setMessage(achievement.getTitle() + "\n\n" +
                        achievement.getDescription() + "\n\n" +
                        "+" + achievement.getPoints() + " puntos")
                .setIcon(R.drawable.ic_achievement_unlocked)
                .setPositiveButton(R.string.awesome, null)
                .setCancelable(false)
                .show();

        // Reproducir animación/sonido (opcional)
        // playUnlockAnimation();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_tour_help) {
            openAchievementsGuide();
            return true;
        }
        if (item.getItemId() == android.R.id.home) {
            getOnBackPressedDispatcher().onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onDestroy() {
        // Limpiar callbacks del handler para evitar fugas
        handler.removeCallbacksAndMessages(null);
        if (achievementsGuideOfferDialog != null && achievementsGuideOfferDialog.isShowing()) {
            achievementsGuideOfferDialog.dismiss();
        }
        super.onDestroy();
        binding = null;
    }

    @Override
    public void onHomeClick() {
        navigateTo(MainActivity.class);
    }

    @Override
    public void onAnalysisClick() { navigateTo(AnalysisActivity.class);}

    @Override
    public void onAddExpenseClick(View view) {
        AnimationHelper.animateFABPress(view);
        handler.postDelayed(() -> navigateTo(AddExpenseActivity.class), Constants.FAB_ANIM_DURATION + 50);
    }

    @Override
    public void onAchievementsClick() {
        binding.contentScroll.smoothScrollTo(0, 0);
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
    protected void onResume() {
        super.onResume();
        scheduleAchievementsGuideOffer();
    }

    private void scheduleAchievementsGuideOffer() {
        SharedPrefsManager prefsManager = SharedPrefsManager.getInstance(this);
        if (achievementsGuidePromptScheduled || prefsManager.wereAchievementsGuideOffered()) {
            return;
        }
        achievementsGuidePromptScheduled = true;
        handler.postDelayed(achievementsGuideOfferRunnable, 700);
    }

    private void offerAchievementsGuideIfNeeded() {
        achievementsGuidePromptScheduled = false;
        if (isFinishing() || isDestroyed()
                || !getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)) {
            return;
        }

        SharedPrefsManager prefsManager = SharedPrefsManager.getInstance(this);
        if (prefsManager.wereAchievementsGuideOffered()) {
            return;
        }

        achievementsGuideOfferDialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.achievements_guide_offer_title)
                .setMessage(R.string.achievements_guide_offer_message)
                .setNegativeButton(R.string.tour_later, null)
                .setPositiveButton(R.string.tour_start, (dialog, which) -> showAchievementsGuide())
                .setOnDismissListener(dialog -> {
                    if (!isChangingConfigurations()) {
                        prefsManager.setAchievementsGuideOffered(true);
                    }
                })
                .create();
        achievementsGuideOfferDialog.show();
    }

    private void openAchievementsGuide() {
        handler.removeCallbacks(achievementsGuideOfferRunnable);
        achievementsGuidePromptScheduled = false;
        SharedPrefsManager.getInstance(this).setAchievementsGuideOffered(true);
        showAchievementsGuide();
    }

    private void showAchievementsGuide() {
        if (binding == null || isFinishing() || isDestroyed()) {
            return;
        }
        binding.getRoot().post(() -> {
            if (binding == null || isFinishing() || isDestroyed()) {
                return;
            }

            List<CoachMarkOverlay.Step> steps = new ArrayList<>();
            steps.add(new CoachMarkOverlay.Step(
                    binding.tvTotalPoints,
                    R.string.achievements_guide_points_title,
                    R.string.achievements_guide_points_description));
            steps.add(new CoachMarkOverlay.Step(
                    binding.tvUserLevel,
                    R.string.achievements_guide_level_title,
                    R.string.achievements_guide_level_description));
            steps.add(new CoachMarkOverlay.Step(
                    binding.progressBar,
                    R.string.achievements_guide_progress_title,
                    R.string.achievements_guide_progress_description));
            steps.add(new CoachMarkOverlay.Step(
                    binding.chipGroupFilters,
                    R.string.achievements_guide_filters_title,
                    R.string.achievements_guide_filters_description));

            View achievementCard = binding.rvAchievements.getChildAt(0);
            if (achievementCard == null && binding.emptyState.getVisibility() == View.VISIBLE) {
                achievementCard = binding.emptyState;
            }
            if (achievementCard != null && achievementCard.getVisibility() == View.VISIBLE) {
                steps.add(new CoachMarkOverlay.Step(
                        achievementCard,
                        R.string.achievements_guide_list_title,
                        R.string.achievements_guide_list_description));
            }

            steps.add(new CoachMarkOverlay.Step(
                    binding.fabRefresh,
                    R.string.achievements_guide_refresh_title,
                    R.string.achievements_guide_refresh_description));

            CoachMarkOverlay.show(this, binding.contentScroll,
                    steps.toArray(new CoachMarkOverlay.Step[0]));
        });
    }
}