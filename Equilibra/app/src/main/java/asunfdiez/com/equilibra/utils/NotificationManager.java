package asunfdiez.com.equilibra.utils;

import android.app.NotificationChannel;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.util.Calendar;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import asunfdiez.com.equilibra.R;
import asunfdiez.com.equilibra.activities.AchievementsActivity;
import asunfdiez.com.equilibra.activities.MainActivity;
import asunfdiez.com.equilibra.models.Achievement;
import asunfdiez.com.equilibra.models.Budget;
import asunfdiez.com.equilibra.workers.BudgetNotificationWorker;
import asunfdiez.com.equilibra.workers.InactivityNotificationWorker;
import asunfdiez.com.equilibra.workers.NotificationWorker;

/**
 * Gestor centralizado de notificaciones locales y tareas periódicas de aviso en la aplicación.
 *
 * <p>Se encarga de registrar los canales de notificación necesarios, programar y cancelar los
 * {@link androidx.work.WorkManager} diarios (consejo diario, recordatorio de inactividad y
 * resumen de presupuesto), así como de emitir notificaciones inmediatas al desbloquear logros
 * o alcanzar el umbral del 80 % del presupuesto mensual.</p>
 */
public class NotificationManager {

    private static final String TAG = "NotificationManager";

    private static final String DAILY_ADVICE_WORK_NAME = "daily_advice_notification";
    private static final String BUDGET_WORK_NAME = "budget_summary_notification";
    private static final String INACTIVITY_WORK_NAME = "inactivity_reminder_notification";
    private static final String BUDGET_THRESHOLD_CHANNEL_ID = "equilibra_budget_threshold";
    private static final String BUDGET_THRESHOLD_LAST_ALERT = "budget_threshold_last_alert";
    private static final int BUDGET_THRESHOLD_NOTIFICATION_ID = 1004;
    private static final double BUDGET_THRESHOLD_RATIO = 0.8;

    /**
     * Crea los canales de notificación de la aplicación y programa las tareas periódicas diarias
     * mediante {@link WorkManager}: consejo financiero (08:00), recordatorio de inactividad
     * (19:00) y resumen de presupuesto (21:30).
     *
     * @param context Contexto de la aplicación necesario para registrar canales y encolar trabajos.
     */
    public static void scheduleDailyNotifications(@NonNull Context context) {
        NotificationWorker.createNotificationChannel(context);
        BudgetNotificationWorker.createNotificationChannel(context);
        InactivityNotificationWorker.createNotificationChannel(context);
        createAchievementChannel(context);

        // 1. Consejos diarios a las 08:00
        long delayAdvice = calculateInitialDelay(8, 0);
        PeriodicWorkRequest adviceWork = new PeriodicWorkRequest.Builder(NotificationWorker.class, 1, TimeUnit.DAYS)
                .setInitialDelay(delayAdvice, TimeUnit.MINUTES)
                .addTag(TAG)
                .build();
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(DAILY_ADVICE_WORK_NAME, ExistingPeriodicWorkPolicy.REPLACE, adviceWork);

        // 2. Inactividad a las 19:00
        long delayInactivity = calculateInitialDelay(19, 0);
        PeriodicWorkRequest inactivityWork = new PeriodicWorkRequest.Builder(InactivityNotificationWorker.class, 1, TimeUnit.DAYS)
                .setInitialDelay(delayInactivity, TimeUnit.MINUTES)
                .addTag(TAG)
                .build();
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(INACTIVITY_WORK_NAME, ExistingPeriodicWorkPolicy.REPLACE, inactivityWork);

        // 3. Resumen de presupuesto a las 21:30
        long delayBudget = calculateInitialDelay(21, 30);
        PeriodicWorkRequest budgetWork = new PeriodicWorkRequest.Builder(BudgetNotificationWorker.class, 1, TimeUnit.DAYS)
                .setInitialDelay(delayBudget, TimeUnit.MINUTES)
                .addTag(TAG)
                .build();
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(BUDGET_WORK_NAME, ExistingPeriodicWorkPolicy.REPLACE, budgetWork);

        android.util.Log.d(TAG, "Todas las notificaciones diarias programadas.");
    }

