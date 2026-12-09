package asunfdiez.com.equilibra.viewmodels;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import java.util.Collections;
import java.util.List;

import asunfdiez.com.equilibra.models.InterventionLog;
import asunfdiez.com.equilibra.models.UserProfile;
import asunfdiez.com.equilibra.repositories.InterventionLogRepository;
import asunfdiez.com.equilibra.repositories.UserProfileRepository;

/**
 * ViewModel encargado de exponer y gestionar el historial de intervenciones mostradas al usuario.
 *
 * <p>Observa de forma reactiva el perfil de usuario activo para publicar si existen registros de
 * intervenciones asociados y mantener actualizada la lista de {@link InterventionLog} en pantalla,
 * permitiendo además eliminar entradas individuales.</p>
 */
public class InterventionHistoryViewModel extends AndroidViewModel {

    private final LiveData<Boolean> hasLogs;
    private final LiveData<List<InterventionLog>> interventions;

    /**
     * Inicializa el ViewModel configurando las fuentes observables del historial de
     * intervenciones vinculadas al perfil del usuario actual.
     *
     * @param application Contexto de aplicación requerido por {@link AndroidViewModel}.
     */
    public InterventionHistoryViewModel(@NonNull Application application) {
        super(application);

        InterventionLogRepository logRepository =
                new InterventionLogRepository(application);
        LiveData<UserProfile> profile =
                new UserProfileRepository(application).getUserProfile();

        hasLogs = Transformations.switchMap(profile, user ->
                user == null
                        ? new MutableLiveData<>(false)
                        : logRepository.observeHasLogsForUser(user.getId()));

        interventions = Transformations.switchMap(profile, user -> {
            if (user != null) {
                return logRepository.observeByUserId(user.getId());
            }
            MutableLiveData<List<InterventionLog>> empty = new MutableLiveData<>();
            empty.setValue(Collections.emptyList());
            return empty;
        });
    }

    /**
     * Indica de forma observable si el usuario activo dispone de al menos un registro en su
     * historial de intervenciones.
     *
     * @return {@link LiveData} con {@code true} si hay intervenciones registradas o {@code false}
     *         en caso contrario.
     */
    @NonNull
    public LiveData<Boolean> getHasLogs() {
        return hasLogs;
    }

    /**
     * Devuelve la lista observable de intervenciones registradas para el usuario activo.
     *
     * @return {@link LiveData} con los elementos de {@link InterventionLog} del usuario, o una
     *         lista vacía si no hay perfil cargado.
     */
    @NonNull
    public LiveData<List<InterventionLog>> getInterventions() {
        return interventions;
    }

    /**
     * Elimina de la base de datos local el registro de intervención indicado.
     *
     * @param log Registro de intervención que se desea borrar.
     */
    public void deleteLog(@NonNull InterventionLog log) {
        InterventionLogRepository logRepository = new InterventionLogRepository(getApplication());
        logRepository.deleteInterventionLog(log);
    }
}
