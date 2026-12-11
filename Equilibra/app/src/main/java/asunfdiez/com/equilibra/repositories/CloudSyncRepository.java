package asunfdiez.com.equilibra.repositories;

import android.content.Context;
import android.util.Log;

import androidx.work.BackoffPolicy;
import androidx.work.Constraints;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;
import androidx.lifecycle.Observer;
import androidx.lifecycle.LiveData;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.WriteBatch;
import com.google.android.gms.tasks.Tasks;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import asunfdiez.com.equilibra.database.AppDatabase;
import asunfdiez.com.equilibra.models.Achievement;
import asunfdiez.com.equilibra.models.Alternative;
import asunfdiez.com.equilibra.models.Budget;
import asunfdiez.com.equilibra.models.Expense;
import asunfdiez.com.equilibra.models.ExpenseDeletion;
import asunfdiez.com.equilibra.models.ExpenseCategory;
import asunfdiez.com.equilibra.models.InterventionLog;
import asunfdiez.com.equilibra.models.SavingGoal;
import asunfdiez.com.equilibra.models.Streak;
import asunfdiez.com.equilibra.models.UserProfile;
import asunfdiez.com.equilibra.models.UserXP;
import asunfdiez.com.equilibra.models.XPAuditLog;
import asunfdiez.com.equilibra.utils.SharedPrefsManager;
import asunfdiez.com.equilibra.workers.CloudSyncWorker;

/**
 * Repositorio para la sincronización de datos con Firebase Cloud Firestore.
 * 
 * <p>Maneja la subida de los datos locales de SQLite a la nube como una copia de seguridad 
 * sincronizada. Utiliza Firestore para almacenar las entidades bajo el UID del usuario 
 * autenticado.</p>
 */
public class CloudSyncRepository {
    private static final String TAG = "CloudSyncRepository";
    private final FirebaseFirestore db;
    private final FirebaseAuth auth;
    private final Context context;

    public CloudSyncRepository(Context context) {
        this.context = context.getApplicationContext();
        this.db = FirebaseFirestore.getInstance();
        this.auth = FirebaseAuth.getInstance();
    }

    /**
     * Programa una tarea de sincronización inmediata.
     */
    public void scheduleImmediateSync() {
        scheduleImmediateSync(null);
    }

    /**
     * Programa una tarea de sincronización inmediata con un callback.
     * @param callback Callback que se ejecutará al finalizar la tarea.
     * @return Acción para retirar la observación antes de que finalice el trabajo.
     */
    public Runnable scheduleImmediateSync(OnSyncCompleteListener callback) {
        if (!isAuthenticated()) {
            if (callback != null) {
                callback.onComplete(false);
            }
            return () -> { };
        }

        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();

        OneTimeWorkRequest syncRequest = new OneTimeWorkRequest.Builder(CloudSyncWorker.class)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
                .build();

        WorkManager workManager = WorkManager.getInstance(context);
        workManager.enqueue(syncRequest);

        if (callback == null) {
            return () -> { };
        }

        LiveData<WorkInfo> workInfoLiveData =
                workManager.getWorkInfoByIdLiveData(syncRequest.getId());
        Observer<WorkInfo> observer = new Observer<WorkInfo>() {
            @Override
            public void onChanged(WorkInfo workInfo) {
                if (workInfo != null && workInfo.getState().isFinished()) {
                    workInfoLiveData.removeObserver(this);
                    callback.onComplete(workInfo.getState() == WorkInfo.State.SUCCEEDED);
                }
            }
        };
        workInfoLiveData.observeForever(observer);
        return () -> workInfoLiveData.removeObserver(observer);
    }

