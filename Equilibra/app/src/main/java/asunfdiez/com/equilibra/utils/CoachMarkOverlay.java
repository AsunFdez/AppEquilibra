package asunfdiez.com.equilibra.utils;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.widget.NestedScrollView;

import java.util.Arrays;
import java.util.List;

import asunfdiez.com.equilibra.R;

/**
 * Capa visual superpuesta para mostrar recorridos guiados paso a paso ({@code coach marks}).
 *
 * <p>Superpone un fondo semitransparente sobre el contenido de la actividad con un recorte
 * luminoso alrededor de cada vista objetivo indicada en {@link Step}, desplaza automáticamente
 * el {@link NestedScrollView} asociado si la vista queda fuera de pantalla y coloca una tarjeta
 * informativa con controles de navegación ({@code Anterior}, {@code Siguiente}/{@code Finalizar}
 * y {@code Saltar}). También gestiona la accesibilidad del contenido subyacente, el botón atrás
 * del sistema y la restauración de la posición inicial del scroll al cerrarse.</p>
 *
 * NOTA: Esta clase se ha generado enteramente mediante IA
 */
public final class CoachMarkOverlay extends FrameLayout {

    private static final int OVERLAY_COLOR = 0xD9000000;
    private static final int PANEL_COLOR = Color.WHITE;

    private final AppCompatActivity activity;
    private final NestedScrollView scrollView;
    @Nullable
    private final View contentView;
    private final int contentAccessibilityImportance;
    private final List<Step> steps;
    private final int initialScrollY;
    private final SpotlightView spotlightView;
    private final LinearLayout panel;
    private final TextView stepCounter;
    private final TextView titleView;
    private final TextView descriptionView;
    private final TextView previousButton;
    private final TextView nextButton;
    private final OnBackPressedCallback backPressedCallback;
    @Nullable
    private final Runnable onDismiss;
    private int currentStep;
    private boolean dismissed;

    /**
     * Construye la capa superpuesta con la jerarquía de vistas, el panel explicativo y los
     * manejadores de navegación entre pasos.
     *
     * @param activity    Actividad anfitriona de la guía.
     * @param scrollView  Contenedor con desplazamiento que aloja las vistas objetivo.
     * @param contentView Vista raíz original de la actividad para gestionar su accesibilidad.
     * @param onDismiss   Acción opcional a ejecutar al finalizar o cerrar el recorrido.
     * @param steps       Secuencia de pasos a mostrar; debe contener al menos uno.
     */
    private CoachMarkOverlay(@NonNull AppCompatActivity activity,
                             @NonNull NestedScrollView scrollView,
                             @Nullable View contentView,
                             @Nullable Runnable onDismiss,
                             @NonNull Step... steps) {
        super(activity);
        if (steps.length == 0) {
            throw new IllegalArgumentException("The coach mark overlay must contain at least one step");
        }

        this.activity = activity;
        this.scrollView = scrollView;
        this.contentView = contentView;
        this.onDismiss = onDismiss;
        this.contentAccessibilityImportance = contentView == null
                ? View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
                : contentView.getImportantForAccessibility();
        this.steps = Arrays.asList(steps);
        this.initialScrollY = scrollView.getScrollY();

        // Evitar que los lectores de pantalla interactúen con el contenido oculto bajo la guía
        if (contentView != null) {
            contentView.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        }

        setClickable(true);
        setFocusable(true);
        setFocusableInTouchMode(true);

        spotlightView = new SpotlightView(activity);
        addView(spotlightView, new FrameLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        panel = new LinearLayout(activity);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(20), dp(18), dp(20), dp(16));
        GradientDrawable panelBackground = new GradientDrawable();
        panelBackground.setColor(PANEL_COLOR);
        panelBackground.setCornerRadius(dp(18));
        panel.setBackground(panelBackground);
        panel.setElevation(dp(12));

        LinearLayout progressRow = new LinearLayout(activity);
        progressRow.setGravity(Gravity.CENTER_VERTICAL);
        stepCounter = new TextView(activity);
        stepCounter.setTextColor(activity.getColor(R.color.text_secondary));
        stepCounter.setTextSize(13);
        progressRow.addView(stepCounter, new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));

        TextView skipButton = createTextButton(R.string.tour_skip, R.color.text_secondary);
        progressRow.addView(skipButton);
        panel.addView(progressRow);

