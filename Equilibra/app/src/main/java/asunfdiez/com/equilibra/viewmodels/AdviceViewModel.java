package asunfdiez.com.equilibra.viewmodels;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import java.util.List;

import asunfdiez.com.equilibra.controllers.UserProfileController;
import asunfdiez.com.equilibra.models.Advice;
import asunfdiez.com.equilibra.models.UserProfile;

/**
 * ViewModel responsable de la lógica de generación y provisión de consejos financieros.
 * 
 * <p>Centraliza la lógica para seleccionar qué consejo diario o acción rápida debe 
 * mostrarse al usuario en función de su perfil, estado financiero y comportamiento. 
 * Utiliza transformaciones reactivas para actualizar los consejos automáticamente 
 * cuando cambian los datos del usuario.</p>
 */
public class AdviceViewModel extends AndroidViewModel {

    // Controlador para gestionar el estado del perfil de usuario
    private final UserProfileController userProfileController;
    
    // Perfil de usuario observado
    private final LiveData<UserProfile> userProfile;

    /**
     * LiveData reactivo que proporciona el consejo financiero del día.
     * Se actualiza automáticamente si ocurren cambios relevantes en el perfil.
     */
    private final LiveData<Advice> dailyAdvice;

    private final MutableLiveData<Advice> _quickAction = new MutableLiveData<>();
    private final LiveData<Advice> quickAction = _quickAction;

    private final MutableLiveData<Advice> _nextGoal = new MutableLiveData<>();
    private final LiveData<Advice> nextGoal = _nextGoal;

    /**
     * Constructor
     * @param application Contexto de la aplicación
     */
    public AdviceViewModel(@NonNull Application application) {
        super(application);

        this.userProfileController = new UserProfileController(application);
        this.userProfile = userProfileController.getCurrentUser();

        // Transformar el perfil de usuario → Consejo del día
        // Se ejecuta automáticamente cada vez que userProfile cambia
        this.dailyAdvice = Transformations.map(userProfile, user -> {
            if (user == null) return null;
            return userProfileController.getAdvice(user);
        });

        userProfile.observeForever(this::updateQuickActions);
    }

    /**
     * Getter reactivo: Consejo del día
     * @return LiveData que emite Advice cuando cambia el usuario
     */
    public LiveData<Advice> getDailyAdvice() {
        return dailyAdvice;
    }

    /**
     * Getter reactivo: Acción rápida
     * @return LiveData que emite Advice cuando cambia el usuario
     */
    public LiveData<Advice> getQuickAction() {
        return quickAction;
    }

    public LiveData<Advice> getNextGoal() {
        return nextGoal;
    }

    /**
     * Getter reactivo: Perfil del usuario actual
     * @return LiveData del perfil de usuario
     */
    public LiveData<UserProfile> getUserProfile() {
        return userProfile;
    }

    /**
     * Refresh manual de consejos (si es necesario)
     * Nota: Normalmente, se actualiza automáticamente via Transformations
     */
    public void refreshAdvice() {
        UserProfile current = userProfile.getValue();
        updateQuickActions(current);
    }

    private void updateQuickActions(UserProfile user) {
        if (user == null) {
            _quickAction.setValue(null);
            _nextGoal.setValue(null);
            return;
        }
        new Thread(() -> {
            List<Advice> actions = userProfileController.getQuickAction(user);
            Advice qa = actions.isEmpty() ? null : actions.get(0);
            Advice ng = actions.size() < 2 ? null : actions.get(1);
            new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                _quickAction.setValue(qa);
                _nextGoal.setValue(ng);
            });
        }).start();
    }
}
