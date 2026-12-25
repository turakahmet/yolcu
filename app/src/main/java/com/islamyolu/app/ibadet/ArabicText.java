package com.islamyolu.app.ibadet;

import android.graphics.Typeface;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.style.MetricAffectingSpan;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.res.ResourcesCompat;

import com.islamyolu.app.R;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Arapça metnin gösterimi. Tamamı Arapça olan alanlar {@link #setArabic}, içinde Arapça geçebilen
 * Türkçe metinler {@link #setMixed} ile yazılır; harekeli metin her cihazda aynı yazı tipiyle görünür.
 */
final class ArabicText {

    private static final String LETTERS = "[\\u0600-\\u06FF\\u0750-\\u077F\\u08A0-\\u08FF\\uFB50-\\uFDFF\\uFE70-\\uFEFE]+";
    private static final Pattern ARABIC = Pattern.compile(LETTERS + "(?:\\s+" + LETTERS + ")*");
    private static final Locale LOCALE = Locale.forLanguageTag("ar");
    /** Arapça harfler aynı puntoda küçük kalır, harekeler okunmaz */
    private static final float MIXED_SCALE = 1.35f;

    private ArabicText() {
    }

    static void setArabic(@NonNull TextView view, @Nullable String text) {
        view.setTextLocale(LOCALE);
        view.setText(text);
    }

    static void setMixed(@NonNull TextView view, @Nullable String text) {
        if (text == null) {
            view.setText(null);
            return;
        }
        Matcher matcher = ARABIC.matcher(text);
        if (!matcher.find()) {
            view.setText(text);
            return;
        }
        Typeface typeface = ResourcesCompat.getFont(view.getContext(), R.font.scheherazade_new);
        SpannableString styled = new SpannableString(text);
        do {
            styled.setSpan(new ArabicSpan(typeface), matcher.start(), matcher.end(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        } while (matcher.find());
        view.setText(styled);
    }

    /** TypefaceSpan(Typeface) API 28 istediği için kendi karşılığı. */
    private static final class ArabicSpan extends MetricAffectingSpan {

        @Nullable
        private final Typeface typeface;

        ArabicSpan(@Nullable Typeface typeface) {
            this.typeface = typeface;
        }

        @Override
        public void updateMeasureState(@NonNull TextPaint paint) {
            apply(paint);
        }

        @Override
        public void updateDrawState(TextPaint paint) {
            apply(paint);
        }

        private void apply(TextPaint paint) {
            paint.setTypeface(typeface);
            paint.setTextLocale(LOCALE);
            paint.setTextSize(paint.getTextSize() * MIXED_SCALE);
        }
    }
}