        titleView = new TextView(activity);
        titleView.setTextColor(activity.getColor(R.color.text_primary));
        titleView.setTextSize(20);
        titleView.setTypeface(titleView.getTypeface(), android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        titleParams.topMargin = dp(12);
        panel.addView(titleView, titleParams);

        descriptionView = new TextView(activity);
        descriptionView.setTextColor(activity.getColor(R.color.text_secondary));
        descriptionView.setTextSize(15);
        LinearLayout.LayoutParams descriptionParams = new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        descriptionParams.topMargin = dp(8);
        panel.addView(descriptionView, descriptionParams);

        LinearLayout actions = new LinearLayout(activity);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams actionsParams = new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        actionsParams.topMargin = dp(14);
        panel.addView(actions, actionsParams);

        previousButton = createTextButton(R.string.tour_previous, R.color.text_secondary);
        actions.addView(previousButton, new LinearLayout.LayoutParams(0, dp(48), 1));

        nextButton = createPrimaryButton();
        actions.addView(nextButton);

        addView(panel, new FrameLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.START));

        skipButton.setOnClickListener(v -> dismissGuide());
        previousButton.setOnClickListener(v -> showStep(currentStep - 1));
        nextButton.setOnClickListener(v -> {
            if (currentStep == this.steps.size() - 1) {
                dismissGuide();
            } else {
                showStep(currentStep + 1);
            }
        });

