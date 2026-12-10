package asunfdiez.com.equilibra.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.MotionEvent;
import android.graphics.Rect;
import android.view.inputmethod.InputMethodManager;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Lifecycle;
import androidx.credentials.CredentialManager;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialException;
import androidx.credentials.exceptions.NoCredentialException;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

import asunfdiez.com.equilibra.R;
import asunfdiez.com.equilibra.databinding.DialogSavingGoalBinding;
import asunfdiez.com.equilibra.databinding.ActivityProfileBinding;
import asunfdiez.com.equilibra.models.SavingGoal;
import asunfdiez.com.equilibra.utils.AnimationHelper;
import asunfdiez.com.equilibra.utils.CoachMarkOverlay;
import asunfdiez.com.equilibra.utils.Constants;
import asunfdiez.com.equilibra.utils.DatePickerHelper;
import asunfdiez.com.equilibra.utils.DecimalSeparatorWatcher;
import asunfdiez.com.equilibra.utils.GoogleSignInAvailability;
import asunfdiez.com.equilibra.utils.GoogleSignInUnavailableDialog;
import asunfdiez.com.equilibra.utils.InputValidator;
import asunfdiez.com.equilibra.utils.SharedPrefsManager;
import asunfdiez.com.equilibra.utils.TermsAcceptanceHelper;
import asunfdiez.com.equilibra.viewmodels.ProfileViewModel;

/**
 * Actividad que muestra y permite gestionar el perfil del usuario.
 * 
 * <p>Muestra información del usuario, su estado de sincronización de sus datos en la nube
 * y permite la edición de datos personales y eliminación de todos los datos.
 * Utiliza un ViewModel para observar los datos del perfil en tiempo real a través de LiveData.</p>
 */
public class ProfileActivity extends AppCompatActivity {

    private static final String TAG = "ProfileActivity";

    // Modelo de Vista (ViewModel)
    private ProfileViewModel viewModel;
    
    // Vinculación de Vistas (View Binding)
    private ActivityProfileBinding binding;

    private CredentialManager credentialManager;
    private final Executor executor = Executors.newSingleThreadExecutor();
    private AlertDialog profileGuideOfferDialog;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean profileGuidePromptScheduled;
    private final Runnable profileGuideOfferRunnable = this::offerProfileGuideIfNeeded;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(ProfileViewModel.class);

        // Vincular el ciclo de vida al binding (Importante para LiveData)
        binding.setLifecycleOwner(this);

        binding.setViewModel(viewModel);

        credentialManager = CredentialManager.create(this);
        
        // Observar el usuario y pasarlo al binding
        viewModel.getUserProfile().observe(this, user -> {
            binding.setUser(user);
        });

