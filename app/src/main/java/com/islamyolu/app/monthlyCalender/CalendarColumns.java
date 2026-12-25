package com.islamyolu.app.monthlyCalender;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.islamyolu.app.R;
import com.islamyolu.app.prayertimes.PrayerDisplay;
import com.islamyolu.app.prayertimes.PrayerSlot;

import java.util.ArrayList;
import java.util.List;

/**
 * Takvim tablosunun altı vakit sütunu. Başlık ve satırlar aynı ölçüyü kullanır, sütunlar hizalı kalır.
 * Dar ekranda ya da büyük yazıda gün, saatlerin üstüne alınır ({@link #stacked}); böylece saatler
 * küçülmeden sığar.
 */
final class CalendarColumns {

    private static final String WIDEST_TIME = "00:00";

    final boolean stacked;
    /** Vakit adlarının ortak yazı boyutu (px): en uzunu sütuna sığar */
    private final float labelSize;
    private final float timeSize;

    CalendarColumns(@NonNull Context context, int tableWidth) {
        Resources res = context.getResources();
        int gap = res.getDimensionPixelSize(R.dimen.calendar_column_gap);
        int content = tableWidth - 2 * res.getDimensionPixelSize(R.dimen.calendar_row_padding);
        int beside = (content - res.getDimensionPixelSize(R.dimen.calendar_day_width)) / PrayerSlot.values().length;
        float time = res.getDimension(R.dimen.calendar_time_text);
        stacked = beside - gap < width(WIDEST_TIME, time, false);
        int column = (stacked ? content / PrayerSlot.values().length : beside) - gap;
        timeSize = fit(time, width(WIDEST_TIME, time, false), column);
        float label = res.getDimension(R.dimen.calendar_label_text);
        float widest = 0;
        for (PrayerSlot slot : PrayerSlot.values()) {
            widest = Math.max(widest, width(context.getString(PrayerDisplay.nameRes(slot)), label, true));
        }
        labelSize = fit(label, widest, column);
    }

    void addLabels(@NonNull LinearLayout container) {
        container.removeAllViews();
        for (PrayerSlot slot : PrayerSlot.values()) {
            TextView view = add(container, labelSize);
            view.setTypeface(Typeface.DEFAULT_BOLD);
            view.setTextColor(container.getContext().getColor(R.color.color_icon));
            view.setText(PrayerDisplay.nameRes(slot));
        }
    }

    /** Satırın saat hücreleri, {@link PrayerSlot} sırasıyla. */
    @NonNull
    List<TextView> addTimes(@NonNull LinearLayout container) {
        List<TextView> views = new ArrayList<>();
        for (int i = 0; i < PrayerSlot.values().length; i++) {
            TextView view = add(container, timeSize);
            view.setFontFeatureSettings("tnum");
            view.setTextColor(container.getContext().getColor(R.color.color_text_primary));
            views.add(view);
        }
        return views;
    }

    private static TextView add(LinearLayout container, float textSize) {
        TextView view = new TextView(container.getContext());
        view.setGravity(Gravity.CENTER);
        view.setMaxLines(1);
        view.setTextSize(TypedValue.COMPLEX_UNIT_PX, textSize);
        container.addView(view, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        return view;
    }

    private static float fit(float size, float width, int available) {
        return width > available && available > 0 ? size * available / width : size;
    }

    private static float width(String text, float size, boolean bold) {
        Paint paint = new Paint();
        paint.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        paint.setTextSize(size);
        return paint.measureText(text);
    }
}
