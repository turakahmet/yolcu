package com.islamyolu.app.Rozet;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.content.ContextCompat;

import com.islamyolu.app.R;

import java.util.Objects;

/**
 * Bal peteği rozet. 100×100'lük bir alana çizilip istenen boyuta ölçeklenir; kazanılmayan rozet
 * gri ve kilitlidir.
 */
public final class BadgeDrawable extends Drawable {

    private static final float SIZE = 100f;
    private static final float CENTER = SIZE / 2;
    /** Köşelerin yuvarlaklığı: altıgen, bu kalınlıkta yuvarlak uçlu çizgiyle de çizilir */
    private static final float CORNER = 8f;
    private static final float ICON = 36f;
    private static final float SMALL_ICON = 23f;

    private final Path rim = hexagon(44);
    private final Path body = hexagon(39);
    private final Path lockedBody = hexagon(42);
    private final Path line = hexagon(33);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gradient = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final boolean earned;
    private final BadgeSymbol symbol;
    private final int rimColor;
    private final int symbolColor;
    private final int lineColor;
    private final int cutColor;
    @Nullable
    private final Drawable icon;
    private final Drawable lock;

    public BadgeDrawable(@NonNull Context context, @NonNull BadgeType badge, boolean earned) {
        this.earned = earned;
        symbol = badge.symbol;
        rimColor = ContextCompat.getColor(context, earned ? R.color.color_highlight : R.color.badge_locked);
        symbolColor = ContextCompat.getColor(context, earned ? R.color.color_on_header : R.color.badge_locked_symbol);
        lineColor = ContextCompat.getColor(context, earned ? R.color.color_badge_caption : R.color.badge_locked_symbol);
        cutColor = ContextCompat.getColor(context, R.color.color_surface);
        icon = symbol.icon != 0 ? tinted(context, symbol.icon) : null;
        lock = tinted(context, R.drawable.ic_badge_lock);
        gradient.setStyle(Paint.Style.FILL_AND_STROKE);
        gradient.setStrokeWidth(CORNER);
        gradient.setStrokeJoin(Paint.Join.ROUND);
        gradient.setShader(new LinearGradient(0, 0, SIZE, SIZE, ContextCompat.getColor(context, badge.group.start),
                ContextCompat.getColor(context, badge.group.end), Shader.TileMode.CLAMP));
        fill.setStrokeWidth(CORNER);
        fill.setStrokeJoin(Paint.Join.ROUND);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(1.3f);
        stroke.setStrokeJoin(Paint.Join.ROUND);
        stroke.setColor(lineColor);
        stroke.setAlpha(earned ? 230 : 128);
        text.setColor(symbolColor);
        text.setTextAlign(Paint.Align.CENTER);
        text.setTypeface(Typeface.DEFAULT_BOLD);
        text.setTextSize(27);
    }

    private Drawable tinted(Context context, int id) {
        Drawable drawable = Objects.requireNonNull(AppCompatResources.getDrawable(context, id)).mutate();
        drawable.setTint(symbolColor);
        return drawable;
    }

    /** Köşesi yukarı bakan altıgen */
    private static Path hexagon(float radius) {
        Path path = new Path();
        for (int i = 0; i < 6; i++) {
            double angle = Math.PI / 3 * i - Math.PI / 2;
            float x = CENTER + radius * (float) Math.cos(angle);
            float y = CENTER + radius * (float) Math.sin(angle);
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }
        path.close();
        return path;
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        Rect bounds = getBounds();
        float side = Math.min(bounds.width(), bounds.height());
        canvas.save();
        canvas.translate(bounds.left + (bounds.width() - side) / 2, bounds.top + (bounds.height() - side) / 2);
        canvas.scale(side / SIZE, side / SIZE);
        fill.setColor(rimColor);
        fill.setStyle(Paint.Style.FILL_AND_STROKE);
        canvas.drawPath(earned ? rim : lockedBody, fill);
        if (earned) {
            canvas.drawPath(body, gradient);
        }
        canvas.drawPath(line, stroke);
        drawSymbol(canvas);
        if (!earned) {
            fill.setStyle(Paint.Style.FILL);
            fill.setColor(cutColor);
            canvas.drawCircle(80, 80, 13, fill);
            drawIcon(canvas, lock, 80, 79, 17);
        }
        canvas.restore();
    }

    private void drawSymbol(Canvas canvas) {
        if (icon == null) {
            canvas.drawText(Objects.requireNonNull(symbol.text), CENTER,
                    CENTER - (text.ascent() + text.descent()) / 2, text);
        } else if (symbol.count == 1) {
            drawIcon(canvas, icon, CENTER, CENTER, ICON);
        } else {
            drawIcon(canvas, icon, CENTER - SMALL_ICON / 2, CENTER, SMALL_ICON);
            drawIcon(canvas, icon, CENTER + SMALL_ICON / 2, CENTER, SMALL_ICON);
        }
    }

    /** Vektör, sınırları tam sayı olduğundan 100 birimlik alanda bulanık olmasın diye ölçekle çizilir. */
    private static void drawIcon(Canvas canvas, Drawable drawable, float x, float y, float size) {
        int real = 192;
        canvas.save();
        canvas.translate(x - size / 2, y - size / 2);
        canvas.scale(size / real, size / real);
        drawable.setBounds(0, 0, real, real);
        drawable.draw(canvas);
        canvas.restore();
    }

    @Override
    public void setAlpha(int alpha) {
        // Kullanılmıyor; saydamlık görünümden verilir
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
        // Kullanılmıyor
    }

    /** Kullanımdan kalktı ama Drawable'da soyut olduğundan yazılması gerekiyor */
    @SuppressWarnings("deprecation")
    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
