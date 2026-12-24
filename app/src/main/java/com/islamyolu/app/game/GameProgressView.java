package com.islamyolu.app.game;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.ColorInt;
import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.islamyolu.app.R;

import java.util.Arrays;

/**
 * Oyun başlığındaki ilerleme çubuğu. Soru sayısı belliyse parçalı ({@link #setStepCount}),
 * değilse tek parça doluluk ({@link #setFraction}) gösterir. Bilgi başlıkta yazıyla da verildiği
 * için ekran okuyucuya ayrıca okutulmaz.
 */
public final class GameProgressView extends View {

    enum Step {PENDING, CURRENT, DONE, MISSED}

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final float gap;

    private Step[] steps = new Step[0];
    private float fraction;
    @ColorInt
    private int fractionColor;

    public GameProgressView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        gap = 4 * getResources().getDisplayMetrics().density;
        fractionColor = color(R.color.color_game_track_done);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    void setStepCount(int count) {
        steps = new Step[Math.max(0, count)];
        Arrays.fill(steps, Step.PENDING);
        invalidate();
    }

    void setStep(int index, @NonNull Step step) {
        if (index >= 0 && index < steps.length) {
            steps[index] = step;
            invalidate();
        }
    }

    /** @param fraction 0 ile 1 arası doluluk */
    void setFraction(float fraction, @ColorRes int colorRes) {
        this.fraction = Math.max(0f, Math.min(1f, fraction));
        this.fractionColor = color(colorRes);
        invalidate();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        if (steps.length > 0) {
            drawSteps(canvas);
        } else {
            drawBar(canvas, 0, getWidth(), color(R.color.color_game_track));
            float width = getWidth() * fraction;
            if (width > 0) {
                boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
                drawBar(canvas, rtl ? getWidth() - width : 0, width, fractionColor);
            }
        }
    }

    private void drawSteps(Canvas canvas) {
        float width = (getWidth() - gap * (steps.length - 1)) / steps.length;
        for (int i = 0; i < steps.length; i++) {
            int position = getLayoutDirection() == LAYOUT_DIRECTION_RTL ? steps.length - 1 - i : i;
            drawBar(canvas, position * (width + gap), width, color(stepColor(steps[i])));
        }
    }

    private void drawBar(Canvas canvas, float left, float width, @ColorInt int barColor) {
        float radius = getHeight() / 2f;
        rect.set(left, 0, left + width, getHeight());
        paint.setColor(barColor);
        canvas.drawRoundRect(rect, radius, radius, paint);
    }

    @ColorRes
    private static int stepColor(Step step) {
        switch (step) {
            case CURRENT:
                return R.color.color_highlight;
            case DONE:
                return R.color.color_game_track_done;
            case MISSED:
                return R.color.color_countdown_urgent;
            default:
                return R.color.color_game_track;
        }
    }

    @ColorInt
    private int color(@ColorRes int res) {
        return ContextCompat.getColor(getContext(), res);
    }
}
