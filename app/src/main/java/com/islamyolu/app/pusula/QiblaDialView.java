package com.islamyolu.app.pusula;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.ColorInt;
import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.islamyolu.app.R;

import java.util.Locale;

/**
 * Pusula kadranı. Hareketi kendi karelerinde yapar: sensör yalnızca hedefi verir, kadran
 * {@link HeadingSmoother} ile akıcı izler ve durunca çizmeyi bırakır.
 */
public final class QiblaDialView extends View {

    interface Listener {
        /** Yönlendirme değiştiğinde (sağa / sola / kıblede) */
        void onTurnChanged(@NonNull QiblaGuide.Turn turn);
    }

    /** Çizim birimleri: kadran 340x340'lık bir tuvale göre tasarlandı, gerçek boyuta ölçeklenir */
    private static final float DESIGN_SIZE = 340f;
    private static final float RING = 146f;
    private static final float INNER = 84f;
    private static final int MAX_SIZE_DP = 400;
    private static final int DEFAULT_SIZE_DP = 340;
    private static final double MAX_FRAME_SECONDS = 0.1;
    /** Altın halkanın belirme/kaybolma hızı (saniyede) */
    private static final float GLOW_SPEED = 5f;

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arcBounds = new RectF(-154, -154, 154, 154);
    private final Path pointer = new Path();
    private final Path kaaba = new Path();
    private final Path kaabaBand = new Path();
    private final String[] cardinals;

    private final HeadingSmoother heading = new HeadingSmoother();
    private final QiblaGuide guide = new QiblaGuide();
    @Nullable
    private Listener listener;
    @Nullable
    private QiblaGuide.Turn turn;
    private double qibla = Double.NaN;
    private boolean compassAvailable = true;
    private String message = "";
    private float glow;
    private long lastFrameNanos;

    public QiblaDialView(Context context) {
        this(context, null);
    }

