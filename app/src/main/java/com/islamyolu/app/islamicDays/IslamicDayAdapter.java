package com.islamyolu.app.islamicDays;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;
import com.islamyolu.app.R;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/** Ay başlıkları ve dini gün kartları. */
final class IslamicDayAdapter extends RecyclerView.Adapter<IslamicDayAdapter.ViewHolder> {

    interface Listener {
        void onEventClick(@NonNull ReligiousEvent event);
    }

    private static final float PASSED_ALPHA = 0.6f;

    /** Ay başlığı (event null) ya da kart */
    private static final class Row {
        final LocalDate month;
        final ReligiousEvent event;

        Row(LocalDate month, @Nullable ReligiousEvent event) {
            this.month = month;
            this.event = event;
        }
    }

    private final ReligiousDayText text;
    private final Listener listener;
    private final List<Row> rows = new ArrayList<>();
    private LocalDate today = LocalDate.now();
    @Nullable
    private ReligiousEvent next;

    IslamicDayAdapter(@NonNull ReligiousDayText text, @NonNull Listener listener) {
        this.text = text;
        this.listener = listener;
    }

    void show(@NonNull List<ReligiousEvent> events, @Nullable ReligiousEvent next, @NonNull LocalDate today) {
        this.next = next;
        this.today = today;
        rows.clear();
        YearMonth month = null;
        for (ReligiousEvent event : events) {
            if (!YearMonth.from(event.first).equals(month)) {
                month = YearMonth.from(event.first);
                rows.add(new Row(event.first, null));
            }
            rows.add(new Row(event.first, event));
        }
        notifyDataSetChanged();
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    @Override
    public int getItemViewType(int position) {
        return rows.get(position).event == null ? R.layout.item_religious_month : R.layout.item_religious_day;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(viewType, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Row row = rows.get(position);
        if (row.event == null) {
            ((TextView) holder.itemView).setText(text.monthYear(row.month));
            return;
        }
        ReligiousEvent event = row.event;
        Context context = holder.itemView.getContext();
        boolean isNext = event == next;
        holder.day.setText(String.valueOf(event.first.getDayOfMonth()));
        holder.month.setText(text.shortMonth(event.first));
        holder.name.setText(event.type.nameRes);
        holder.detail.setText(text.detail(event));
        holder.remaining.setText(text.remaining(event.daysUntil(today)));
        // Gece ve gündüz günleri renkle ayrılır (bg_religious_date, color_religious_date)
        holder.date.setActivated(event.type.night);
        holder.remaining.setActivated(isNext);

        MaterialCardView card = (MaterialCardView) holder.itemView;
        card.setStrokeColor(context.getColor(isNext ? R.color.color_home_prayer_active : R.color.color_border));
        card.setStrokeWidth(context.getResources().getDimensionPixelSize(isNext
                ? R.dimen.religious_stroke_next : R.dimen.religious_stroke));
        card.setAlpha(event.isPast(today) ? PASSED_ALPHA : 1f);
        card.setOnClickListener(v -> listener.onEventClick(event));
    }

    static final class ViewHolder extends RecyclerView.ViewHolder {
        final View date;
        final TextView day;
        final TextView month;
        final TextView name;
        final TextView detail;
        final TextView remaining;

        ViewHolder(@NonNull View view) {
            super(view);
            date = view.findViewById(R.id.religiousDate);
            day = view.findViewById(R.id.religiousDay);
            month = view.findViewById(R.id.religiousMonth);
            name = view.findViewById(R.id.religiousName);
            detail = view.findViewById(R.id.religiousDetail);
            remaining = view.findViewById(R.id.religiousRemaining);
        }
    }
}