    /**
     * Asegura que el usuario esté autenticado antes de realizar la sincronización.
     */
    public void ensureAuthenticated(OnAuthCompleteListener listener) {
        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser != null) {
            listener.onSuccess(currentUser.getUid());
        } else {
            Log.w(TAG, "ensureAuthenticated: No hay usuario autenticado.");
            listener.onFailure(new Exception("Usuario no autenticado"));
        }
    }

    /**
     * Sincroniza todos los datos locales con la nube (Push + Pull).
     */
    public void syncAll(String uid) throws Exception {
        pushAllSync(uid);
        pullAllSync(uid);
    }

    public void pullAllSync(String uid) throws Exception {
        AppDatabase dbLocal = AppDatabase.getInstance(context);
        AppDatabase.ensureInitialDataSync(context);
        UserProfile localProfile = dbLocal.userProfileDao().getUserProfileSync();
        if (localProfile == null) {
            throw new IllegalStateException("Cannot pull cloud data without a local user profile");
        }
        long localUserId = localProfile.getId();

        com.google.firebase.firestore.DocumentSnapshot profileDoc = Tasks.await(
                db.collection("users").document(uid).get());
        if (profileDoc.exists()) {
            UserProfile remoteProfile = profileDoc.toObject(UserProfile.class);
            if (remoteProfile != null) {
                remoteProfile.setId(localUserId);
                if ((remoteProfile.getPhotoUrl() == null || remoteProfile.getPhotoUrl().isEmpty())
                        && localProfile.getPhotoUrl() != null && !localProfile.getPhotoUrl().isEmpty()) {
                    remoteProfile.setPhotoUrl(localProfile.getPhotoUrl());
                }
                if ((remoteProfile.getName() == null || remoteProfile.getName().isEmpty())
                        && localProfile.getName() != null && !localProfile.getName().isEmpty()) {
                    remoteProfile.setName(localProfile.getName());
                }
                if ((remoteProfile.getEmail() == null || remoteProfile.getEmail().isEmpty())
                        && localProfile.getEmail() != null && !localProfile.getEmail().isEmpty()) {
                    remoteProfile.setEmail(localProfile.getEmail());
                }
                dbLocal.userProfileDao().insertOrUpdate(remoteProfile);
            }
        }

        List<ExpenseCategory> remoteCategories =
                downloadCollection(uid, "expenseCategories", ExpenseCategory.class);
        Map<Long, Long> categoryIdMapping = new HashMap<>();
        dbLocal.runInTransaction(() -> {
            for (ExpenseCategory category : remoteCategories) {
                long remoteId = category.getId();
                ExpenseCategory localByName =
                        dbLocal.expenseCategoryDao().getCategoryByName(category.getName());
                ExpenseCategory localById =
                        dbLocal.expenseCategoryDao().getCategoryById(remoteId);
                if (localByName != null) {
                    category.setId(localByName.getId());
                    dbLocal.expenseCategoryDao().updateExpenseCategory(category);
                    categoryIdMapping.put(remoteId, localByName.getId());
                } else if (localById != null
                        && Objects.equals(localById.getIconName(), category.getIconName())) {
                    category.setId(localById.getId());
                    dbLocal.expenseCategoryDao().updateExpenseCategory(category);
                    categoryIdMapping.put(remoteId, localById.getId());
                } else {
                    if (localById != null) {
                        category.setId(0);
                    }
                    long localId = dbLocal.expenseCategoryDao().insertExpenseCategory(category);
                    categoryIdMapping.put(remoteId, localId);
                }
            }
        });

        Set<Long> localCategoryIds = new HashSet<>();
        for (ExpenseCategory category : dbLocal.expenseCategoryDao().getCategories()) {
            localCategoryIds.add(category.getId());
        }

        List<Alternative> alternatives =
                downloadCollection(uid, "alternatives", Alternative.class);
        List<Achievement> achievements =
                downloadCollection(uid, "achievements", Achievement.class);
        List<Budget> budgets = downloadCollection(uid, "budgets", Budget.class);
        List<Expense> expenses = downloadCollection(uid, "expenses", Expense.class);
        List<InterventionLog> interventionLogs =
                downloadCollection(uid, "interventionLogs", InterventionLog.class);
        List<SavingGoal> savingGoals =
                downloadCollection(uid, "savingGoals", SavingGoal.class);
        List<Streak> streaks = downloadStreaks(uid);
        List<UserXP> userXpRecords = downloadCollection(uid, "userXP", UserXP.class);
        List<XPAuditLog> xpAuditLogs =
                downloadCollection(uid, "xpAuditLogs", XPAuditLog.class);

        dbLocal.runInTransaction(() -> {
            for (Alternative alternative : alternatives) {
                Long localCategoryId = categoryIdMapping.get(alternative.getCategoryId());
                if (localCategoryId != null) {
                    alternative.setCategoryId(localCategoryId);
                    dbLocal.alternativeDao().insertAlternative(alternative);
                }
            }
            for (Achievement achievement : achievements) {
                achievement.setUserId(localUserId);
                Achievement localAchievement =
                        dbLocal.achievementDao().getAchievementByKey(achievement.getKey());
                if (localAchievement != null) {
                    achievement.setId(localAchievement.getId());
                }
                dbLocal.achievementDao().insertAchievement(achievement);
            }
            for (Budget budget : budgets) {
                budget.setUserId(localUserId);
                dbLocal.budgetDao().insert(budget);
            }
            for (Expense expense : expenses) {
                normalizeExpenseForLocalUser(
                        expense, localUserId, localCategoryIds, categoryIdMapping);
                dbLocal.expenseDao().insertExpense(expense);
            }
            for (InterventionLog log : interventionLogs) {
                log.setUserId(localUserId);
                dbLocal.interventionLogDao().insertInterventionLog(log);
            }
            for (SavingGoal goal : savingGoals) {
                goal.setUserId(localUserId);
                dbLocal.savingGoalDao().insertOrUpdateSavingGoal(goal);
            }
            for (Streak streak : streaks) {
                streak.setUserId(localUserId);
                Streak localStreak = dbLocal.streakDao()
                        .getStreakByTypeAndPeriodSync(
                                localUserId, streak.getType(), streak.getPeriodStartDate());
                if (localStreak == null) {
                    streak.setId(0);
                    long localId = dbLocal.streakDao().insertStreak(streak);
                    if (localId != -1) {
                        streak.setId(localId);
                    }
                } else {
                    mergeStreakProgress(localStreak, streak);
                    dbLocal.streakDao().updateStreak(localStreak);
                }
            }
            for (UserXP userXP : userXpRecords) {
                userXP.setUserId(localUserId);
                UserXP localUserXP = dbLocal.userXPDao().getUserXPByUserId(localUserId);
                if (localUserXP != null) {
                    userXP.setId(localUserXP.getId());
                }
                dbLocal.userXPDao().insertUserXP(userXP);
            }
            for (XPAuditLog log : xpAuditLogs) {
                log.setUserId(localUserId);
                dbLocal.xpAuditLogDao().insertLog(log);
            }
        });
    }

    static void normalizeExpenseForLocalUser(
            Expense expense, long localUserId, Set<Long> localCategoryIds) {
        normalizeExpenseForLocalUser(expense, localUserId, localCategoryIds, new HashMap<>());
    }

    private static void normalizeExpenseForLocalUser(
            Expense expense, long localUserId, Set<Long> localCategoryIds,
            Map<Long, Long> categoryIdMapping) {
        expense.setUserId(localUserId);
        Long categoryId = expense.getCategory();
        if (categoryId != null) {
            Long localCategoryId = categoryIdMapping.get(categoryId);
            if (localCategoryId != null) {
                expense.setCategory(localCategoryId);
            } else if (!localCategoryIds.contains(categoryId)) {
                Log.w(TAG, "Expense " + expense.getId()
                        + " references missing category " + categoryId
                        + "; saving it without a category");
                expense.setCategory(null);
            }
        }

    }

    private List<Streak> downloadStreaks(String uid) throws Exception {
        com.google.firebase.firestore.QuerySnapshot snapshot = Tasks.await(
                db.collection("users").document(uid).collection("streaks").get());
        List<Streak> streaks = new ArrayList<>();
        for (DocumentSnapshot document : snapshot.getDocuments()) {
            Streak streak = document.toObject(Streak.class);
            if (streak == null) {
                continue;
            }

            if (!Streak.TYPE_RECORDING.equals(streak.getType())
                    && !Streak.TYPE_BUDGET.equals(streak.getType())) {
                Log.w(TAG, "Ignoring streak with unsupported type in document " + document.getId());
                continue;
            }

            Object progress = document.get("currentProgress");
            if (!(progress instanceof Number)) {
                progress = document.get("consecutiveDays");
            }
            if (progress instanceof Number) {
                streak.setCurrentProgress(((Number) progress).intValue());
            }

            String lastActivityDate = document.getString("lastQualifyingActivityDate");
            if (lastActivityDate == null) {
                lastActivityDate = document.getString("lastActivityDate");
                streak.setLastQualifyingActivityDate(lastActivityDate);
            }
            if (streak.getPeriodStartDate() == null) {
                String periodReference = lastActivityDate;
                if (periodReference == null) {
                    periodReference = document.getString("startDate");
                }
                LocalDate referenceDate = periodReference == null
                        ? LocalDate.now() : LocalDate.parse(periodReference);
                streak.setPeriodStartDate(Streak.getPeriodStartDate(referenceDate));
            }
            boolean hasPeriodInCloud = document.getString("periodStartDate") != null;
            boolean hasCurrentProgressInCloud = document.contains("currentProgress");
            if (streak.getTargetProgress() <= 0) {
                streak.setTargetProgress(7);
            }
            streak.setActive(streak.getPeriodStartDate()
                    .equals(Streak.getPeriodStartDate(LocalDate.now())));
            if (!hasPeriodInCloud && !hasCurrentProgressInCloud
                    && streak.getCurrentProgress() <= 0 && streak.getMaxStreakRecord() <= 0) {
                continue;
            }
            streaks.add(streak);
        }
        return streaks;
    }

    private static void mergeStreakProgress(Streak localStreak, Streak remoteStreak) {
        int dateComparison = compareDates(
                remoteStreak.getLastQualifyingActivityDate(),
                localStreak.getLastQualifyingActivityDate());
        if (dateComparison > 0) {
            long localId = localStreak.getId();
            remoteStreak.setId(localId);
            remoteStreak.setUserId(localStreak.getUserId());
            copyStreakState(remoteStreak, localStreak);
        }
        localStreak.setCurrentProgress(Math.max(
                localStreak.getCurrentProgress(), remoteStreak.getCurrentProgress()));
        localStreak.setTargetProgress(Math.max(
                localStreak.getTargetProgress(), remoteStreak.getTargetProgress()));
        localStreak.setMaxStreakRecord(Math.max(
                localStreak.getMaxStreakRecord(), remoteStreak.getMaxStreakRecord()));
        localStreak.setActive(localStreak.getPeriodStartDate()
                .equals(Streak.getPeriodStartDate(LocalDate.now())));
    }

    private static void copyStreakState(Streak source, Streak target) {
        target.setId(source.getId());
        target.setUserId(source.getUserId());
        target.setType(source.getType());
        target.setPeriodStartDate(source.getPeriodStartDate());
        target.setLastQualifyingActivityDate(source.getLastQualifyingActivityDate());
        target.setActive(source.isActive());
        target.setCurrentProgress(source.getCurrentProgress());
        target.setTargetProgress(source.getTargetProgress());
        target.setMaxStreakRecord(source.getMaxStreakRecord());
    }

    private static int compareDates(String left, String right) {
        if (left == null) return right == null ? 0 : -1;
        if (right == null) return 1;
        return left.compareTo(right);
    }

    public void pushAllSync(String uid) throws Exception {
        syncExpensesSync(uid);
        UserProfile profile = AppDatabase.getInstance(context).userProfileDao().getUserProfileSync();
        if (profile != null) {
            syncUserProfileSync(uid, profile);
        }
        syncBudgetsSync(uid);
        syncStreaksSync(uid);
        AppDatabase localDb = AppDatabase.getInstance(context);
        uploadCollection(uid, "expenseCategories",
                localDb.expenseCategoryDao().getCategories(), item -> String.valueOf(item.getId()));
        uploadCollection(uid, "alternatives",
                localDb.alternativeDao().getAllAlternatives(), item -> String.valueOf(item.getId()));
        uploadCollection(uid, "achievements",
                localDb.achievementDao().getAllAchievementsSync(), item -> String.valueOf(item.getId()));
        uploadCollection(uid, "interventionLogs",
                localDb.interventionLogDao().getAllInterventionLogsSync(),
                item -> String.valueOf(item.getId()));
        uploadCollection(uid, "savingGoals",
                localDb.savingGoalDao().getAllSavingGoalsSync(), item -> String.valueOf(item.getId()));
        uploadCollection(uid, "userXP",
                localDb.userXPDao().getAllUserXpSync(), item -> String.valueOf(item.getId()));
        uploadCollection(uid, "xpAuditLogs",
                localDb.xpAuditLogDao().getAllXpAuditLogsSync(),
                item -> String.valueOf(item.getId()));
    }

    private <T> List<T> downloadCollection(String uid, String collectionName, Class<T> type)
            throws Exception {
        com.google.firebase.firestore.QuerySnapshot snapshot = Tasks.await(
                db.collection("users").document(uid).collection(collectionName).get());
        return snapshot.toObjects(type);
    }

    private <T> void uploadCollection(
            String uid, String collectionName, List<T> records, Function<T, String> documentId)
            throws Exception {
        if (records == null || records.isEmpty()) {
            return;
        }
        for (int start = 0; start < records.size(); start += 500) {
            WriteBatch batch = db.batch();
            int end = Math.min(start + 500, records.size());
            for (int index = start; index < end; index++) {
                T record = records.get(index);
                batch.set(db.collection("users").document(uid)
                        .collection(collectionName).document(documentId.apply(record)), record);
            }
            Tasks.await(batch.commit());
        }
    }

    /**
     * Sincroniza todos los gastos locales con la nube.
     */
    public void syncExpenses(String uid) {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            try {
                syncExpensesSync(uid);
            } catch (Exception e) {
                Log.e(TAG, "Error al sincronizar gastos", e);
            } finally {
                executor.shutdown();
            }
        });
    }

    // Versión síncrona para ser llamada desde hilos secundarios o Workers
    public void syncExpensesSync(String uid) throws Exception {
        AppDatabase localDb = AppDatabase.getInstance(context);
        UserProfile profile = localDb.userProfileDao().getUserProfileSync();
        if (profile == null) {
            throw new IllegalStateException("Cannot sync expenses without a user profile");
        }

        List<ExpenseDeletion> deletions =
                localDb.expenseDeletionDao().getPendingDeletions(profile.getId());
        for (int start = 0; start < deletions.size(); start += 500) {
            WriteBatch batch = db.batch();
            int end = Math.min(start + 500, deletions.size());
            for (int index = start; index < end; index++) {
                ExpenseDeletion deletion = deletions.get(index);
                batch.delete(db.collection("users").document(uid)
                        .collection("expenses").document(String.valueOf(deletion.getExpenseId())));
            }
            Tasks.await(batch.commit());
            for (int index = start; index < end; index++) {
                ExpenseDeletion deletion = deletions.get(index);
                localDb.expenseDeletionDao().delete(
                        deletion.getUserId(), deletion.getExpenseId());
            }
        }

        List<Expense> expenses = localDb.expenseDao().getAllExpenses();
        uploadCollection(uid, "expenses", expenses, item -> String.valueOf(item.getId()));
    }

    /**
     * Sincroniza los presupuestos locales con la nube.
     */
    public void syncBudgetsSync(String uid) throws Exception {
        List<Budget> budgets = AppDatabase.getInstance(context).budgetDao().getAllBudgetsSync();
        uploadCollection(uid, "budgets", budgets, item -> String.valueOf(item.getId()));
    }

    /**
     * Sincroniza las rachas locales con la nube.
     */
    public void syncStreaksSync(String uid) throws Exception {
        List<Streak> streaks = AppDatabase.getInstance(context).streakDao().getAllStreaks();
        uploadCollection(uid, "streaks", streaks,
                item -> item.getType() + "_" + item.getPeriodStartDate());
    }

    /**
     * Sincroniza el perfil de usuario.
     */
    public void syncUserProfile(String uid, UserProfile profile) {
        if (profile == null) return;
        db.collection("users").document(uid).set(profile)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Perfil sincronizado");
                    SharedPrefsManager.getInstance(context).setLastSyncTime(System.currentTimeMillis());
                })
                .addOnFailureListener(e -> Log.e(TAG, "Error al sincronizar perfil", e));
    }

    /**
     * Versión síncrona de sincronización de perfil (sin LiveData/Async manual en la llamada).
     */
    public void syncUserProfileSync(String uid, UserProfile profile) throws Exception {
        if (profile == null) return;
        Tasks.await(db.collection("users").document(uid).set(profile));
        Log.d(TAG, "Perfil sincronizado correctamente");
    }

    /**
     * Inicia sesión en Firebase usando un token de ID de Google.
     */
    public void loginWithGoogle(String idToken, OnAuthCompleteListener listener) {
        Log.d(TAG, "loginWithGoogle: Iniciando con token");
        com.google.firebase.auth.AuthCredential credential = com.google.firebase.auth.GoogleAuthProvider.getCredential(idToken, null);
        
        auth.signInWithCredential(credential).addOnCompleteListener(task -> {
            if (task.isSuccessful() && auth.getCurrentUser() != null) {
                Log.d(TAG, "loginWithGoogle: Éxito en Firebase. UID: " + auth.getCurrentUser().getUid());
                listener.onSuccess(auth.getCurrentUser().getUid());
            } else {
                Log.e(TAG, "loginWithGoogle: Error en Firebase", task.getException());
                listener.onFailure(task.getException());
            }
        });
    }

    /**
     * Cierra la sesión actual.
     */
    public void logout() {
        auth.signOut();
    }

    /**
     * Obtiene el email del usuario autenticado actual.
     */
    public String getCurrentUserEmail() {
        FirebaseUser user = auth.getCurrentUser();
        return user != null ? user.getEmail() : null;
    }


    /**
     * Verifica si el usuario está autenticado.
     */
    public boolean isAuthenticated() {
        FirebaseUser user = auth.getCurrentUser();
        return user != null;
    }

    public interface OnAuthCompleteListener {
        void onSuccess(String uid);
        void onFailure(Exception e);
    }

    public interface OnSyncCompleteListener {
        void onComplete(boolean success);
    }
}
