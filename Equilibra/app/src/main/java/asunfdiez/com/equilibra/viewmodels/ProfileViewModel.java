package asunfdiez.com.equilibra.viewmodels;

import android.app.Application;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import asunfdiez.com.equilibra.R;
import asunfdiez.com.equilibra.controllers.UserProfileController;
import asunfdiez.com.equilibra.models.SavingGoal;
import asunfdiez.com.equilibra.models.UserProfile;
import asunfdiez.com.equilibra.repositories.CloudSyncRepository;
import asunfdiez.com.equilibra.utils.Constants;
import asunfdiez.com.equilibra.utils.InputValidator;
import asunfdiez.com.equilibra.utils.SharedPrefsManager;
import asunfdiez.com.equilibra.utils.ValidationHelper;

/**
 * ViewModel que gestiona la visualización y edición del perfil del usuario.
 * 
 * <p>Maneja el estado de edición de la pantalla de perfil, valida los cambios 
 * realizados y coordina con el controlador de usuario para la persistencia.
 * Gestiona la autenticación mediante cuenta de Google en Firebase y la sincronización con la nube.
 * También gestiona los mensajes de feedback (éxito/error) y la lógica de 
 * eliminación de la cuenta.</p>
 */
public class ProfileViewModel extends AndroidViewModel {
    private static final String TAG = "ProfileViewModel";
    // Controlador para operaciones de gestión de perfil
    private final UserProfileController userProfileController;
    
    // Perfil de usuario observado
    private final LiveData<UserProfile> userProfile;
    private final MutableLiveData<SavingGoal> savingGoal = new MutableLiveData<>();
    private final MutableLiveData<Boolean> savingGoalLoaded = new MutableLiveData<>(false);
    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();
    
    // Estado que determina si la vista está en modo lectura o edición
    private final MutableLiveData<Boolean> editMode = new MutableLiveData<>(false);

    // Estado que determina si existe un perfil de usuario
    private final LiveData<Boolean> hasProfile;

    // Mensajes de feedback para la interfaz
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<String> successMessage = new MutableLiveData<>();
    
    // Estado de confirmación de eliminación de cuenta
    private final MutableLiveData<Boolean> accountDeleted = new MutableLiveData<>(false);

    // LiveData para sincronización y Firebase
    private final MutableLiveData<Boolean> firebaseAuthenticated = new MutableLiveData<>();
    private final MutableLiveData<String> firebaseEmail = new MutableLiveData<>();
    private final LiveData<Long> lastSyncTime;

    public ProfileViewModel(@NonNull Application application) {
        super(application);
        this.userProfileController = new UserProfileController(application);
        this.userProfile = userProfileController.getCurrentUser();
        this.hasProfile = userProfileController.hasProfile();
        
        // Obtener el tiempo de última sincronización desde SharedPrefsManager (a través de LiveData)
        this.lastSyncTime = SharedPrefsManager.getInstance(application).getLastSyncTime();
        
        // Inicializar estados de Firebase
        refreshFirebaseStatus();
        loadSavingGoal();
    }

    public void refreshFirebaseStatus() {
        firebaseAuthenticated.setValue(userProfileController.isFirebaseAuthenticated());
        firebaseEmail.setValue(userProfileController.getFirebaseUserEmail());
    }

    private final MutableLiveData<Integer> goalProgress = new MutableLiveData<>(0);

    public LiveData<UserProfile> getUserProfile() {
        return userProfile;
    }

    public LiveData<SavingGoal> getSavingGoal() {
        return savingGoal;
    }

    public LiveData<SavingGoal> getActiveSavingGoal() {
        return savingGoal;
    }

    public LiveData<Integer> getGoalProgress() {
        return goalProgress;
    }

    public LiveData<Boolean> getSavingGoalLoaded() {
        return savingGoalLoaded;
    }

    private void updateGoalProgress(SavingGoal goal) {
        if (goal != null && goal.getTargetAmount() > 0) {
            goalProgress.postValue((int) goal.getProgressPercentage());
        } else {
            goalProgress.postValue(0);
        }
    }

    private void loadSavingGoal() {
        databaseExecutor.execute(() -> {
            try {
                UserProfile profile = userProfileController.getUserProfileSync();
                SavingGoal activeGoal = profile == null
                        ? null
                        : userProfileController.getActiveSavingGoalSync(profile.getId());
                savingGoal.postValue(activeGoal);
                updateGoalProgress(activeGoal);
            } catch (RuntimeException e) {
                Log.e(TAG, "Error al cargar la meta de ahorro", e);
                errorMessage.postValue(getApplication().getString(R.string.error_loading_profile));
            } finally {
                savingGoalLoaded.postValue(true);
            }
        });
    }

