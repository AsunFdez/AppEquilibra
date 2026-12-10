package asunfdiez.com.equilibra.utils;

import android.app.Activity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import asunfdiez.com.equilibra.R;

/**
 * Informa de que Google Sign-In no está disponible y permite continuar en modo local.
 */
public final class GoogleSignInUnavailableDialog {

    private GoogleSignInUnavailableDialog() {
    }

    public static void show(Activity activity) {
        new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.google_sign_in_unavailable_title)
                .setMessage(R.string.google_sign_in_unavailable_message)
                .setPositiveButton(R.string.google_sign_in_continue_local, null)
                .show();
    }
}
