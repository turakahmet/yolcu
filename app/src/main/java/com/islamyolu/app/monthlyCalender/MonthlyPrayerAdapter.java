package com.islamyolu.app.monthlyCalender;

import android.content.Context;
import android.graphics.Outline;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.islamyolu.app.R;
import com.islamyolu.app.prayertimes.PrayerDisplay;
import com.islamyolu.app.prayertimes.PrayerSlot;

import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Takvim satırları: seçili ayın günleri, şehrin yerel saatiyle; boş vakit "—". */
final class MonthlyPrayerAdapter extends RecyclerView.Adapter<MonthlyPrayerAdapter.ViewHolder> {

    interface Listener {
        void onDayClick(@NonNull PrayerCalendar.Day day);
    }

    private final Listener listener;
    private final DateTimeFormatter weekday;
    private final DateTimeFormatter spokenDate;
    private List<PrayerCalendar.Day> days = Collections.emptyList();
    @Nullable
    private CalendarColumns columns;

    MonthlyPrayerAdapter(@NonNull Locale locale, @NonNull Listener listener) {
        this.listener = listener;
        weekday = DateTimeFormatter.ofPattern("EEE", locale);
        spokenDate = DateTimeFormatter.ofPattern("d MMMM EEEE", locale);
    }

    void setDays(@NonNull List<PrayerCalendar.Day> days) {
        this.days = days;
        notifyDataSetChanged();
    }

    /** Tablo genişliği belli olunca ya da değişince; satırlar yeni ölçüyle baştan kurulur. */
    void setColumns(@NonNull RecyclerView list, @NonNull CalendarColumns columns) {
        this.columns = columns;
        list.getRecycledViewPool().clear();
        list.setAdapter(this);
    }

    @Override
    public int getItemCount() {
        return columns == null ? 0 : days.size();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LinearLayout row = (LinearLayout) LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_calendar_day, parent, false);
        return new ViewHolder(row, columns);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        PrayerCalendar.Day day = days.get(position);
        Context context = holder.itemView.getContext();
        String name = day.today ? context.getString(R.string.calendar_today) : day.date.format(weekday);
        holder.day.setText(String.valueOf(day.date.getDayOfMonth()));
        holder.day.setTextColor(context.getColor(day.today ? R.color.color_icon : R.color.color_text_primary));
        holder.weekday.setText(name);
        holder.weekday.setTextColor(context.getColor(day.today ? R.color.color_icon
                : day.isFriday() ? R.color.color_hadith_title : R.color.color_text_secondary));
        holder.background.setBackgroundColor(context.getColor(day.today ? R.color.color_surface_variant
                : day.isFriday() ? R.color.color_calendar_friday : R.color.color_surface));

        StringBuilder spoken = new StringBuilder(day.date.format(spokenDate));
        for (PrayerSlot slot : PrayerSlot.values()) {
            String time = PrayerDisplay.time(slot.timeOf(day.times));
            holder.times.get(slot.ordinal()).setText(time);
            spoken.append(", ").append(context.getString(PrayerDisplay.nameRes(slot))).append(' ').append(time);
        }
        holder.itemView.setContentDescription(spoken);
        holder.itemView.setOnClickListener(v -> listener.onDayClick(day));
        // Tablonun alt köşeleri
        holder.itemView.setClipToOutline(position == getItemCount() - 1);
    }

    static final class ViewHolder extends RecyclerView.ViewHolder {
        final View background;
        final TextView day;
        final TextView weekday;
        final List<TextView> times;

        ViewHolder(@NonNull LinearLayout row, @NonNull CalendarColumns columns) {
            super(row);
            background = row;
            day = row.findViewById(R.id.calendarDay);
            weekday = row.findViewById(R.id.calendarWeekday);
            LinearLayout timesRow = row.findViewById(R.id.calendarTimes);
            if (columns.stacked) {
                stack(row, timesRow);
            }
            times = columns.addTimes(timesRow);
            row.setOutlineProvider(new BottomCorners());
        }

        /** Gün ve gün adı yan yana üstte, saatler altta tam genişlikte. */
        private static void stack(LinearLayout row, LinearLayout timesRow) {
            row.setOrientation(LinearLayout.VERTICAL);
            LinearLayout date = row.findViewById(R.id.calendarDate);
            date.setOrientation(LinearLayout.HORIZONTAL);
            date.setBaselineAligned(true);
            date.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            View weekday = row.findViewById(R.id.calendarWeekday);
            ((ViewGroup.MarginLayoutParams) weekday.getLayoutParams()).setMarginStart(
                    row.getResources().getDimensionPixelSize(R.dimen.calendar_row_padding));
            timesRow.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }

    private static final class BottomCorners extends ViewOutlineProvider {
        @Override
        public void getOutline(View view, Outline outline) {
            int radius = view.getResources().getDimensionPixelSize(R.dimen.calendar_corner);
            outline.setRoundRect(0, -radius, view.getWidth(), view.getHeight(), radius);
        }
    }
}
