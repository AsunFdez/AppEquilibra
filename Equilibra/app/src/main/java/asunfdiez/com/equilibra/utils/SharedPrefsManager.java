package asunfdiez.com.equilibra.utils;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

/**
 * Gestor centralizado para el acceso y modificación de las preferencias compartidas.
 * 
 * <p>Utiliza el patrón Singleton para asegurar una única instancia en toda la app. 
 * Además de persistir los datos, expone las preferencias como objetos {@link LiveData}, 
 * permitiendo que la interfaz de usuario reaccione automáticamente a cambios en 
 * la configuración (como el modo oscuro o el idioma).</p>
 */
public final class SharedPrefsManager {

    // Instancia única del gestor (Patrón Singleton)
    private static SharedPrefsManager instance;
    private final SharedPreferences sharedPreferences;

    private final SharedPreferences.Editor editor;

    // Observables LiveData para sincronización con la UI en tiempo real
    private final MutableLiveData<Boolean> onboardingCompleted = new MutableLiveData<>();
    private final MutableLiveData<Boolean> notificationsEnabled = new MutableLiveData<>();
    private final MutableLiveData<Boolean> budgetNotifications = new MutableLiveData<>();
    private final MutableLiveData<Boolean> achievementNotifications = new MutableLiveData<>();
    private final MutableLiveData<String> viewMode = new MutableLiveData<>();
    private final MutableLiveData<String> theme = new MutableLiveData<>();
    private final MutableLiveData<String> language = new MutableLiveData<>();
    private final MutableLiveData<Long> lastSyncTime = new MutableLiveData<>();

