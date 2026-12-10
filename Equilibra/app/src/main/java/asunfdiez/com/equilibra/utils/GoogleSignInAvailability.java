package asunfdiez.com.equilibra.utils;

import android.content.Context;

import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.GoogleApiAvailability;

/**
 * Comprueba si Google Play Services permite iniciar sesión con Google.
 */
public final class GoogleSignInAvailability {

    private GoogleSignInAvailability() {
    }

    public static boolean isAvailable(Context context) {
        return GoogleApiAvailability.getInstance()
                .isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS;
    }
}
