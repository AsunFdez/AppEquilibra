package asunfdiez.com.equilibra.utils;

import android.app.Activity;
import android.graphics.Color;
import android.view.View;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import asunfdiez.com.equilibra.R;

/**
 * Adapta las pantallas con navegación inferior a las áreas reservadas por las barras del sistema.
 * Nota: clase generada enteramente por IA
 */
public final class SystemBarInsets {

    private SystemBarInsets() {
    }

    public static void apply(Activity activity, View contentRoot, int topBarId) {
        View topBar = contentRoot.findViewById(topBarId);
        View navigationSurface = contentRoot.findViewById(R.id.bottomNavigationSurface);
        if (topBar == null || navigationSurface == null) {
            throw new IllegalStateException("La pantalla debe incluir una cabecera y la navegación inferior.");
        }

        WindowCompat.setDecorFitsSystemWindows(activity.getWindow(), false);
        activity.getWindow().setNavigationBarColor(Color.TRANSPARENT);
        WindowInsetsControllerCompat insetsController =
                WindowCompat.getInsetsController(activity.getWindow(), activity.getWindow().getDecorView());
        insetsController.setAppearanceLightNavigationBars(true);

        int topPadding = topBar.getPaddingTop();
        int navigationBottomPadding = navigationSurface.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(contentRoot, (view, windowInsets) -> {
            Insets systemBars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            topBar.setPadding(
                    topBar.getPaddingLeft(),
                    topPadding + systemBars.top,
                    topBar.getPaddingRight(),
                    topBar.getPaddingBottom());
            navigationSurface.setPadding(
                    navigationSurface.getPaddingLeft(),
                    navigationSurface.getPaddingTop(),
                    navigationSurface.getPaddingRight(),
                    navigationBottomPadding + systemBars.bottom);
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(contentRoot);
    }
}