    public QiblaDialView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        cardinals = getResources().getStringArray(R.array.qibla_cardinals);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        text.setTextAlign(Paint.Align.CENTER);
        pointer.moveTo(0, -150);
        pointer.lineTo(-9, -165);
        pointer.lineTo(9, -165);
        pointer.close();
        polygon(kaaba, -11, -7, 0, -11, 11, -7, 11, 9, 0, 13, -11, 9);
        polygon(kaabaBand, -11, -2, 0, -6, 11, -2, 11, 1.5f, 0, -2.5f, -11, 1.5f);
    }

    private static void polygon(Path path, float... points) {
        path.moveTo(points[0], points[1]);
        for (int i = 2; i < points.length; i += 2) {
            path.lineTo(points[i], points[i + 1]);
        }
        path.close();
    }

    void setListener(@Nullable Listener listener) {
        this.listener = listener;
    }

    /** Ekranın üst kenarının gerçek kuzeye göre yönü. */
    void setHeading(double degrees) {
        heading.setTarget(degrees);
        invalidate();
    }

    /** Gerçek kuzeye göre kıble açısı; bilinmiyorsa NaN. */
    void setQibla(double degrees) {
        if (Double.compare(qibla, degrees) != 0) {
            qibla = degrees;
            guide.reset();
            turn = null;
            invalidate();
        }
    }

    /** false: sensör yok; kadran kuzeye sabit durur ve ortada kıble açısı yazar. */
    void setCompassAvailable(boolean available) {
        compassAvailable = available;
        invalidate();
    }

    /** Kıble bilinmezken ortada yazan bilgi. */
    void setMessage(@NonNull String message) {
        this.message = message;
        invalidate();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        float density = getResources().getDisplayMetrics().density;
        int size = Math.round(MAX_SIZE_DP * density);
        boolean bounded = false;
        if (MeasureSpec.getMode(widthSpec) != MeasureSpec.UNSPECIFIED) {
            size = Math.min(size, MeasureSpec.getSize(widthSpec));
            bounded = true;
        }
        if (MeasureSpec.getMode(heightSpec) != MeasureSpec.UNSPECIFIED) {
            size = Math.min(size, MeasureSpec.getSize(heightSpec));
            bounded = true;
        }
        if (!bounded) {
            size = Math.round(DEFAULT_SIZE_DP * density);
        }
        // Kesin ölçü verilmişse görünüm onu doldurur, kadran ortada kalır
        setMeasuredDimension(
                MeasureSpec.getMode(widthSpec) == MeasureSpec.EXACTLY ? MeasureSpec.getSize(widthSpec) : size,
                MeasureSpec.getMode(heightSpec) == MeasureSpec.EXACTLY ? MeasureSpec.getSize(heightSpec) : size);
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        boolean moving = advance();

        float size = Math.min(getWidth(), getHeight());
        canvas.save();
        canvas.translate(getWidth() / 2f, getHeight() / 2f);
        canvas.scale(size / DESIGN_SIZE, size / DESIGN_SIZE);
        float north = (float) -currentHeading();
        drawRing(canvas);
        boolean guided = canGuide();
        if (guided && turn != QiblaGuide.Turn.ALIGNED) {
            stroke.setColor(withAlpha(color(R.color.color_secondary), 0.55f));
            stroke.setStrokeWidth(5);
            canvas.drawArc(arcBounds, -90, (float) delta(), false, stroke);
        }
        drawScale(canvas, north);
        if (!Double.isNaN(qibla)) {
            drawQibla(canvas, north + (float) qibla);
        }
        fill.setColor(blend(color(R.color.color_error), color(R.color.color_highlight), glow));
        canvas.drawPath(pointer, fill);
        drawCenter(canvas, guided);
        canvas.restore();

        if (moving) {
            postInvalidateOnAnimation();
        } else {
            lastFrameNanos = 0;
        }
    }

    /** Bir kare ilerletir; hareket sürüyorsa true. */
    private boolean advance() {
        long now = System.nanoTime();
        double seconds = lastFrameNanos == 0 ? 1 / 60d
                : Math.min(MAX_FRAME_SECONDS, (now - lastFrameNanos) / 1e9);
        lastFrameNanos = now;
        boolean moving = compassAvailable && heading.isStarted() && heading.advance(seconds);

        if (canGuide()) {
            QiblaGuide.Turn next = guide.update(delta());
            if (next != turn) {
                turn = next;
                if (listener != null) {
                    // Çizim sırasında düzen değiştirilmez
                    post(() -> {
                        if (listener != null) {
                            listener.onTurnChanged(next);
                        }
                    });
                }
            }
        }
        float glowTarget = canGuide() && turn == QiblaGuide.Turn.ALIGNED ? 1 : 0;
        if (glow != glowTarget) {
            float step = (float) (GLOW_SPEED * seconds);
            glow = glow < glowTarget ? Math.min(glowTarget, glow + step) : Math.max(glowTarget, glow - step);
            moving = true;
        }
        return moving;
    }

    private boolean canGuide() {
        return compassAvailable && heading.isStarted() && !Double.isNaN(qibla);
    }

    private double currentHeading() {
        return compassAvailable && heading.isStarted() ? heading.get() : 0;
    }

    private double delta() {
        return QiblaMath.shortestTurn(heading.get(), qibla);
    }

    private void drawRing(Canvas canvas) {
        int gold = color(R.color.color_highlight);
        if (glow > 0) {
            fill.setColor(withAlpha(gold, 0.22f * glow));
            canvas.drawCircle(0, 0, RING + 14 * glow, fill);
        }
        fill.setColor(color(R.color.color_surface));
        canvas.drawCircle(0, 0, RING, fill);
        stroke.setColor(blend(color(R.color.color_border), gold, glow));
        stroke.setStrokeWidth(1.5f + 2.5f * glow);
        canvas.drawCircle(0, 0, RING, stroke);
        fill.setColor(color(R.color.color_qibla_center));
        canvas.drawCircle(0, 0, INNER, fill);
    }

    private void drawScale(Canvas canvas, float north) {
        stroke.setColor(color(R.color.color_qibla_tick));
        for (int degree = 0; degree < 360; degree += 5) {
            boolean major = degree % 30 == 0;
            stroke.setStrokeWidth(major ? 2.4f : 1.2f);
            canvas.save();
            canvas.rotate(north + degree);
            canvas.drawLine(0, -138, 0, major ? -124 : -131, stroke);
            canvas.restore();
        }
        for (int degree = 0; degree < 360; degree += 30) {
            boolean cardinal = degree % 90 == 0;
            text.setTypeface(cardinal ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            text.setTextSize(cardinal ? 20 : 11);
            text.setColor(color(degree == 0 ? R.color.color_error
                    : cardinal ? R.color.color_text_primary : R.color.color_text_secondary));
            double angle = Math.toRadians(north + degree);
            // Yazılar kadranla döner ama hep dik okunur
            drawCentered(canvas, cardinal ? cardinals[degree / 90] : String.valueOf(degree),
                    (float) Math.sin(angle) * 105, (float) -Math.cos(angle) * 105);
        }
    }

    private void drawQibla(Canvas canvas, float angle) {
        int gold = color(R.color.color_highlight);
        stroke.setColor(blend(color(R.color.color_secondary), gold, glow));
        stroke.setStrokeWidth(4);
        canvas.save();
        canvas.rotate(angle);
        for (int y = -78; y >= -86; y -= 8) {
            canvas.drawPoint(0, y, stroke);
        }
        canvas.drawPoint(0, -70, stroke);
        canvas.translate(0, -138);
        canvas.rotate(-angle);
        fill.setColor(color(R.color.color_background));
        canvas.drawCircle(0, 0, 25, fill);
        fill.setColor(blend(color(R.color.color_header_end), gold, glow));
        canvas.drawCircle(0, 0, 21, fill);
        fill.setColor(color(R.color.color_qibla_kaaba));
        canvas.drawPath(kaaba, fill);
        fill.setColor(gold);
        canvas.drawPath(kaabaBand, fill);
        canvas.restore();
    }

    private void drawCenter(Canvas canvas, boolean guided) {
        if (guided && turn == QiblaGuide.Turn.ALIGNED) {
            drawCenterTexts(canvas, getResources().getString(R.string.qibla_center_aligned), 28,
                    R.color.color_secondary, getResources().getString(R.string.qibla_center_aligned_sub));
        } else if (guided) {
            drawCenterTexts(canvas, degrees(Math.abs(delta())), 44, R.color.color_text_primary,
                    getResources().getString(turn == QiblaGuide.Turn.LEFT
                            ? R.string.qibla_center_left : R.string.qibla_center_right));
        } else if (!compassAvailable && !Double.isNaN(qibla)) {
            drawCenterTexts(canvas, degrees(qibla), 44, R.color.color_text_primary,
                    getResources().getString(R.string.qibla_center_from_north));
        } else {
            text.setTypeface(Typeface.DEFAULT);
            text.setColor(color(R.color.color_text_secondary));
            fitText(message, 16);
            drawCentered(canvas, message, 0, 0);
        }
    }

    private void drawCenterTexts(Canvas canvas, String main, float mainSize, @ColorRes int mainColor, String sub) {
        text.setTypeface(Typeface.DEFAULT_BOLD);
        text.setColor(color(mainColor));
        fitText(main, mainSize);
        drawCentered(canvas, main, 0, -10);
        text.setTypeface(Typeface.DEFAULT);
        text.setColor(color(R.color.color_text_secondary));
        fitText(sub, 14);
        drawCentered(canvas, sub, 0, 24);
    }

    /** Uzun çeviriler iç daireye sığacak kadar küçülür. */
    private void fitText(String value, float size) {
        text.setTextSize(size);
        float max = INNER * 2 - 28;
        float width = text.measureText(value);
        if (width > max) {
            text.setTextSize(size * max / width);
        }
    }

    private void drawCentered(Canvas canvas, String value, float x, float y) {
        canvas.drawText(value, x, y - (text.ascent() + text.descent()) / 2, text);
    }

    private static String degrees(double value) {
        return String.format(Locale.getDefault(), "%d°", Math.round(value));
    }

    @ColorInt
    private int color(@ColorRes int id) {
        return ContextCompat.getColor(getContext(), id);
    }

    @ColorInt
    private static int withAlpha(@ColorInt int color, float alpha) {
        return (color & 0x00FFFFFF) | (Math.round(255 * alpha) << 24);
    }

    @ColorInt
    private static int blend(@ColorInt int from, @ColorInt int to, float ratio) {
        return androidx.core.graphics.ColorUtils.blendARGB(from, to, ratio);
    }
}
