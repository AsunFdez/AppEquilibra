package asunfdiez.com.equilibra.utils;

import android.app.Activity;
import android.content.Intent;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.concurrent.Executors;

import asunfdiez.com.equilibra.R;
import asunfdiez.com.equilibra.activities.LegalDocumentActivity;
import asunfdiez.com.equilibra.database.AppDatabase;
import asunfdiez.com.equilibra.models.UserProfile;

/**
 * Utilidad para informar al usuario y solicitar la aceptación de los Términos y Condiciones
 * mediante un checkbox habilitado únicamente tras leer los términos.
 */
public class TermsAcceptanceHelper {

    public static void checkTermsAndProceed(Activity activity, Runnable onAccepted) {
        Executors.newSingleThreadExecutor().execute(() -> {
            AppDatabase db = AppDatabase.getInstance(activity);
            UserProfile profile = db.userProfileDao().getUserProfileSync();
            boolean accepted = (profile != null && profile.getTermsAcceptedDate() != null);

            activity.runOnUiThread(() -> {
                if (accepted) {
                    onAccepted.run();
                } else {
                    showTermsAcceptanceDialog(activity, onAccepted);
                }
            });
        });
    }

    private static void showTermsAcceptanceDialog(Activity activity, Runnable onAccepted) {
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        int padding = Math.round(16 * activity.getResources().getDisplayMetrics().density);
        layout.setPadding(padding, padding, padding, padding);

        TextView tvMessage = new TextView(activity);
        tvMessage.setText(R.string.to_continue_log_in);
        tvMessage.setTextSize(14);
        layout.addView(tvMessage);

        MaterialButton btnViewTerms = new MaterialButton(activity);
        btnViewTerms.setText(R.string.show_terms);
        LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        int topMargin = Math.round(12 * activity.getResources().getDisplayMetrics().density);
        btnParams.topMargin = topMargin;
        btnViewTerms.setLayoutParams(btnParams);
        layout.addView(btnViewTerms);

        MaterialButton btnViewPrivatePolicy = new MaterialButton(activity);
        btnViewPrivatePolicy.setText(R.string.show_private_policy);
        LinearLayout.LayoutParams btnParams2 = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        btnParams2.topMargin = topMargin;
        btnViewPrivatePolicy.setLayoutParams(btnParams2);
        layout.addView(btnViewPrivatePolicy);

        CheckBox checkBox = new CheckBox(activity);
        checkBox.setText(R.string.terms_read_aceptance);
        checkBox.setEnabled(false); // Por defecto desmarcado y deshabilitado
        checkBox.setChecked(false);
        LinearLayout.LayoutParams cbParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        cbParams.topMargin = topMargin;
        checkBox.setLayoutParams(cbParams);
        layout.addView(checkBox);

        CheckBox checkBox2 = new CheckBox(activity);
        checkBox2.setText(R.string.policy_read_aceptance);
        checkBox2.setEnabled(false); // Por defecto desmarcado y deshabilitado
        checkBox2.setChecked(false);
        LinearLayout.LayoutParams cbParams2 = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        cbParams2.topMargin = topMargin;
        checkBox2.setLayoutParams(cbParams2);
        layout.addView(checkBox2);

        btnViewTerms.setOnClickListener(v -> {
            Intent intent = new Intent(activity, LegalDocumentActivity.class);
            intent.putExtra(LegalDocumentActivity.EXTRA_DOCUMENT, LegalDocumentActivity.DOCUMENT_TERMS);
            activity.startActivity(intent);
            // Habilitar el checkbox tras haber dado a leer los términos
            checkBox.setEnabled(true);
        });

        btnViewPrivatePolicy.setOnClickListener(v -> {
            Intent intent = new Intent(activity, LegalDocumentActivity.class);
            intent.putExtra(LegalDocumentActivity.EXTRA_DOCUMENT, LegalDocumentActivity.DOCUMENT_PRIVACY);
            activity.startActivity(intent);
            // Habilitar el checkbox tras haber dado a leer la política
            checkBox2.setEnabled(true);
        });

        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.legacy_documents)
                .setView(layout)
                .setPositiveButton(R.string.ok, null)
                .setNegativeButton(R.string.cancel, null)
                .create();

        dialog.setOnShowListener(d -> {
            Button positiveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            positiveButton.setOnClickListener(v -> {
                if (!checkBox.isEnabled() || !checkBox.isChecked() || !checkBox2.isEnabled() || !checkBox2.isChecked()) {
                    Toast.makeText(activity, R.string.need_to_read_terms_toast, Toast.LENGTH_SHORT).show();
                } else {
                    dialog.dismiss();
                    Executors.newSingleThreadExecutor().execute(() -> {
                        AppDatabase db = AppDatabase.getInstance(activity);
                        db.userProfileDao().updateTermsAcceptedDate(System.currentTimeMillis());
                        activity.runOnUiThread(onAccepted);
                    });
                }
            });
        });

        dialog.show();
    }
}
