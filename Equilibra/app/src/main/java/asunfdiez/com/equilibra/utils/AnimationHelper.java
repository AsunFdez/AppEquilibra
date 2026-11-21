package asunfdiez.com.equilibra.utils;

import android.Manifest;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.ScaleAnimation;
import android.view.animation.TranslateAnimation;
import android.widget.ProgressBar;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresPermission;

import asunfdiez.com.equilibra.R;


/**
 * Clase de utilidad que centraliza la lógica de animaciones de la interfaz de usuario.
 * 
 * <p>Proporciona métodos estáticos reutilizables para aplicar efectos visuales 
 * como desvanecimientos, desplazamientos, escalados y animaciones de progreso 
 * en barras de estado. Ayuda a mantener la consistencia visual y mejorar 
 * la fluidez de la experiencia de usuario.</p>
 */
public class AnimationHelper {
    // Manejador para la ejecución de animaciones en el hilo principal
    private static final Handler handler = new Handler(Looper.getMainLooper());

    public AnimationHelper() {
        throw new AssertionError("No se puede instanciar, solo se puede utilizar estáticamente.");
    }

    //============ Animaciones Splahs =======================

    public static void backgroundFadeIn(View decorView, int duration) {
        decorView.setAlpha(0f); //invisible
        decorView.animate()
                .alpha(1f)
                .setDuration(duration)
                .start();
    }

    public static void logoRotation(View logoContainer, int duration, int delay) {
        logoContainer.setScaleX(0f);
        logoContainer.setScaleY(0f);
        logoContainer.setRotation(-180f);
        logoContainer.animate()
                .scaleX(1f)
                .scaleY(1f)
                .rotation(0f)
                .setDuration(duration)
                .setStartDelay(delay)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    public static void animatePiggyBankBounce(final View view, int duration, int delay) {
        ObjectAnimator bounceY = ObjectAnimator.ofFloat(view, "translationY", 0f, -12f, 0f);
        bounceY.setDuration(duration);
        bounceY.setRepeatCount(ValueAnimator.INFINITE);
        bounceY.setInterpolator(new AccelerateDecelerateInterpolator());

        ObjectAnimator rotation = ObjectAnimator.ofFloat(view, "rotation", 0f, -5f, 0f, 5f, 0f);
        rotation.setDuration(duration);
        rotation.setRepeatCount(ValueAnimator.INFINITE);
        rotation.setInterpolator(new AccelerateDecelerateInterpolator());

        ValueAnimator scale = ValueAnimator.ofFloat(1f, 1.05f, 1f);
        scale.setDuration(duration);
        scale.setRepeatCount(ValueAnimator.INFINITE);
        scale.setInterpolator(new AccelerateDecelerateInterpolator());
        scale.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(@NonNull ValueAnimator animation) {
                float scaleValue = (float) animation.getAnimatedValue();
                view.setScaleX(scaleValue);
                view.setScaleY(scaleValue);
            }
        });