        // Permitir cerrar el recorrido guiado con el gesto o botón atrás del sistema
        backPressedCallback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                dismissGuide();
            }
        };
        activity.getOnBackPressedDispatcher().addCallback(activity, backPressedCallback);
    }

    /**
     * Muestra un recorrido guiado sobre la actividad indicada.
     *
     * @param activity   Actividad donde se mostrará la guía (debe ser {@link AppCompatActivity}).
     * @param scrollView Contenedor con desplazamiento que contiene las vistas objetivo.
     * @param steps      Lista ordenada de pasos que componen la guía.
     */
    public static void show(@NonNull Activity activity,
                            @NonNull NestedScrollView scrollView,
                            @NonNull Step... steps) {
        show(activity, scrollView, null, steps);
    }

    /**
     * Muestra un recorrido guiado sobre la actividad indicada y ejecuta un callback opcional al
     * cerrarlo.
     *
     * @param activity   Actividad donde se mostrará la guía (debe ser {@link AppCompatActivity}).
     * @param scrollView Contenedor con desplazamiento que contiene las vistas objetivo.
     * @param onDismiss  Acción opcional a ejecutar cuando el usuario finaliza o salta la guía.
     * @param steps      Lista ordenada de pasos que componen la guía.
     * @throws IllegalArgumentException Si {@code activity} no es una {@link AppCompatActivity} o
     *                                  no se proporciona ningún paso.
     */
    public static void show(@NonNull Activity activity,
                            @NonNull NestedScrollView scrollView,
                            @Nullable Runnable onDismiss,
                            @NonNull Step... steps) {
        if (!(activity instanceof AppCompatActivity)) {
            throw new IllegalArgumentException("Coach mark overlay requires an AppCompatActivity");
        }
        ViewGroup host = activity.findViewById(android.R.id.content);
        View contentView = host.getChildCount() == 0 ? null : host.getChildAt(0);
        CoachMarkOverlay overlay = new CoachMarkOverlay(
                (AppCompatActivity) activity, scrollView, contentView, onDismiss, steps);
        host.addView(overlay, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        overlay.requestFocus();
        overlay.post(() -> overlay.showStep(0));
    }

    /**
     * Actualiza el contenido del panel informativo para el paso especificado y recalcula el
     * enfoque visual.
     *
     * @param stepIndex Índice del paso a mostrar (en base cero).
     */
    private void showStep(int stepIndex) {
        if (dismissed || stepIndex < 0 || stepIndex >= steps.size()) {
            return;
        }
        currentStep = stepIndex;
        Step step = steps.get(currentStep);
        stepCounter.setText(activity.getString(
                R.string.tour_step_counter, currentStep + 1, steps.size()));
        titleView.setText(step.titleRes);
        descriptionView.setText(step.descriptionRes);
        previousButton.setVisibility(currentStep == 0 ? INVISIBLE : VISIBLE);
        nextButton.setText(currentStep == steps.size() - 1
                ? R.string.tour_finish : R.string.tour_next);

        scrollTargetIntoView(step.target);
        post(this::positionStep);
    }

    /**
     * Desplaza el {@link NestedScrollView} lo mínimo necesario para que la vista objetivo quede
     * completamente visible antes de dibujar el foco.
     *
     * @param target Vista objetivo del paso actual.
     */
    private void scrollTargetIntoView(@NonNull View target) {
        if (!isDescendantOf(target, scrollView)) {
            return;
        }

        Rect bounds = new Rect();
        target.getDrawingRect(bounds);
        scrollView.offsetDescendantRectToMyCoords(target, bounds);
        int delta = 0;
        if (bounds.top < 0) {
            delta = bounds.top;
        } else if (bounds.bottom > scrollView.getHeight()) {
            delta = bounds.bottom - scrollView.getHeight();
        }
        if (delta != 0) {
            scrollView.scrollTo(0, Math.max(0, scrollView.getScrollY() + delta));
        }
    }

    /**
     * Comprueba si una vista desciende de un contenedor determinado dentro de la jerarquía.
     *
     * @param view     Vista hija a verificar.
     * @param ancestor Contenedor ancestro esperado.
     * @return {@code true} si {@code view} está contenida dentro de {@code ancestor}.
     */
    private boolean isDescendantOf(@NonNull View view, @NonNull ViewGroup ancestor) {
        ViewParent parent = view.getParent();
        while (parent instanceof View) {
            if (parent == ancestor) {
                return true;
            }
            parent = parent.getParent();
        }
        return false;
    }

    /**
     * Calcula las coordenadas en pantalla de la vista objetivo, actualiza el recorte del
     * {@link SpotlightView} y posiciona la tarjeta explicativa arriba o abajo según el espacio
     * disponible.
     */
    private void positionStep() {
        if (dismissed || getWidth() == 0 || getHeight() == 0) {
            return;
        }

        View target = steps.get(currentStep).target;
        int[] targetLocation = new int[2];
        int[] overlayLocation = new int[2];
        target.getLocationOnScreen(targetLocation);
        getLocationOnScreen(overlayLocation);

        int padding = dp(8);
        RectF targetBounds = new RectF(
                targetLocation[0] - overlayLocation[0] - padding,
                targetLocation[1] - overlayLocation[1] - padding,
                targetLocation[0] - overlayLocation[0] + target.getWidth() + padding,
                targetLocation[1] - overlayLocation[1] + target.getHeight() + padding);

        if (isDescendantOf(target, scrollView)) {
            int[] scrollLocation = new int[2];
            scrollView.getLocationOnScreen(scrollLocation);
            RectF scrollBounds = new RectF(
                    scrollLocation[0] - overlayLocation[0],
                    scrollLocation[1] - overlayLocation[1],
                    scrollLocation[0] - overlayLocation[0] + scrollView.getWidth(),
                    scrollLocation[1] - overlayLocation[1] + scrollView.getHeight());
            if (!targetBounds.intersect(scrollBounds)) {
                spotlightView.setTargetBounds(new RectF());
                return;
            }
        }

        targetBounds.left = Math.max(0, targetBounds.left);
        targetBounds.top = Math.max(0, targetBounds.top);
        targetBounds.right = Math.min(getWidth(), targetBounds.right);
        targetBounds.bottom = Math.min(getHeight(), targetBounds.bottom);
        spotlightView.setTargetBounds(targetBounds);

        int margin = dp(16);
        int maxPanelWidth = getWidth() - margin * 2;
        int maxPanelHeight = getHeight() - margin * 2;
        panel.measure(
                MeasureSpec.makeMeasureSpec(maxPanelWidth, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(maxPanelHeight, MeasureSpec.AT_MOST));
        int panelHeight = panel.getMeasuredHeight();
        int gap = dp(16);

        // Colocar la tarjeta encima si el objetivo está en la mitad inferior o no cabe debajo
        boolean placeAbove = targetBounds.centerY() > getHeight() * 0.55f;
        if (!placeAbove && targetBounds.bottom + gap + panelHeight > getHeight() - margin) {
            placeAbove = true;
        }

        int panelTop = placeAbove
                ? (int) targetBounds.top - gap - panelHeight
                : (int) targetBounds.bottom + gap;
        panelTop = Math.max(margin, Math.min(panelTop, getHeight() - margin - panelHeight));
        int panelLeft = Math.round(targetBounds.centerX() - maxPanelWidth / 2f);
        panelLeft = Math.max(margin, Math.min(panelLeft, getWidth() - margin - maxPanelWidth));

        FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) panel.getLayoutParams();
        params.width = maxPanelWidth;
        params.height = LayoutParams.WRAP_CONTENT;
        params.leftMargin = panelLeft;
        params.topMargin = panelTop;
        panel.setLayoutParams(params);
        panel.bringToFront();
    }

    /**
     * Crea un botón de texto plano para las acciones secundarias del panel ({@code Saltar} y
     * {@code Anterior}).
     *
     * @param textRes  Recurso de cadena del texto del botón.
     * @param colorRes Recurso de color del texto.
     * @return {@link TextView} configurado como botón accesible.
     */
    @NonNull
    private TextView createTextButton(@StringRes int textRes, @ColorRes int colorRes) {
        TextView button = new TextView(activity);
        button.setText(textRes);
        button.setTextColor(activity.getColor(colorRes));
        button.setTextSize(14);
        button.setGravity(Gravity.CENTER);
        button.setMinHeight(dp(44));
        button.setPadding(dp(8), dp(4), dp(8), dp(4));
        button.setClickable(true);
        button.setFocusable(true);
        return button;
    }

    /**
     * Crea el botón principal de avance o cierre ({@code Siguiente} / {@code Finalizar}) con el
     * estilo primario de la aplicación.
     *
     * @return {@link TextView} estilizado como botón primario.
     */
    @NonNull
    private TextView createPrimaryButton() {
        TextView button = createTextButton(R.string.tour_next, android.R.color.white);
        GradientDrawable background = new GradientDrawable();
        background.setColor(activity.getColor(R.color.primary));
        background.setCornerRadius(dp(12));
        button.setBackground(background);
        button.setMinHeight(dp(48));
        button.setPadding(dp(18), dp(8), dp(18), dp(8));
        return button;
    }

    /**
     * Convierte una medida en píxeles independientes de densidad (dp) a píxeles reales.
     *
     * @param value Valor en dp.
     * @return Valor redondeado en píxeles.
     */
    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    /**
     * Cierra la guía, restaura el desplazamiento original y la accesibilidad del contenido,
     * retira la vista de la jerarquía y notifica el callback {@link #onDismiss} si existe.
     */
    private void dismissGuide() {
        if (dismissed) {
            return;
        }
        dismissed = true;
        backPressedCallback.remove();
        scrollView.scrollTo(0, initialScrollY);
        if (contentView != null) {
            contentView.setImportantForAccessibility(contentAccessibilityImportance);
        }
        ViewParent parent = getParent();
        if (parent instanceof ViewGroup) {
            ((ViewGroup) parent).removeView(this);
        }
        if (onDismiss != null) {
            onDismiss.run();
        }
    }

    /**
     * Representa un paso individual dentro del recorrido guiado.
     */
    public static final class Step {
        private final View target;
        private final int titleRes;
        private final int descriptionRes;

        /**
         * Define un paso del recorrido asociado a una vista objetivo y sus textos explicativos.
         *
         * @param target         Vista de la interfaz que se destacará en este paso.
         * @param titleRes       Identificador del recurso de cadena para el título del paso.
         * @param descriptionRes Identificador del recurso de cadena para la descripción del paso.
         * @throws IllegalArgumentException Si {@code target} es {@code null}.
         */
        public Step(View target, @StringRes int titleRes, @StringRes int descriptionRes) {
            if (target == null) {
                throw new IllegalArgumentException("A guide step must have a target view");
            }
            this.target = target;
            this.titleRes = titleRes;
            this.descriptionRes = descriptionRes;
        }
    }

    /**
     * Vista auxiliar que dibuja la máscara semitransparente con un recorte transparente redondeado
     * sobre la región ocupada por el elemento destacado.
     */
    private static final class SpotlightView extends View {
        private final Paint clearPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF targetBounds = new RectF();

        private SpotlightView(@NonNull Activity activity) {
            super(activity);
            clearPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
            setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        private void setTargetBounds(@NonNull RectF bounds) {
            targetBounds.set(bounds);
            invalidate();
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            super.onDraw(canvas);
            int saveCount = canvas.saveLayer(0, 0, getWidth(), getHeight(), null);
            canvas.drawColor(OVERLAY_COLOR);
            float radius = Math.min(targetBounds.width(), targetBounds.height()) < dp(56)
                    ? targetBounds.width() / 2f : dp(14);
            canvas.drawRoundRect(targetBounds, radius, radius, clearPaint);
            canvas.restoreToCount(saveCount);
        }

        private float dp(int value) {
            return value * getResources().getDisplayMetrics().density;
        }
    }
}