    public void saveSavingGoal(String name, String amount, String deadline) {
        String normalizedAmount = amount == null ? "" : amount.trim().replace(',', '.');
        if (!InputValidator.isValidSavingGoalInputs(name, normalizedAmount)) {
            errorMessage.setValue(getApplication().getString(R.string.error_saving_goal_invalid));
            return;
        }

        final double targetAmount;
        try {
            targetAmount = Double.parseDouble(normalizedAmount);
        } catch (NumberFormatException e) {
            errorMessage.setValue(getApplication().getString(R.string.error_saving_goal_invalid));
            return;
        }

        databaseExecutor.execute(() -> {
            try {
                UserProfile profile = userProfileController.getUserProfileSync();
                if (profile == null) {
                    errorMessage.postValue(getApplication().getString(R.string.error_saving_goal_invalid));
                    return;
                }

                SavingGoal goal = userProfileController.getActiveSavingGoalSync(profile.getId());
                if (goal == null) {
                    goal = new SavingGoal();
                    goal.setUserId(profile.getId());
                }

                goal.setName(name.trim());
                goal.setTargetAmount(targetAmount);
                goal.setDeadline(deadline == null || deadline.trim().isEmpty() ? null : deadline.trim());
                int monthsRemaining = calculateMonthsRemaining(goal.getDeadline());
                goal.setMonthsRemaining(monthsRemaining);
                goal.setMonthlySavingAmount(
                        Math.max(0, goal.getTargetAmount() - goal.getCurrentAmount()) / monthsRemaining);
                goal.setUpdatedAt(System.currentTimeMillis());

                userProfileController.saveSavingGoalWithResult(goal, saved -> {
                    if (!saved) {
                        errorMessage.postValue(getApplication().getString(R.string.error_updating_profile));
                        return;
                    }
                    if (databaseExecutor.isShutdown()) return;
                    databaseExecutor.execute(() -> {
                        try {
                            SavingGoal refreshedGoal =
                                    userProfileController.getActiveSavingGoalSync(profile.getId());
                            savingGoal.postValue(refreshedGoal);
                            updateGoalProgress(refreshedGoal);
                            successMessage.postValue(
                                    getApplication().getString(R.string.success_saving_goal_saved));
                        } catch (RuntimeException e) {
                            Log.e(TAG, "Error al recalcular la meta de ahorro", e);
                            errorMessage.postValue(
                                    getApplication().getString(R.string.error_updating_profile));
                        }
                    });
                });
            } catch (RuntimeException e) {
                Log.e(TAG, "Error al guardar la meta de ahorro", e);
                errorMessage.postValue(getApplication().getString(R.string.error_updating_profile));
            }
        });
    }

    private int calculateMonthsRemaining(String deadline) {
        if (deadline == null || deadline.isEmpty()) {
            return Constants.MONTHLY_DIVISION_FACTOR;
        }

        SimpleDateFormat dateFormat = new SimpleDateFormat(Constants.DATE_FORMAT, Locale.getDefault());
        dateFormat.setLenient(false);
        try {
            java.util.Date deadlineDate = dateFormat.parse(deadline);
            if (deadlineDate == null) return 1;
            Calendar today = Calendar.getInstance();
            Calendar end = Calendar.getInstance();
            end.setTime(deadlineDate);
            int monthDifference = (end.get(Calendar.YEAR) - today.get(Calendar.YEAR)) * 12
                    + end.get(Calendar.MONTH) - today.get(Calendar.MONTH);
            return Math.max(1, monthDifference);
        } catch (ParseException e) {
            Log.w(TAG, "Fecha límite inválida; se usará un mes", e);
            return 1;
        }
    }
    public LiveData<Boolean> getHasProfile() {
        return hasProfile;
    }


    public LiveData<Boolean> getFirebaseAuthenticated() {
        return firebaseAuthenticated;
    }

    public LiveData<String> getFirebaseEmail() {
        return firebaseEmail;
    }

    public LiveData<Long> getLastSyncTime() {
        return lastSyncTime;
    }

    public void loginToFirebase(String idToken) {
        Log.d(TAG, "Iniciando login en Firebase con token");
        userProfileController.loginToFirebase(idToken, new CloudSyncRepository.OnAuthCompleteListener() {
            @Override
            public void onSuccess(String uid) {
                Log.d(TAG, "Firebase login exitoso: " + uid);
                refreshFirebaseStatus();
                successMessage.postValue(getApplication().getString(R.string.success_login));
                new CloudSyncRepository(getApplication()).scheduleImmediateSync();
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Firebase login fallido", e);
                errorMessage.postValue(getApplication().getString(R.string.error_login_failed));
            }
        });
    }

    public void loginWithGoogleResponse(GetCredentialResponse response) {
        userProfileController.handleGoogleIdTokenResponse(response, new CloudSyncRepository.OnAuthCompleteListener() {
            @Override
            public void onSuccess(String uid) {
                refreshFirebaseStatus();
                successMessage.postValue(getApplication().getString(R.string.success_login));
                new CloudSyncRepository(getApplication()).scheduleImmediateSync();
            }

            @Override
            public void onFailure(Exception e) {
                errorMessage.postValue(getApplication().getString(R.string.error_login_failed));
            }
        });
    }

    public GetCredentialRequest getGoogleIdTokenRequest() {
        return userProfileController.getGoogleIdTokenRequest();
    }