    private SharedPrefsManager(Context context) {
        this.sharedPreferences = context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE);
        this.editor = sharedPreferences.edit();
        loadInitialValues();
    }

    /**
     * Carga los valores persistidos en los objetos LiveData durante la inicialización.
     */
    private void loadInitialValues() {
        onboardingCompleted.postValue(sharedPreferences.getBoolean(
                Constants.KEY_ONBOARDING_COMPLETE, false));
        notificationsEnabled.postValue(sharedPreferences.getBoolean(
                Constants.PREF_NOTIFICATIONS_ENABLED, false));
        budgetNotifications.postValue(sharedPreferences.getBoolean(
                Constants.PREF_BUDGET_NOTIFICATIONS, false));
        achievementNotifications.postValue(sharedPreferences.getBoolean(
                Constants.PREF_ACHIEVEMENT_NOTIFICATIONS, false));

        viewMode.postValue(sharedPreferences.getString(Constants.PREF_VIEW, "beginner"));
        theme.postValue(sharedPreferences.getString(Constants.PREF_THEME, "light"));
        language.postValue(sharedPreferences.getString(Constants.PREF_LANGUAGE, "es"));
        lastSyncTime.postValue(sharedPreferences.getLong(Constants.PREF_LAST_SYNC_TIME, 0L));
    }

    /**
     * Obtiene la instancia única del SharedPrefsManager
     */
    public static synchronized SharedPrefsManager getInstance(Context context) {
        if (instance == null) {
            instance = new SharedPrefsManager(context.getApplicationContext());
        }
        return instance;
    }


    // ==================== ONBOARDING ====================
    /**
     * Verifica si el onboarding está completo
     */
    public boolean isOnboardingComplete() {
        return sharedPreferences.getBoolean(Constants.KEY_ONBOARDING_COMPLETE, false);
    }

    public long getOnboardingCompletedAt() {
        return sharedPreferences.getLong(Constants.KEY_ONBOARDING_COMPLETED_AT, 0L);
    }

    /**
     * Marca el onboarding como completo
     */
    public void setOnboardingComplete(boolean complete) {
        editor.putBoolean(Constants.KEY_ONBOARDING_COMPLETE, complete).apply();
        onboardingCompleted.setValue(complete);
    }

    public void setOnboardingCompletedAt(long timestamp) {
        editor.putLong(Constants.KEY_ONBOARDING_COMPLETED_AT, timestamp).apply();
    }

    public boolean wasHomeGuideOffered() {
        return sharedPreferences.getBoolean(Constants.PREF_HOME_GUIDE_OFFERED, false);
    }

    public void setHomeGuideOffered(boolean offered) {
        editor.putBoolean(Constants.PREF_HOME_GUIDE_OFFERED, offered).apply();
    }

    public boolean wasExpenseGuideOffered() {
        return sharedPreferences.getBoolean(Constants.PREF_EXPENSE_GUIDE_OFFERED, false);
    }

    public void setExpenseGuideOffered(boolean offered) {
        editor.putBoolean(Constants.PREF_EXPENSE_GUIDE_OFFERED, offered).apply();
    }

    public boolean wasBudgetGuideOffered() {
        return sharedPreferences.getBoolean(Constants.PREF_BUDGET_GUIDE_OFFERED, false);
    }

    public void setBudgetGuideOffered(boolean offered) {
        editor.putBoolean(Constants.PREF_BUDGET_GUIDE_OFFERED, offered).apply();
    }

    public boolean wasProfileGuideOffered() {
        return sharedPreferences.getBoolean(Constants.PREF_PROFILE_GUIDE_OFFERED, false);
    }

    public void setProfileGuideOffered(boolean offered) {
        editor.putBoolean(Constants.PREF_PROFILE_GUIDE_OFFERED, offered).apply();
    }

    public boolean wasAnalysisGuideOffered() {
        return sharedPreferences.getBoolean(Constants.PREF_ANALYSIS_GUIDE_OFFERED, false);
    }

    public void setAnalysisGuideOffered(boolean offered) {
        editor.putBoolean(Constants.PREF_ANALYSIS_GUIDE_OFFERED, offered).apply();
    }

    public boolean wereAchievementsGuideOffered() {
        return sharedPreferences.getBoolean(Constants.PREF_ACHIEVEMENTS_GUIDE_OFFERED, false);
    }

    public void setAchievementsGuideOffered(boolean offered) {
        editor.putBoolean(Constants.PREF_ACHIEVEMENTS_GUIDE_OFFERED, offered).apply();
    }

    public boolean wasSettingsGuideOffered() {
        return sharedPreferences.getBoolean(Constants.PREF_SETTINGS_GUIDE_OFFERED, false);
    }

    public void setSettingsGuideOffered(boolean offered) {
        editor.putBoolean(Constants.PREF_SETTINGS_GUIDE_OFFERED, offered).apply();
    }

    // ==================== INTERVENCIONES ====================

    /**
     * Verifica si la intervención ya fue vista hoy
     */
    public boolean wasInterventionSeenToday() {
        long lastSeen = sharedPreferences.getLong(Constants.KEY_INTERVENTION_LAST_SEEN, 0);
        long today = getTodayTimestamp();
        return lastSeen >= today;
    }

    /**
     * Marca la intervención como vista hoy
     */
    public void markInterventionSeenToday() {
        long now = System.currentTimeMillis();
        editor.putLong(Constants.KEY_INTERVENTION_LAST_SEEN, now).apply();
    }

    /**
     * Obtiene el timestamp del inicio del día actual
     */
    private long getTodayTimestamp() {
        java.util.Calendar calendar = java.util.Calendar.getInstance();
        calendar.set(java.util.Calendar.HOUR_OF_DAY, 0);
        calendar.set(java.util.Calendar.MINUTE, 0);
        calendar.set(java.util.Calendar.SECOND, 0);
        calendar.set(java.util.Calendar.MILLISECOND, 0);
        return calendar.getTimeInMillis();
    }

    //--- UTILIDADES
    public LiveData<Boolean> getNotificationsEnabled() {
        return notificationsEnabled;
    }

    public boolean isNotificationsEnabled() {
        return sharedPreferences.getBoolean(Constants.PREF_NOTIFICATIONS_ENABLED, true);
    }

    public LiveData<Boolean> getBudgetNotifications() {
        return budgetNotifications;
    }

    public LiveData<Boolean> getAchievementNotifications() {
        return achievementNotifications;
    }

    public LiveData<String> getViewMode() {
        return viewMode;
    }

    public LiveData<String> getTheme() {
        return theme;
    }

    public LiveData<String> getLanguage() {
        return language;
    }


    public void setNotificationsEnabled(boolean enabled) {
        editor.putBoolean(Constants.PREF_NOTIFICATIONS_ENABLED, enabled).apply();
        notificationsEnabled.setValue(enabled);
    }

    public void setBudgetNotifications(boolean enabled) {
        editor.putBoolean(Constants.PREF_BUDGET_NOTIFICATIONS, enabled).apply();
        budgetNotifications.setValue(enabled);
    }

    public void setAchievementNotifications(boolean enabled) {
        editor.putBoolean(Constants.PREF_ACHIEVEMENT_NOTIFICATIONS, enabled).apply();
        achievementNotifications.setValue(enabled);
    }

    public void setViewMode(String viewModeValue) {
        editor.putString(Constants.PREF_VIEW, viewModeValue).apply();
        viewMode.setValue(viewModeValue);
    }

    public void setTheme(String themeValue) {
        editor.putString(Constants.PREF_THEME, themeValue).apply();
        theme.setValue(themeValue);
    }

    public void setLanguage(String lang) {
        editor.putString(Constants.PREF_LANGUAGE, lang).apply();
        language.setValue(lang);
    }

    public LiveData<Long> getLastSyncTime() {
        return lastSyncTime;
    }

    public void setLastSyncTime(long timestamp) {
        editor.putLong(Constants.PREF_LAST_SYNC_TIME, timestamp).apply();
        lastSyncTime.postValue(timestamp);
    }

    public void setPendingAchievementKey(String key) {
        sharedPreferences.edit().putString("pending_achievement_key", key).apply();
    }

    public String getPendingAchievementKey() {
        return sharedPreferences.getString("pending_achievement_key", null);
    }

    public boolean hasMilestoneBeenShown(String type, String periodStartDate) {
        return sharedPreferences.getBoolean("milestone_shown_" + type + "_" + periodStartDate, false);
    }

    public void setMilestoneShown(String type, String periodStartDate, boolean shown) {
        editor.putBoolean("milestone_shown_" + type + "_" + periodStartDate, shown).apply();
    }

    /**
     * Limpia todas las preferencias (excepto onboarding)
     */
    public void clearAll() {
        boolean onboarding = isOnboardingComplete();
        sharedPreferences.edit().clear().apply();
        setOnboardingComplete(onboarding);
        loadInitialValues();
    }

    /**
     * Reset completo (incluye onboarding)
     */
    public void resetAll() {
        sharedPreferences.edit().clear().commit();
        loadInitialValues();
    }

    /**
     * Exporta todas las preferencias como un String
     */
    public String exportPreferences() {
        return sharedPreferences.getAll().toString();
    }
}