    /**
     * Cancela todas las tareas periódicas de notificaciones diarias registradas en
     * {@link WorkManager}.
     *
     * @param context Contexto de la aplicación utilizado para obtener la instancia de {@link WorkManager}.
     */
    public static void cancelDailyNotifications(@NonNull Context context) {
        WorkManager.getInstance(context).cancelUniqueWork(DAILY_ADVICE_WORK_NAME);
        WorkManager.getInstance(context).cancelUniqueWork(BUDGET_WORK_NAME);
        WorkManager.getInstance(context).cancelUniqueWork(INACTIVITY_WORK_NAME);
        android.util.Log.d(TAG, "Notificaciones canceladas");
    }

    /**
     * Envía una notificación inmediata informando al usuario de que ha desbloqueado un nuevo logro,
     * siempre que las alertas de logros estén habilitadas en las preferencias.
     *
     * @param context     Contexto de la aplicación.
     * @param achievement Logro desbloqueado cuyo título, descripción y puntos se mostrarán.
     */
    public static void sendAchievementNotification(@NonNull Context context, @NonNull Achievement achievement) {
        boolean achievementNotifsEnabled = context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(Constants.PREF_ACHIEVEMENT_NOTIFICATIONS, true);

        if (!achievementNotifsEnabled) return;

        android.app.NotificationManager notificationManager =
                (android.app.NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        Intent intent = new Intent(context, AchievementsActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, "equilibra_achievement_unlock")
                .setSmallIcon(R.drawable.ic_achievement_unlocked)
                .setContentTitle("🏆 ¡Nueva medalla conseguida!")
                .setContentText(achievement.getTitle() + " (+" + achievement.getPoints() + " pts)")
                .setStyle(new NotificationCompat.BigTextStyle().bigText(achievement.getDescription() + "\n\n+" + achievement.getPoints() + " pts"))
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH);

        if (notificationManager != null) {
            createAchievementChannel(context);
            notificationManager.notify((int) System.currentTimeMillis(), builder.build());
        }
    }

    /**
     * Evalúa si el gasto mensual ha alcanzado el 80 % del presupuesto activo y, en caso
     * afirmativo, emite una notificación de aviso una sola vez por periodo mensual y presupuesto.
     *
     * <p>Comprueba previamente que el presupuesto esté habilitado, que el usuario mantenga activas
     * las notificaciones generales y de presupuesto, y que la aplicación disponga del permiso
     * {@code POST_NOTIFICATIONS} cuando sea requerido.</p>
     *
     * @param context         Contexto de la aplicación.
     * @param budget          Presupuesto activo a evaluar; si es {@code null} no se realiza ninguna acción.
     * @param monthlyExpenses Importe total gastado en el mes en curso.
     */
    public static synchronized void notifyBudgetThresholdReached(
            @NonNull Context context,
            @Nullable Budget budget,
            double monthlyExpenses) {
        if (budget == null || !budget.isEnabled()
                || !isBudgetThresholdReached(monthlyExpenses, budget.getMonthlyBudget())) {
            return;
        }

        android.content.SharedPreferences preferences = context.getSharedPreferences(
                Constants.PREFS_NAME, Context.MODE_PRIVATE);
        if (!preferences.getBoolean(Constants.PREF_NOTIFICATIONS_ENABLED, true)
                || !preferences.getBoolean(Constants.PREF_BUDGET_NOTIFICATIONS, true)) {
            return;
        }

        // Evitar repetir la alerta más de una vez para el mismo presupuesto dentro del mismo mes
        Calendar now = Calendar.getInstance();
        String alertPeriod = String.format(
                Locale.ROOT, "%d:%04d-%02d",
                budget.getId(), now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1);
        if (alertPeriod.equals(preferences.getString(BUDGET_THRESHOLD_LAST_ALERT, null))) {
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(context);
        if (!notificationManager.areNotificationsEnabled()) {
            return;
        }

        createBudgetThresholdChannel(context);
        Intent intent = new Intent(context, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String message = context.getString(
                R.string.budget_threshold_notification_message,
                monthlyExpenses,
                budget.getCurrencySymbol(),
                budget.getMonthlyBudget());
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, BUDGET_THRESHOLD_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_fea_receipt_euro)
                .setContentTitle(context.getString(R.string.budget_threshold_notification_title))
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH);

        notificationManager.notify(BUDGET_THRESHOLD_NOTIFICATION_ID, builder.build());
        preferences.edit().putString(BUDGET_THRESHOLD_LAST_ALERT, alertPeriod).apply();
    }