        setupToolbar();
        setupObservers();
        setupListeners();
        setupBackNavigation();
        DecimalSeparatorWatcher.applyTo(binding.etMonthlyIncome);
        AnimationHelper.fadeIn(binding.layoutProfile);
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbarProfile);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.profile_title);
        }
        binding.toolbarProfile.setNavigationOnClickListener(v ->
                getOnBackPressedDispatcher().onBackPressed()
        );

    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_profile, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_profile_guide) {
            openProfileGuide();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void setupObservers() {
        viewModel.getUserProfile().observe(this, user -> {
            if (user != null) {
                binding.setUser(user);
            }
        });

        viewModel.getEditMode().observe(this, enabled -> {
            if (enabled) AnimationHelper.shakeAnimation(binding.etName);
        });

        viewModel.getErrorMessage().observe(this, message -> {
            if (message != null) {
                showMessage(message);
            }
        });

        viewModel.getSuccessMessage().observe(this, message -> {
            if (message != null) {
                showMessage(message);
            }
        });

        viewModel.isAccountDeleted().observe(this, deleted -> {
            if (deleted) {
                navigateToOnboarding();
            }
        });

        // Observar estado de autenticación para forzar refresco del binding
        viewModel.getFirebaseAuthenticated().observe(this, authenticated -> {
            Log.d(TAG, "Estado de Firebase cambiado: " + authenticated);
            binding.executePendingBindings();
        });
    }

    private void setupListeners() {
        binding.ivProfileImage.setOnClickListener(v -> {
            AnimationHelper.scaleUp(v);
            changeProfileImage();
        });

        binding.btnEditProfile.setOnClickListener(v -> viewModel.setEditMode(true));

        binding.btnSaveProfile.setOnClickListener(v -> {
            AnimationHelper.scaleUp(v);
            viewModel.saveProfileChanges();
        });

        binding.btnSavingGoal.setOnClickListener(v -> showSavingGoalDialog());

        binding.btnDeleteAccount.setOnClickListener(v -> {
            AnimationHelper.scaleUp(v);
            showDeleteAccountDialog();
        });

        binding.btnGoogleProfile.setOnClickListener(v -> {
            AnimationHelper.scaleUp(v);
            // Solo intentamos recoger datos si ya estamos autenticados en Firebase/Google
            if (Boolean.TRUE.equals(viewModel.getFirebaseAuthenticated().getValue())) {
                viewModel.fetchAndSyncGoogleData();
            } else {
                showMessage("Inicia sesión en Google primero");
            }
        });

        binding.cardGoogle.setOnClickListener(v -> {
            if (Boolean.TRUE.equals(viewModel.getFirebaseAuthenticated().getValue())) {
                showLogoutConfirmation();
            } else {
                signIn();
            }
        });
    }

    private void showSavingGoalDialog() {
        SavingGoal existingGoal = viewModel.getSavingGoal().getValue();
        DialogSavingGoalBinding dialogBinding =
                DialogSavingGoalBinding.inflate(getLayoutInflater());
        TextInputEditText nameInput = dialogBinding.goalInput;
        TextInputEditText amountInput = dialogBinding.amountInput;
        TextInputEditText deadlineInput = dialogBinding.deadlineInput;
        DecimalSeparatorWatcher.applyTo(amountInput);

        if (existingGoal != null) {
            nameInput.setText(existingGoal.getName());
            amountInput.setText(String.valueOf(existingGoal.getTargetAmount()));
            deadlineInput.setText(existingGoal.getDeadline());
        }

        Calendar initialCalendar = getDeadlineCalendar(existingGoal);
        deadlineInput.setOnClickListener(v ->
                new DatePickerHelper(this).showDatePicker(deadlineInput, initialCalendar));

        String title = getString(existingGoal == null
                ? R.string.profile_goal_dialog_add_title
                : R.string.profile_goal_dialog_edit_title);
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setView(dialogBinding.getRoot())
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save_changes, null)
                .create();

        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String name = textOf(nameInput);
                    String amount = textOf(amountInput).replace(',', '.');
                    if (!InputValidator.isValidSavingGoalInputs(name, amount)) {
                        dialogBinding.goalInputLayout.setError(InputValidator.isValidGoal(name)
                                ? null : getString(R.string.error_saving_goal_invalid));
                        dialogBinding.amountInputLayout.setError(InputValidator.isValidAmount(amount)
                                ? null : getString(R.string.error_saving_goal_invalid));
                        return;
                    }

                    dialogBinding.goalInputLayout.setError(null);
                    dialogBinding.amountInputLayout.setError(null);
                    viewModel.saveSavingGoal(name, amount, textOf(deadlineInput));
                    dialog.dismiss();
                }));
        dialog.show();
    }

    private Calendar getDeadlineCalendar(SavingGoal goal) {
        Calendar calendar = Calendar.getInstance();
        if (goal != null && goal.getDeadline() != null) {
            SimpleDateFormat dateFormat = new SimpleDateFormat(Constants.DATE_FORMAT, Locale.getDefault());
            dateFormat.setLenient(false);
            try {
                java.util.Date deadline = dateFormat.parse(goal.getDeadline());
                if (deadline != null && deadline.getTime() >= System.currentTimeMillis()) {
                    calendar.setTime(deadline);
                }
            } catch (ParseException e) {
                Log.w(TAG, "No se pudo interpretar la fecha límite de la meta", e);
            }
        }
        return calendar;
    }

    private String textOf(TextInputEditText input) {
        return input.getText() == null ? "" : input.getText().toString().trim();
    }

    private void signIn() {
        Log.d(TAG, "Iniciando proceso de Google Sign-In con Credential Manager");

        TermsAcceptanceHelper.checkTermsAndProceed(this, () -> {
            if (!GoogleSignInAvailability.isAvailable(this)) {
                showGoogleSignInFallback();
                return;
            }

            GetCredentialRequest request = viewModel.getGoogleIdTokenRequest();

            credentialManager.getCredentialAsync(this, request, null, executor, new androidx.credentials.CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                @Override
                public void onResult(GetCredentialResponse result) {
                    runOnUiThread(() -> viewModel.loginWithGoogleResponse(result));
                }

                @Override
                public void onError(GetCredentialException e) {
                    Log.e(TAG, "Error de Credential Manager", e);
                    runOnUiThread(() -> {
                        if (e instanceof NoCredentialException
                                || e instanceof androidx.credentials.exceptions.GetCredentialProviderConfigurationException) {
                            showGoogleSignInFallback();
                        } else {
                            Toast.makeText(ProfileActivity.this, R.string.error_login_failed,
                                    Toast.LENGTH_LONG).show();
                        }
                    });
                }
            });
        });
    }

    private void showGoogleSignInFallback() {
        GoogleSignInUnavailableDialog.show(this);
    }


    private void showLogoutConfirmation() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.profile_logout_firebase)
                .setMessage(getString(R.string.confirm) + " ¿" + getString(R.string.profile_logout_firebase).toLowerCase() + "?")
                .setPositiveButton(R.string.ok, (dialog, which) -> {
                    viewModel.logoutFromFirebase();
                    showConfirmation(getString(R.string.success_logout));
                    viewModel.refreshAuthState();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    /**
     * Muestra mensaje de confirmación
     */
    private void showConfirmation(String message) {
        com.google.android.material.snackbar.Snackbar.make(
                binding.getRoot(), message,
                com.google.android.material.snackbar.Snackbar.LENGTH_LONG
        ).show();
    }

    private void showMessage(String message) {
        if (message != null) {
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        }
    }

    private void changeProfileImage() {
        pickImageLauncher.launch("image/*");
    }

    private final ActivityResultLauncher<String> pickImageLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    viewModel.updateProfilePhoto(uri.toString());
                }
            }
    );

    private void showDeleteAccountDialog() {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        builder.setTitle(getString(R.string.delete_account_title));
        builder.setMessage(getString(R.string.delete_account_message));
        builder.setPositiveButton(getString(R.string.delete), (dialog, which) -> viewModel.deleteAccount());
        builder.setNegativeButton(getString(R.string.cancel), null);
        builder.show();
    }

    private void navigateToOnboarding() {
        Intent intent = new Intent(this, SplashActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void setupBackNavigation() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                viewModel.handleBackPress(() -> {
                    finish();
                    AnimationHelper.applyTransition(ProfileActivity.this, false, R.anim.fade_in, R.anim.fade_out);
                });
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        scheduleProfileGuideOffer();
    }

    private void scheduleProfileGuideOffer() {
        SharedPrefsManager prefsManager = SharedPrefsManager.getInstance(this);
        if (profileGuidePromptScheduled || prefsManager.wasProfileGuideOffered()) {
            return;
        }
        profileGuidePromptScheduled = true;
        handler.postDelayed(profileGuideOfferRunnable, 700);
    }

    private void offerProfileGuideIfNeeded() {
        profileGuidePromptScheduled = false;
        if (isFinishing() || isDestroyed()
                || !getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)) {
            return;
        }

        SharedPrefsManager prefsManager = SharedPrefsManager.getInstance(this);
        if (prefsManager.wasProfileGuideOffered()) {
            return;
        }

        profileGuideOfferDialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.profile_guide_offer_title)
                .setMessage(R.string.profile_guide_offer_message)
                .setNegativeButton(R.string.tour_later, null)
                .setPositiveButton(R.string.tour_start, (dialog, which) -> showProfileGuide())
                .setOnDismissListener(dialog -> {
                    if (!isChangingConfigurations()) {
                        prefsManager.setProfileGuideOffered(true);
                    }
                })
                .create();
        profileGuideOfferDialog.show();
    }

    private void openProfileGuide() {
        handler.removeCallbacks(profileGuideOfferRunnable);
        profileGuidePromptScheduled = false;
        SharedPrefsManager.getInstance(this).setProfileGuideOffered(true);
        showProfileGuide();
    }

    private void showProfileGuide() {
        if (binding == null || isFinishing() || isDestroyed()) {
            return;
        }

        List<CoachMarkOverlay.Step> steps = new ArrayList<>();
        steps.add(new CoachMarkOverlay.Step(
                binding.ivProfileImage,
                R.string.profile_guide_photo_title,
                R.string.profile_guide_photo_description));

        boolean editMode = Boolean.TRUE.equals(viewModel.getEditMode().getValue());
        if (editMode) {
            if (binding.layoutProfile.getVisibility() == android.view.View.VISIBLE) {
                steps.add(new CoachMarkOverlay.Step(
                        binding.etName,
                        R.string.profile_guide_details_title,
                        R.string.profile_guide_details_description));
            }
            if (binding.btnSaveProfile.getVisibility() == android.view.View.VISIBLE) {
                steps.add(new CoachMarkOverlay.Step(
                        binding.btnSaveProfile,
                        R.string.profile_guide_save_title,
                        R.string.profile_guide_save_description));
            }
        } else if (binding.btnEditProfile.getVisibility() == android.view.View.VISIBLE) {
            steps.add(new CoachMarkOverlay.Step(
                    binding.btnEditProfile,
                    R.string.profile_guide_edit_title,
                    R.string.profile_guide_edit_description));
        }

        if (binding.btnSavingGoal.getVisibility() == android.view.View.VISIBLE) {
            steps.add(new CoachMarkOverlay.Step(
                    binding.btnSavingGoal,
                    R.string.profile_guide_saving_goal_title,
                    R.string.profile_guide_saving_goal_description));
        }

        steps.add(new CoachMarkOverlay.Step(
                binding.cardGoogle,
                R.string.profile_guide_google_title,
                R.string.profile_guide_google_description));

        CoachMarkOverlay.show(this, binding.contentScroll,
                steps.toArray(new CoachMarkOverlay.Step[0]));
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
        if (profileGuideOfferDialog != null && profileGuideOfferDialog.isShowing()) {
            profileGuideOfferDialog.dismiss();
        }
        super.onDestroy();
    }
}