    public void logoutFromFirebase() {
        userProfileController.logoutFromFirebase();
        refreshFirebaseStatus();
        successMessage.postValue(getApplication().getString(R.string.success_logout));
    }

    public LiveData<Boolean> getEditMode() {
        return editMode;
    }
    public void setEditMode(boolean enabled) {
        editMode.setValue(enabled);
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public LiveData<String> getSuccessMessage() {
        return successMessage;
    }

    public LiveData<Boolean> isAccountDeleted() {
        return accountDeleted;
    }


    public void saveProfileChanges() {
        // Obtenemos el objeto que el DataBinding ha estado actualizando
        UserProfile user = userProfile.getValue();

        if (user == null) return;

        boolean isValid = validateInput(user.getName(), user.getEmail(), String.valueOf( user.getMonthlyIncome()), String.valueOf(user.getIncomeDay()) );
        if (!isValid ) return;

        try {
            userProfileController.updateUser(user, null);
            // Notificar éxito al hilo principal
            successMessage.postValue(getApplication().getString(R.string.profile_updated_success));
            editMode.postValue(false);
        } catch (Exception e) {
            errorMessage.postValue(getApplication().getString(R.string.error_updating_profile));
        }

    }
    public void updateProfilePhoto(String photoUrl) {
        UserProfile user = userProfile.getValue();
        if (user == null) {
            user = new UserProfile();
        }
        user.setPhotoUrl(photoUrl);

        try {
            userProfileController.updateUser(user, () -> {
                successMessage.postValue(getApplication().getString(R.string.profile_updated_success));
            });
        } catch (Exception e) {
            errorMessage.postValue(getApplication().getString(R.string.error_updating_profile));
        }
    }

    private boolean validateInput(String name, String email, String incomeStr, String incomeDayStr) {
        if (name == null || name.isEmpty()) {
            errorMessage.setValue(getApplication().getString(R.string.error_name_required));
            return false;
        }

        if (email == null || email.isEmpty() || !ValidationHelper.isValidEmail(email)) {
            errorMessage.setValue(getApplication().getString(R.string.error_invalid_email));
            return false;
        }

        if (incomeStr != null && !incomeStr.trim().isEmpty() && !"null".equals(incomeStr)) {
            try {
                double income = Double.parseDouble(incomeStr);
                if (income < 0) {
                    errorMessage.setValue(getApplication().getString(R.string.error_income_invalid));
                    return false;
                }
            } catch (NumberFormatException e) {
                errorMessage.setValue(getApplication().getString(R.string.error_income_invalid));
                return false;
            }
        }

        if (incomeDayStr != null && !incomeDayStr.trim().isEmpty() && !"null".equals(incomeDayStr)) {
            try {
                int incomeDay = Integer.parseInt(incomeDayStr);
                if (incomeDay < 1 || incomeDay > 31) {
                    errorMessage.setValue(getApplication().getString(R.string.error_income_day_invalid));
                    return false;
                }
            } catch (NumberFormatException e) {
                errorMessage.setValue(getApplication().getString(R.string.error_income_day_invalid));
                return false;
            }
        }

        return true;
    }

    public void deleteAccount() {
        try {
            userProfileController.deleteCurrentUser(() -> {
                accountDeleted.postValue(true);
                editMode.postValue(false);
            });
        } catch (Exception e) {
            errorMessage.postValue(getApplication().getString(R.string.error_deleting_account));
        }
    }

    public void syncProfileWithGoogle(String name, String email, String photoUrl) {
        Log.d(TAG, "syncProfileWithGoogle: Iniciando sincronización");
        databaseExecutor.execute(() -> {
            try {
                UserProfile user = userProfileController.getUserProfileSync();
                if (user == null) {
                    user = new UserProfile();
                    user.setId(1);
                }
                
                user.setName(name);
                user.setEmail(email);
                user.setPhotoUrl(photoUrl);

                userProfileController.updateUser(user, () -> {
                    Log.d(TAG, "syncProfileWithGoogle: Perfil actualizado correctamente");
                    successMessage.postValue(getApplication().getString(R.string.profile_updated_success));
                });
            } catch (Exception e) {
                Log.e(TAG, "Error al sincronizar con Google", e);
                errorMessage.postValue(getApplication().getString(R.string.error_updating_profile));
            }
        });
    }

    public void handleBackPress(Runnable onFinish) {
        if (Boolean.TRUE.equals(editMode.getValue())) {
            setEditMode(false);
        } else {
            onFinish.run();
        }
    }

    public void refreshAuthState() {
        firebaseAuthenticated.setValue(userProfileController.isFirebaseAuthenticated());
        firebaseEmail.setValue(userProfileController.getFirebaseUserEmail());
    }

    public void fetchAndSyncGoogleData() {
        UserProfile googleData = userProfileController.getGoogleAccountData();
        if (googleData != null) {
            syncProfileWithGoogle(googleData.getName(), googleData.getEmail(), googleData.getPhotoUrl());
        } else {
            errorMessage.setValue("No hay ninguna sesión de Google activa");
        }
    }

    @Override
    protected void onCleared() {
        databaseExecutor.shutdown();
        super.onCleared();
    }
}