        AnimatorSet animatorSet = new AnimatorSet();
        animatorSet.playTogether(bounceY, rotation, scale);
        animatorSet.setStartDelay(delay);
        animatorSet.start();
    }

    public static void animateCoinSparkle(final View view, int duration, int delay) {
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                ObjectAnimator alpha = ObjectAnimator.ofFloat(view, "alpha", 0f, 1f, 1f, 0f);
                alpha.setDuration(duration);

                ObjectAnimator translationY = ObjectAnimator.ofFloat(view, "translationY", -20f, 10f, 25f, 45f);
                translationY.setDuration(duration);

                ValueAnimator scale = ValueAnimator.ofFloat(0f, 1.3f, 1f, 0.7f);
                scale.setDuration(duration);
                scale.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                    @Override
                    public void onAnimationUpdate(ValueAnimator animation) {
                        float scaleValue = (float) animation.getAnimatedValue();
                        view.setScaleX(scaleValue);
                        view.setScaleY(scaleValue);
                    }
                });

                ObjectAnimator rotationAnim = ObjectAnimator.ofFloat(view, "rotation", 0f, 180f, 360f, 540f);
                rotationAnim.setDuration(duration);

                AnimatorSet animatorSet = new AnimatorSet();
                animatorSet.playTogether(alpha, translationY, scale, rotationAnim);
                animatorSet.start();
            }
        }, delay);
    }

    public static void animateSparkle(final View view, final float startX, final float endX,
                                final float startY, final float endY,
                                int duration, int delay) {
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                ObjectAnimator alpha = ObjectAnimator.ofFloat(view, "alpha", 0f, 1f, 0f);
                alpha.setDuration(duration);

                ObjectAnimator translationY = ObjectAnimator.ofFloat(view, "translationY", 0f, startY, endY);
                translationY.setDuration(duration);

                ObjectAnimator translationX = ObjectAnimator.ofFloat(view, "translationX", startX / 2, startX, endX);
                translationX.setDuration(duration);

                ValueAnimator scale = ValueAnimator.ofFloat(0f, 1.2f, 0f);
                scale.setDuration(duration);
                scale.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                    @Override
                    public void onAnimationUpdate(ValueAnimator animation) {
                        float scaleValue = (float) animation.getAnimatedValue();
                        view.setScaleX(scaleValue);
                        view.setScaleY(scaleValue);
                    }
                });

                AnimatorSet animatorSet = new AnimatorSet();
                animatorSet.playTogether(alpha, translationY, translationX, scale);
                animatorSet.start();
            }
        }, delay);
    }

    public static void animateTitle(View title, int duration, int delay) {
        title.setTranslationY(20f);
        title.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(duration)
                .setStartDelay(delay)
                .start();
    }

    //===========  Onboarding Animations =======================
    public static void animateViewExit(final View view) {
        view.animate()
                .alpha(0f)
                .translationX(-Constants.TRANSITION_DISTANCE)
                .setDuration(Constants.DURATION_MEDIUM)
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        if (view.getParent() instanceof ViewGroup) {
                            ((ViewGroup) view.getParent()).removeView(view);
                        }
                    }
                })
                .start();
    }

    public static void animateViewEnter(View view) {
        view.animate()
                .alpha(1f)
                .translationX(0f)
                .setDuration(Constants.DURATION_MEDIUM)
                .setStartDelay(Constants.DELAY_MEDIUM)
                .start();
    }



    public static void animateIcon(View icon, View background) {
        if (icon == null || background == null) {
            return;
        }

        icon.setScaleX(0f);
        icon.setScaleY(0f);
        background.setScaleX(0f);
        background.setScaleY(0f);

        background.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(Constants.DURATION_LONG)
                .setStartDelay(Constants.DELAY_MEDIUM)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        icon.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(Constants.DURATION_LONG)
                .setStartDelay(Constants.DELAY_LONG)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    public static void animateSparklesIcon(View icon, View background) {
        if (icon == null || background == null) {
            return;
        }

        icon.setScaleX(0f);
        icon.setScaleY(0f);
        icon.setRotation(-180f);
        background.setScaleX(0f);
        background.setScaleY(0f);

        background.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(500)
                .setStartDelay(Constants.DELAY_SHORT)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        icon.animate()
                .scaleX(1f)
                .scaleY(1f)
                .rotation(0f)
                .setDuration(800)
                .setStartDelay(Constants.DELAY_MEDIUM)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    public static void animateZapIcon(View icon, View background) {
        if (icon == null || background == null) {
            return;
        }

        icon.setScaleX(0f);
        icon.setScaleY(0f);
        icon.setRotation(-180f);
        background.setScaleX(0f);
        background.setScaleY(0f);

        background.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(Constants.DURATION_LONG)
                .setStartDelay(Constants.DELAY_SHORT)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        icon.animate()
                .scaleX(1f)
                .scaleY(1f)
                .rotation(0f)
                .setDuration(800)
                .setStartDelay(Constants.DELAY_MEDIUM)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    public static void animateCheckIcon(View iconBackground) {
        if (iconBackground == null) {
            return;
        }

        iconBackground.setScaleX(0f);
        iconBackground.setScaleY(0f);

        iconBackground.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(Constants.DURATION_LONG)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    public static void animateCardScale(View card) {
        if (card == null) {
            return;
        }

        card.setScaleX(0.9f);
        card.setScaleY(0.9f);
        card.setAlpha(0f);

        card.animate()
                .scaleX(1f)
                .scaleY(1f)
                .alpha(1f)
                .setDuration(400)
                .setStartDelay(400)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    public static void animateOptionsStagger(ViewGroup container) {
        if (container == null) {
            return;
        }

        for (int i = 0; i < container.getChildCount(); i++) {
            View child = container.getChildAt(i);
            if (child == null) continue;

            child.setAlpha(0f);
            child.setTranslationX(Constants.OPTION_TRANSLATION_X);

            child.animate()
                    .alpha(1f)
                    .translationX(0f)
                    .setDuration(Constants.DURATION_MEDIUM)
                    .setStartDelay((long) i * Constants.DELAY_SHORT)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        }
    }

    public static void animateProgressBar(final ProgressBar progressBar, float progressPercentage) {
        if (progressBar == null) {
            return;
        }

        int targetProgress = (int) (progressPercentage * 100);
        if (targetProgress > 100) targetProgress = 100;

        ObjectAnimator animator = ObjectAnimator.ofInt(progressBar, "progress", 0, targetProgress);
        animator.setDuration(Constants.DURATION_PROGRESS);
        animator.setInterpolator(new AccelerateDecelerateInterpolator());
        animator.start();
    }

    public static void animateCardSelection(View card, final Runnable onComplete) {
        if (card == null) {
            return;
        }

        card.animate()
                .scaleX(Constants.SCALE_PRESSED)
                .scaleY(Constants.SCALE_PRESSED)
                .setDuration(Constants.DURATION_SHORT)
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        if (onComplete != null) {
                            handler.postDelayed(onComplete, Constants.DELAY_MEDIUM);
                        }
                    }
                })
                .start();
    }

    public static void animateButtonPress(View button, final Runnable onComplete) {
        if (button == null) {
            return;
        }

        button.animate()
                .scaleX(Constants.SCALE_PRESSED)
                .scaleY(Constants.SCALE_PRESSED)
                .setDuration(Constants.DURATION_SHORT)
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        button.animate()
                                .scaleX(Constants.SCALE_NORMAL)
                                .scaleY(Constants.SCALE_NORMAL)
                                .setDuration(Constants.DURATION_SHORT)
                                .setListener(new AnimatorListenerAdapter() {
                                    @Override
                                    public void onAnimationEnd(Animator animation) {
                                        if (onComplete != null) {
                                            handler.postDelayed(onComplete, Constants.DELAY_SHORT);
                                        }
                                    }
                                })
                                .start();
                    }
                })
                .start();
    }

    public static void cleanup() {
        handler.removeCallbacksAndMessages(null);
    }

    /**
     * Aplica animación de fade in a una vista
     */
    public static void fadeIn(View view) {
        Animation animation = AnimationUtils.loadAnimation(view.getContext(), R.anim.fade_in);
        view.startAnimation(animation);
        view.setVisibility(View.VISIBLE);
    }

    /**
     * Aplica animación de fade out a una vista
     */
    public static void fadeOut(View view) {
        Animation animation = AnimationUtils.loadAnimation(view.getContext(), R.anim.fade_out);
        animation.setAnimationListener(new Animation.AnimationListener() {
            @Override
            public void onAnimationStart(Animation animation) {
                // No action needed
            }

            @Override
            public void onAnimationEnd(Animation animation) {
                view.setVisibility(View.GONE);
            }

            @Override
            public void onAnimationRepeat(Animation animation) {
                // No action needed
            }
        });
        view.startAnimation(animation);
    }

    /**
     * Aplica animación de slide desde la derecha
     */
    public static void slideInRight(View view) {
        Animation animation = AnimationUtils.loadAnimation(view.getContext(), R.anim.slide_in_right);
        view.startAnimation(animation);
        view.setVisibility(View.VISIBLE);
    }

    /**
     * Aplica animación de slide hacia la izquierda (salida)
     */
    public static void slideOutLeft(View view) {
        Animation animation = AnimationUtils.loadAnimation(view.getContext(), R.anim.slide_out_left);
        view.startAnimation(animation);
    }

    /**
     * Aplica animación de scale up (crecimiento)
     */
    public static void scaleUp(View view) {
        Animation animation = AnimationUtils.loadAnimation(view.getContext(), R.anim.scale_up);
        view.startAnimation(animation);
        view.setVisibility(View.VISIBLE);
    }

    /**
     * Aplica animación de bounce
     */
    public static void bounce(View view) {
        Animation animation = AnimationUtils.loadAnimation(view.getContext(), R.anim.bounce);
        view.startAnimation(animation);
    }

    /**
     * Aplica animación de fade in con delay
     */
    public static void fadeInWithDelay(View view, long delayMillis) {
        Animation animation = AnimationUtils.loadAnimation(view.getContext(), R.anim.fade_in);
        animation.setStartOffset(delayMillis);
        view.startAnimation(animation);
        view.setVisibility(View.VISIBLE);
    }

    /**
     * Transición entre Activities con animación personalizada
     */
    public static void transitionSlideLeft(Activity activity) {
        if (activity == null) return;
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            activity.overrideActivityTransition(Activity.OVERRIDE_TRANSITION_OPEN, R.anim.slide_in_right, R.anim.slide_out_left);
        } else {
            activity.overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
        }
    }

    /**
     * Transición de fade entre Activities
     */
    public static void transitionFade(Activity activity) {
        if (activity == null) return;
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            activity.overrideActivityTransition(Activity.OVERRIDE_TRANSITION_OPEN, R.anim.fade_in, R.anim.fade_out);
        } else {
            activity.overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
        }
    }

    /**
     * Aplica transición de actividad de forma compatible con API 34+
     */
    public static void applyTransition(Activity activity, boolean isOpen, int enterAnim, int exitAnim) {
        if (activity == null) return;
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            activity.overrideActivityTransition(
                    isOpen ? Activity.OVERRIDE_TRANSITION_OPEN : Activity.OVERRIDE_TRANSITION_CLOSE,
                    enterAnim,
                    exitAnim
            );
        } else {
            activity.overridePendingTransition(enterAnim, exitAnim);
        }
    }

    /**
     * Anima una lista de vistas con delay escalonado
     */
    public static void staggeredFadeIn(View[] views, long delayBetween) {
        for (int i = 0; i < views.length; i++) {
            fadeInWithDelay(views[i], i * delayBetween);
        }
    }


     /* Aplica una animación de escala a una vista (efecto de click)
     *
     * @param view Vista a animar
     */
    public static void applyScaleAnimation(View view) {
        if (view == null) {
            return;
        }

        ScaleAnimation scaleAnimation = new ScaleAnimation(
                1.0f, 0.95f,  // Escala X de 1.0 a 0.95
                1.0f, 0.95f,  // Escala Y de 1.0 a 0.95
                Animation.RELATIVE_TO_SELF, 0.5f,  // Pivot X en el centro
                Animation.RELATIVE_TO_SELF, 0.5f   // Pivot Y en el centro
        );

        scaleAnimation.setDuration(Constants.DURATION_SHORT);
        scaleAnimation.setRepeatCount(1);
        scaleAnimation.setRepeatMode(Animation.REVERSE);
        view.startAnimation(scaleAnimation);
    }

    /**
     * Aplica una animación de sacudida a una vista (para errores)
     *
     * @param view Vista a animar
     */
    public static void shakeAnimation(View view) {
        if (view == null) {
            return;
        }

        TranslateAnimation shake = new TranslateAnimation(
                0, 10, 0, 0
        );
        shake.setDuration(50);
        shake.setRepeatCount(5);
        shake.setRepeatMode(Animation.REVERSE);
        view.startAnimation(shake);
    }


    public static void animateCardsEntrance( View[] cards) {

        for (int i = 0; i < cards.length; i++) {
            final View card = cards[i];
            final int delay = i * 100;

            card.setAlpha(0f);
            card.setTranslationY(20f);

            card.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(300)
                    .setStartDelay(delay)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        }
    }

    public static void animateProgressBar(int weekProgress, int weekGoal, final ProgressBar progressBar) {
        if (progressBar == null) return;

        progressBar.post(new Runnable() {
            @Override
            public void run() {
                if (progressBar.getParent() == null) return;

                int progress = weekGoal > 0 ? (int) ((float) weekProgress / weekGoal * 100) : 0;
                if (progress > 100) progress = 100;

                ObjectAnimator animation = ObjectAnimator.ofInt(progressBar, "progress", 0, progress);
                animation.setDuration(1000);
                animation.setStartDelay(300);
                animation.setInterpolator(new AccelerateDecelerateInterpolator());
                animation.start();
            }
        });
    }

    public static void animateFABPress(View fab) {
        fab.animate()
                .scaleX(0.9f)
                .scaleY(0.9f)
                .setDuration(100)
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        fab.animate()
                                .scaleX(1f)
                                .scaleY(1f)
                                .setDuration(100)
                                .start();
                    }
                })
                .start();
    }

    /**
     * Anima una racha cuando se actualiza (pulso visual)
     * @param view Vista del chip o contenedor de racha
     */
    public static void animateStreakPulse(View view) {
        if (view == null) return;
        Animation animation = AnimationUtils.loadAnimation(view.getContext(), R.anim.streak_pulse);
        view.startAnimation(animation);
    }

    /**
     * Celebración cuando se alcanza un hito de racha (30, 60, 90 días, etc.)
     * @param view Vista a celebrar
     * @param onAnimationEnd Callback cuando termina la animación
     */
    public static void animateStreakMilestone(View view, @Nullable Runnable onAnimationEnd) {
        if (view == null) return;
        
        Animation animation = AnimationUtils.loadAnimation(view.getContext(), R.anim.streak_milestone);
        if (onAnimationEnd != null) {
            animation.setAnimationListener(new Animation.AnimationListener() {
                @Override
                public void onAnimationStart(Animation animation) {}

                @Override
                public void onAnimationEnd(Animation animation) {
                    onAnimationEnd.run();
                }

                @Override
                public void onAnimationRepeat(Animation animation) {}
            });
        }
        view.startAnimation(animation);
    }

    /**
     * Anima la barra de progreso de racha llenándose
     * @param progressBar Barra de progreso a animar
     * @param targetProgress Progreso objetivo (0-100)
     */
    public static void animateProgressBarFill(ProgressBar progressBar, int targetProgress) {
        if (progressBar == null) return;

        ObjectAnimator animator = ObjectAnimator.ofInt(progressBar, "progress", 
            progressBar.getProgress(), targetProgress);
        animator.setDuration(800);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.start();
    }

    /**
     * Efecto "pop in" para chips de racha cuando aparecen
     * @param chip Chip a animar
     */
    public static void animateChipPopIn(View chip) {
        if (chip == null) return;
        
        chip.setScaleX(0f);
        chip.setScaleY(0f);
        chip.setAlpha(0f);
        
        Animation animation = AnimationUtils.loadAnimation(chip.getContext(), R.anim.chip_pop_in);
        chip.startAnimation(animation);
    }

    /**
     * Anima el cambio de valor en un TextView (contador de días)
     * @param textView TextView a actualizar
     * @param startValue Valor inicial
     * @param endValue Valor final
     */
    public static void animateTextCounter(android.widget.TextView textView, int startValue, int endValue) {
        if (textView == null) return;

        ValueAnimator animator = ValueAnimator.ofInt(startValue, endValue);
        animator.setDuration(600);
        animator.setInterpolator(new AccelerateDecelerateInterpolator());
        animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                int value = (int) animation.getAnimatedValue();
                textView.setText(String.valueOf(value));
            }
        });
        animator.start();
    }

    /**
     * Celebración completa para logro de racha con efectos múltiples
     * @param container Contenedor que incluye el chip, progreso y titulo
     */
    @RequiresPermission(Manifest.permission.VIBRATE)
    public static void celebrateStreakMilestone(ViewGroup container) {
        if (container == null) return;

        // Vibración (si está disponible)
        Vibrator vibrator = (Vibrator)
            container.getContext().getSystemService(Context.VIBRATOR_SERVICE);
        if (vibrator != null && vibrator.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                try {
                    VibrationEffect effect = VibrationEffect.createOneShot(
                            50, VibrationEffect.DEFAULT_AMPLITUDE);
                    vibrator.vibrate(effect);
                } catch (Exception e) {
                    Log.e("AnimationHelper", "Error creating vibration effect", e);
                }
            }
        }

        // Animación del contenedor
        animateStreakMilestone(container, null);

        // Animar chispas si existen
        for (int i = 0; i < container.getChildCount(); i++) {
            View child = container.getChildAt(i);
            if (child != null && child.getId() == R.id.sparkles) {
                animateCoinSparkle(child, 800, 100);
            }
        }
    }

    /**
     * Inicia una rotación infinita en una vista (para carga o sincronización)
     * @param view Vista a rotar
     */
    public static void startRotationAnimation(View view) {
        if (view == null) return;
        ObjectAnimator rotate = ObjectAnimator.ofFloat(view, "rotation", 0f, 360f);
        rotate.setDuration(1000);
        rotate.setRepeatCount(ObjectAnimator.INFINITE);
        rotate.setInterpolator(new android.view.animation.LinearInterpolator());
        rotate.start();
        view.setTag(R.id.btnCloud, rotate); // Guardar el animator para poder pararlo
    }

    /**
     * Detiene la rotación infinita en una vista
     * @param view Vista a detener
     */
    public static void stopRotationAnimation(View view) {
        if (view == null) return;
        Object animator = view.getTag(R.id.btnCloud);
        if (animator instanceof ObjectAnimator) {
            ((ObjectAnimator) animator).cancel();
        }
        view.setRotation(0f);
        view.setTag(R.id.btnCloud, null);
    }


}
