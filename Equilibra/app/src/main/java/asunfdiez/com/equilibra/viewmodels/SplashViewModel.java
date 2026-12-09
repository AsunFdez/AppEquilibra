package asunfdiez.com.equilibra.viewmodels;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import asunfdiez.com.equilibra.controllers.UserProfileController;
import asunfdiez.com.equilibra.models.UserProfile;

/**
 * ViewModel asociado a la pantalla de bienvenida ({@code SplashActivity}).
 *
 * <p>Se encarga de exponer de forma reactiva el perfil del usuario actual obtenido a través de
 * {@link UserProfileController} para determinar si existen datos de perfil cargados antes de
 * completar la navegación inicial de la aplicación.</p>
 */
public class SplashViewModel extends AndroidViewModel {

    private final LiveData<UserProfile> userProfile;

    /**
     * Inicializa el ViewModel y obtiene el flujo observable del perfil de usuario activo.
     *
     * @param application Contexto de aplicación requerido por {@link AndroidViewModel}.
     */
    public SplashViewModel(@NonNull Application application) {
        super(application);
        UserProfileController controller = new UserProfileController(application);
        this.userProfile = controller.getCurrentUser();
    }

    /**
     * Devuelve el perfil del usuario actual de forma observable.
     *
     * @return {@link LiveData} que emite el {@link UserProfile} registrado o {@code null} si
     *         todavía no existe un perfil creado.
     */
    @NonNull
    public LiveData<UserProfile> getUserProfile() {
        return userProfile;
    }
}
