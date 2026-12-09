package asunfdiez.com.equilibra.utils;

/**
 * Clase que centraliza todas las constantes globales de la aplicación.
 * 
 * <p>Incluye formatos de fecha y hora, claves para SharedPreferences, nombres 
 * de tablas de la base de datos, identificadores de logros y otros valores 
 * estáticos configurables. Esta clase no es instanciable.</p>
 */
public final class Constants {

    private Constants() {
        throw new AssertionError("No se pueden instanciar constantes");
    }


    // Formatos estándar de tiempo y fecha
    public static final String TIME_FORMAT = "HH:mm";
    public static final String DATE_FORMAT = "dd/MM/yyyy";

    //---- CLAVES PARA PREFERENCIAS COMPARTIDAS (SHARED PREFERENCES)
    public static final String PREFS_NAME = "EquilibraPrefs";
    public static final String PREF_NOTIFICATIONS_ENABLED = "notifications_enabled";
    public static final String PREF_BUDGET_NOTIFICATIONS = "budget_notifications";
    public static final String PREF_ACHIEVEMENT_NOTIFICATIONS = "achievement_notifications";
    public static final String PREF_VIEW = "view";
    public static final String PREF_THEME = "theme";
    public static final String PREF_LANGUAGE = "language";
    public static final String PREF_HOME_GUIDE_OFFERED = "home_guide_offered";
    public static final String PREF_EXPENSE_GUIDE_OFFERED = "expense_guide_offered";
    public static final String PREF_BUDGET_GUIDE_OFFERED = "budget_guide_offered";
    public static final String PREF_PROFILE_GUIDE_OFFERED = "profile_guide_offered";
    public static final String PREF_ANALYSIS_GUIDE_OFFERED = "analysis_guide_offered";
    public static final String PREF_ACHIEVEMENTS_GUIDE_OFFERED = "achievements_guide_offered";
    public static final String PREF_SETTINGS_GUIDE_OFFERED = "settings_guide_offered";

    // Claves relacionadas con el proceso de Onboarding
    public static final String KEY_ONBOARDING_COMPLETE = "onboardingComplete";
    public static final String PREF_LAST_SYNC_TIME = "last_sync_time";
    public static final String USER_LEVEL_BEGINNER = "beginner";
    public static final String USER_LEVEL_INTERMEDIATE = "intermediate";
    public static final String USER_LEVEL_ADVANCED = "advanced";
    public static final String KEY_ONBOARDING_COMPLETED_AT = "onboardingCompletedAt";

    // Configuraciones de UI y animaciones
    public static final long FAB_ANIM_DURATION = 100;

    // Control de Intervenciones
    public static final String KEY_INTERVENTION_LAST_SEEN = "intervention_last_seen";

    // Duraciones de animación
    public static final int DURATION_SHORT = 100;
    public static final int DURATION_MEDIUM = 300;
    public static final int DURATION_LONG = 600;
    public static final int DURATION_PROGRESS = 500;

    // Delays
    public static final int DELAY_SHORT = 100;
    public static final int DELAY_MEDIUM = 200;
    public static final int DELAY_LONG = 300;

    // Valores de escala
    public static final float SCALE_PRESSED = 0.95f;
    public static final float SCALE_NORMAL = 1.0f;

    // Valores de transición
    public static final float TRANSITION_DISTANCE = 100f;
    public static final float OPTION_TRANSLATION_X = -20f;

    // Índices de preguntas
    public static final int QUESTION_INDEX_FIRST = 0;
    public static final int QUESTION_INDEX_SECOND = 1;
    public static final int TOTAL_QUESTIONS = 2;

    // IDs de respuesta ahorrar para algo específico
    public static final String ANSWER_ID_SAVE_SPECIFIC = "save-specific";


    // Formato de
    public static final String CURRENCY_FORMAT = "%.2f";

    // Factor de división para ahorro mensual
    public static final int MONTHLY_DIVISION_FACTOR = 6;


    // ========================================
    // DATABASE CONSTANTS
    // ========================================
    public static final String DATABASE_NAME = "equilibra.db";
    public static final int DATABASE_VERSION = 1;