    /**
     * Devuelve una descripción legible con las horas programadas para las notificaciones diarias.
     *
     * @return Cadena con el horario de envío de las notificaciones diarias.
     */
    @NonNull
    public static String getScheduledTime() {
        return "08:00, 19:00 y 21:30";
    }

    /**
     * Comprueba si el gasto acumulado del mes ha alcanzado o superado el umbral del 80 % del
     * presupuesto mensual configurado.
     *
     * @param monthlyExpenses Importe total gastado en el mes.
     * @param monthlyBudget   Límite de presupuesto mensual configurado.
     * @return {@code true} si existe presupuesto positivo y se alcanza el umbral; {@code false} en
     *         caso contrario.
     */
    static boolean isBudgetThresholdReached(double monthlyExpenses, double monthlyBudget) {
        return monthlyBudget > 0 && monthlyExpenses >= monthlyBudget * BUDGET_THRESHOLD_RATIO;
    }

    /**
     * Crea o actualiza el canal de notificaciones empleado para las alertas de umbral de presupuesto.
     *
     * @param context Contexto de la aplicación.
     */
    private static void createBudgetThresholdChannel(@NonNull Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;

        NotificationChannel channel = new NotificationChannel(
                BUDGET_THRESHOLD_CHANNEL_ID,
                context.getString(R.string.budget_threshold_notification_channel),
                android.app.NotificationManager.IMPORTANCE_HIGH);
        channel.setDescription(context.getString(R.string.budget_threshold_notification_channel_description));
        android.app.NotificationManager notificationManager =
                (android.app.NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager != null) {
            notificationManager.createNotificationChannel(channel);
        }
    }

    /**
     * Crea o actualiza el canal de notificaciones utilizado al desbloquear logros y medallas.
     *
     * @param context Contexto de la aplicación.
     */
    private static void createAchievementChannel(@NonNull Context context) {
        NotificationChannel channel = new NotificationChannel(
                "equilibra_achievement_unlock",
                "Logros y Medallas",
                android.app.NotificationManager.IMPORTANCE_HIGH
        );
        channel.setDescription("Notificaciones al conseguir nuevas medallas y logros");
        android.app.NotificationManager notificationManager =
                (android.app.NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager != null) {
            notificationManager.createNotificationChannel(channel);
        }
    }

    /**
     * Calcula los minutos restantes hasta la próxima ocurrencia de la hora y minuto indicados.
     * Si la hora objetivo ya ha pasado en el día actual, se programa para el día siguiente.
     *
     * @param hour   Hora del día en formato de 24 horas (0–23).
     * @param minute Minuto de la hora (0–59).
     * @return Retraso inicial en minutos hasta la siguiente ejecución programada.
     */
    private static long calculateInitialDelay(int hour, int minute) {
        Calendar now = Calendar.getInstance();
        Calendar scheduledTime = Calendar.getInstance();

        scheduledTime.set(Calendar.HOUR_OF_DAY, hour);
        scheduledTime.set(Calendar.MINUTE, minute);
        scheduledTime.set(Calendar.SECOND, 0);

        if (now.after(scheduledTime)) {
            scheduledTime.add(Calendar.DAY_OF_MONTH, 1);
        }

        long differenceMillis = scheduledTime.getTimeInMillis() - now.getTimeInMillis();
        return differenceMillis / (1000 * 60);
    }
}
