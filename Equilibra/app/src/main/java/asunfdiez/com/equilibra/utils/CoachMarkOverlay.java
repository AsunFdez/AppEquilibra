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
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.widget.NestedScrollView;

import java.util.Arrays;
import java.util.List;

import asunfdiez.com.equilibra.R;

public final class CoachMarkOverlay extends FrameLayout {

    private static final int OVERLAY_COLOR = 0xD9000000;
    private static final int PANEL_COLOR = Color.WHITE;

    private final AppCompatActivity activity;
    private final NestedScrollView scrollView;
    private final View contentView;
    private final int contentAccessibilityImportance;
    private final List<Step> steps;
    private final int initialScrollY;
    private final SpotlightView spotlightView;
    private final LinearLayout panel;
    private final TextView stepCounter;
    private final TextView titleView;
    private final TextView descriptionView;
    private final TextView skipButton;
    private final TextView previousButton;
    private final TextView nextButton;
    private final OnBackPressedCallback backPressedCallback;
    private final Runnable onDismiss;
    private int currentStep;
    private boolean dismissed;

    private CoachMarkOverlay(AppCompatActivity activity, NestedScrollView scrollView,
                             View contentView, Runnable onDismiss, Step... steps) {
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

        skipButton = createTextButton(R.string.tour_skip, R.color.text_secondary);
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

        backPressedCallback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                dismissGuide();
            }
        };
        activity.getOnBackPressedDispatcher().addCallback(activity, backPressedCallback);
    }

    public static void show(Activity activity, NestedScrollView scrollView, Step... steps) {
        show(activity, scrollView, null, steps);
    }

    public static void show(Activity activity, NestedScrollView scrollView,
                            Runnable onDismiss, Step... steps) {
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

    private void scrollTargetIntoView(View target) {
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

    private boolean isDescendantOf(View view, ViewGroup ancestor) {
        ViewParent parent = view.getParent();
        while (parent instanceof View) {
            if (parent == ancestor) {
                return true;
            }
            parent = parent.getParent();
        }
        return false;
    }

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

    private TextView createTextButton(int textRes, int colorRes) {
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

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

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

    public static final class Step {
        private final View target;
        private final int titleRes;
        private final int descriptionRes;

        public Step(View target, int titleRes, int descriptionRes) {
            if (target == null) {
                throw new IllegalArgumentException("A guide step must have a target view");
            }
            this.target = target;
            this.titleRes = titleRes;
            this.descriptionRes = descriptionRes;
        }
    }

    private static final class SpotlightView extends View {
        private final Paint clearPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF targetBounds = new RectF();

        private SpotlightView(Activity activity) {
            super(activity);
            clearPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
            setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        private void setTargetBounds(RectF bounds) {
            targetBounds.set(bounds);
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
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