    //Tabla UserProfile
    public static final String TABLE_USER_PROFILE = "user_profile";
    public static final String COLUMN_USER_WEEK_PROGRESS = "weekProgress";
    public static final String COLUMN_USER_DAY_COUNT = "dayCount";
    public static final String COLUMN_USER_MONTHLY_INCOME = "monthlyIncome";
    public static final String COLUMN_USER_INCOME_DAY = "incomeDay";
    public static final String COLUMN_USER_NAME = "name";


    // Tabla Expenses
    public static final String TABLE_EXPENSES = "expenses";
    public static final String COLUMN_EXPENSE_ID = "id";
    public static final String COLUMN_EXPENSE_TYPE = "type";
    // Tipos de transacción
    public static final String TYPE_EXPENSE = "expense";
    public static final String TYPE_INCOME = "income";
    public static final String AUTO_INCOME_DESCRIPTION = "Ingreso Mensual Automático";
    public static final String COLUMN_EXPENSE_AMOUNT = "amount";
    public static final String COLUMN_EXPENSE_CATEGORY = "category";
    public static final String COLUMN_EXPENSE_DESCRIPTION = "description";
    public static final String COLUMN_EXPENSE_TIMESTAMP = "timestamp";


    // Tabla Budgets
    public static final String TABLE_BUDGETS = "budgets";

    // Tabla Achievements
    public static final String TABLE_ACHIEVEMENTS = "achievements";
    public static final String COLUMN_ACHIEVEMENT_TITLE = "title";

    // Tabla Categories
    public static final String TABLE_CATEGORIES = "categories";
    public static final String COLUMN_CATEGORY_ID = "id";
    public static final String COLUMN_CATEGORY_NAME = "name";

    // Tabla Saving Goals
    public static final String TABLE_SAVING_GOALS = "saving_goals";

    // Tabla User XP
    public static final String TABLE_USER_XP = "user_xp";

    // Tabla Streak
    public static final String TABLE_STREAK = "streak";

    // Tabla Intervention Log
    public static final String TABLE_INTERVENTION_LOG = "intervention_log";
    public static final String COLUMN_INTERVENTION_USER_ID = "userId";
    public static final String COLUMN_INTERVENTION_TIMESTAMP = "timestamp";

    // Tabla Alternatives
    public static final String TABLE_ALTERNATIVES = "alternatives";

    // Umbrales para intervenciones
    public static final double HIGH_EXPENSE_THRESHOLD = 0.8; // 80% del ingreso

    // ========== ACHIEVEMENT KEYS ==========
    // Conteo de gastos
    public static final String ACHIEVEMENT_FIRST_EXPENSE = "first_expense";
    public static final String ACHIEVEMENT_10_EXPENSES = "10_expenses";
    public static final String ACHIEVEMENT_50_EXPENSES = "50_expenses";
    public static final String ACHIEVEMENT_100_EXPENSES = "100_expenses";
    public static final String ACHIEVEMENT_500_EXPENSES = "500_expenses";

    // Rachas
    public static final String ACHIEVEMENT_WEEK_STREAK = "week_streak";
    public static final String ACHIEVEMENT_MONTH_STREAK = "month_streak";
    public static final String ACHIEVEMENT_100_DAYS_STREAK = "100_days_streak";

    // Presupuesto
    public static final String ACHIEVEMENT_CREATE_BUDGET = "create_budget";
    public static final String ACHIEVEMENT_UNDER_BUDGET_WEEK = "under_budget_week";
    public static final String ACHIEVEMENT_UNDER_BUDGET_MONTH = "under_budget_month";

    // Categorías
    public static final String ACHIEVEMENT_CATEGORY_EXPLORER = "category_explorer";
    public static final String ACHIEVEMENT_CATEGORY_MASTER = "category_master";

    // Ahorro
    public static final String ACHIEVEMENT_SAVER_50 = "saver_50";
    public static final String ACHIEVEMENT_SAVER_100 = "saver_100";
    public static final String ACHIEVEMENT_SAVER_500 = "saver_500";

    // ========== FORMATOS ==========
    public static final String DATETIME_FORMAT = "dd/MM/yyyy HH:mm";

    // ========== MONEDAS ==========
    public static final String CURRENCY_EUR = "EUR";
    public static final String CURRENCY_USD = "USD";
    public static final String CURRENCY_GBP = "GBP";


}
