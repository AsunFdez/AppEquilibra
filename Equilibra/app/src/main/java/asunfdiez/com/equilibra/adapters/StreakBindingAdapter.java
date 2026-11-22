package asunfdiez.com.equilibra.adapters;

import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;

import androidx.databinding.BindingAdapter;

import asunfdiez.com.equilibra.models.Streak;
import asunfdiez.com.equilibra.utils.AnimationHelper;

/**
 * Binding adapters para animar vistas de rachas cuando el modelo cambia
 */
public class StreakBindingAdapter {

    /**
     * Dispara animación cuando la racha se actualiza
     * Se aplica al chip que muestra los días
     */
    @BindingAdapter("streakProgressValue")
    public static void animateStreakUpdate(View chipView, Integer currentProgress) {
        if (chipView == null || currentProgress == null || currentProgress == 0) {
            return;
        }

        // Reproducir pulso al actualizar
        AnimationHelper.animateStreakPulse(chipView);
    }

    /**
     * Detecta cuando se alcanza un hito y celebra
     * Se aplica al contenedor de racha completo
     */
    @BindingAdapter("streakMilestone")
    public static void celebrateStreakMilestone(ViewGroup container, Streak streak) {
        if (container == null || streak == null) {
            return;
        }

        int target = streak.getTargetProgress();
        if (target > 0 && streak.getCurrentProgress() >= target) {
            AnimationHelper.celebrateStreakMilestone(container);
        }
    }

    /**
     * Anima la barra de progreso según el objetivo de la racha.
     */
    @BindingAdapter({"streakProgress", "streakTarget"})
    public static void animateProgressBar(
            ProgressBar progressBar, Integer currentProgress, Integer targetProgress) {
        if (progressBar == null || currentProgress == null
                || targetProgress == null || targetProgress <= 0) {
            return;
        }

        int progress = Math.min(currentProgress * 100 / targetProgress, 100);

        AnimationHelper.animateProgressBarFill(progressBar, progress);
    }

    /**
     * Anima el progreso genérico de una barra (ej. semanal)
     */
    @BindingAdapter({"progressValue", "progressGoal"})
    public static void animateGenericProgress(ProgressBar progressBar, Integer current, Integer goal) {
        if (progressBar == null || current == null || goal == null) {
            return;
        }
        AnimationHelper.animateProgressBar(current, goal, progressBar);
    }

    /**
     * Efecto pop-in cuando aparece un chip de racha
     */
    @BindingAdapter("chipPopIn")
    public static void popInChip(View chip, Streak streak) {
        if (chip == null || streak == null) {
            return;
        }

        // Reproducir pop-in solo si este es un cambio inicial
        if (streak.getCurrentProgress() > 0) {
            AnimationHelper.animateChipPopIn(chip);
        }
    }
}
