package com.islamyolu.app.main;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Ana Sayfa başlığının arka planı.
 * <ul>
 *   <li>Açıkken: alt köşeleri yuvarlak cami fotoğrafı. Fotoğraf başlığın altına kadar inmez
 *       ({@link #setBottomInset}); vakit kartının alt yarısı sayfa zemini üstünde kalır.</li>
 *   <li>Yukarı kaydırılınca: fotoğrafın üstüne yeşil başlık geçişi gelir ({@link #setPinned}).</li>
 * </ul>
 * Görsel bozulmadan ölçeklenir ve sığacak şekilde kırpılır (centerCrop). Dikeyde {@code focusY}
 * oranındaki satır ortada tutulur, böylece cami her ekran oranında görünür kalır.
 */
final class HeaderPhotoDrawable extends Drawable {

    private final int bitmapWidth;
    private final int bitmapHeight;
    private final float cornerRadius;
    private final float focusY;
    @ColorInt
    private final int[] scrimColors;
    @ColorInt
    private final int pinnedStart;
    @ColorInt
    private final int pinnedEnd;
    private final BitmapShader shader;
    private final Paint photoPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint scrimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pinnedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix matrix = new Matrix();
    private final Path photoShape = new Path();
    private final Path pinnedShape = new Path();
    private int bottomInset;

    /**
     * @param cornerRadius alt köşe yarıçapı (px)
     * @param focusY       görselde ortada tutulacak dikey konum (0 = üst, 1 = alt)
     * @param scrimColors  yazılar okunsun diye üstten alta karartma renkleri (yarı saydam)
     * @param pinnedStart  yukarı kaydırılınca gelen yeşil geçişin başlangıcı
     * @param pinnedEnd    yeşil geçişin bitişi
     */
    HeaderPhotoDrawable(@NonNull Bitmap bitmap, float cornerRadius, float focusY, @NonNull int[] scrimColors,
                        @ColorInt int pinnedStart, @ColorInt int pinnedEnd) {
        this.bitmapWidth = bitmap.getWidth();
        this.bitmapHeight = bitmap.getHeight();
        this.cornerRadius = cornerRadius;
        this.focusY = focusY;
        this.scrimColors = scrimColors;
        this.pinnedStart = pinnedStart;
        this.pinnedEnd = pinnedEnd;
        shader = new BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        photoPaint.setShader(shader);
        pinnedPaint.setAlpha(0);
    }

    /** Fotoğrafın altında sayfa zeminine bırakılan yükseklik (px) */
    void setBottomInset(int inset) {
        if (bottomInset != inset) {
            bottomInset = inset;
            onBoundsChange(getBounds());
            invalidateSelf();
        }
    }

    /** @param fraction 0 = fotoğraf, 1 = yalnızca yeşil geçiş */
    void setPinned(float fraction) {
        int alpha = Math.round(255 * Math.max(0f, Math.min(1f, fraction)));
        if (pinnedPaint.getAlpha() != alpha) {
            pinnedPaint.setAlpha(alpha);
            invalidateSelf();
        }
    }

    @Override
    protected void onBoundsChange(@NonNull Rect bounds) {
        float width = bounds.width();
        float height = bounds.height() - bottomInset;
        if (width <= 0 || height <= 0) {
            return;
        }
        float scale = Math.max(width / bitmapWidth, height / bitmapHeight);
        float scaledHeight = bitmapHeight * scale;
        float dx = (width - bitmapWidth * scale) / 2f;
        // focusY satırı ortaya gelsin; görselin dışına taşmasın
        float dy = height / 2f - focusY * scaledHeight;
        dy = Math.max(height - scaledHeight, Math.min(0f, dy));

        matrix.setScale(scale, scale);
        matrix.postTranslate(bounds.left + dx, bounds.top + dy);
        shader.setLocalMatrix(matrix);

        float photoBottom = bounds.top + height;
        setRoundedBottom(photoShape, bounds, photoBottom);
        setRoundedBottom(pinnedShape, bounds, bounds.bottom);
        scrimPaint.setShader(new LinearGradient(0, bounds.top, 0, photoBottom,
                scrimColors, null, Shader.TileMode.CLAMP));
        pinnedPaint.setShader(new LinearGradient(bounds.left, 0, bounds.right, 0,
                pinnedStart, pinnedEnd, Shader.TileMode.CLAMP));
    }

    private void setRoundedBottom(Path path, Rect bounds, float bottom) {
        float r = Math.min(cornerRadius, (bottom - bounds.top) / 2f);
        path.reset();
        path.addRoundRect(new RectF(bounds.left, bounds.top, bounds.right, bottom),
                new float[]{0, 0, 0, 0, r, r, r, r}, Path.Direction.CW);
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        int pinned = pinnedPaint.getAlpha();
        if (pinned < 255) {
            canvas.drawPath(photoShape, photoPaint);
            canvas.drawPath(photoShape, scrimPaint);
        }
        if (pinned > 0) {
            canvas.drawPath(pinnedShape, pinnedPaint);
        }
    }

    @Override
    public void setAlpha(int alpha) {
        photoPaint.setAlpha(alpha);
        invalidateSelf();
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
        photoPaint.setColorFilter(colorFilter);
        invalidateSelf();
    }

    /** Zorunlu soyut metot; API 29+ sistem kullanmaz */
    @SuppressWarnings("deprecation")
    @Override
    public int getOpacity() {
        // Yuvarlak köşelerin dışı saydam
        return PixelFormat.TRANSLUCENT;
    }
}
