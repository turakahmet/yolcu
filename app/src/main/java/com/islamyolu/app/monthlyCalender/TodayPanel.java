package com.islamyolu.app.monthlyCalender;

import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.islamyolu.app.R;
import com.islamyolu.app.prayertimes.PrayerCountdown;
import com.islamyolu.app.prayertimes.PrayerDisplay;
import com.islamyolu.app.prayertimes.PrayerSlot;
import com.islamyolu.app.prayertimes.PrayerTimeline;
import com.islamyolu.app.prayertimes.db.PrayerDayEntity;
import com.islamyolu.app.prayertimes.ui.PrayerTimesViewModel;

import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Takvimin üst bölümü: sıradaki vakte geri sayım ve bugünün altı vakti. Ekran açıkken vakit girince
 * resim ve vurgu, gün dönünce bütün takvim yenilenir.
 */
final class TodayPanel {

    private static final int PROGRESS_MAX = 1000;
    private static final float PASSED_ALPHA = 0.6f;
    /** Saniye değiştikten hemen sonra çizilir (ana ekran ve widget ile aynı değer) */
    private static final long TICK_MARGIN_MS = 15;

    private final ImageView photo;
    private final TextView label;
    private final TextView countdown;
    private final TextView detail;
    private final ProgressBar progress;
    private final View retry;
    private final Map<PrayerSlot, View> slots = new EnumMap<>(PrayerSlot.class);
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = this::tick;
    private final Runnable onDayChanged;

    @Nullable
    private PrayerTimeline timeline;
    @Nullable
    private LocalDate shownDay;
    @Nullable
    private Instant shownNext;
    private int shownPhoto;
    private boolean resumed;

    TodayPanel(@NonNull View root, @NonNull Runnable onRetry, @NonNull Runnable onDayChanged) {
        this.onDayChanged = onDayChanged;
        photo = root.findViewById(R.id.calendarPhoto);
        label = root.findViewById(R.id.calendarNextLabel);
        countdown = root.findViewById(R.id.calendarCountdown);
        detail = root.findViewById(R.id.calendarNextTime);
        progress = root.findViewById(R.id.calendarProgress);
        progress.setMax(PROGRESS_MAX);
        retry = root.findViewById(R.id.calendarRetry);
        retry.setOnClickListener(v -> onRetry.run());
        LinearLayout strip = root.findViewById(R.id.calendarTodayStrip);
        for (PrayerSlot slot : PrayerSlot.values()) {
            View view = LayoutInflater.from(strip.getContext())
                    .inflate(R.layout.item_calendar_slot, strip, false);
            ((TextView) view.findViewById(R.id.slotName)).setText(PrayerDisplay.nameRes(slot));
            strip.addView(view);
            slots.put(slot, view);
        }
    }

    void show(@NonNull PrayerTimesViewModel.State state) {
        handler.removeCallbacks(tick);
        shownNext = null;
        timeline = state.status == PrayerTimesViewModel.Status.OK ? state.timeline : null;
        retry.setVisibility(state.status == PrayerTimesViewModel.Status.OUTDATED_OFFLINE
                ? View.VISIBLE : View.GONE);
        if (timeline != null) {
            shownDay = timeline.cityToday(Instant.now());
            showToday();
            if (resumed) {
                tick();
            }
        } else {
            shownDay = null;
            showMessage(state.status == PrayerTimesViewModel.Status.UPDATING
                    ? R.string.prayer_status_updating : R.string.prayer_status_outdated_offline);
        }
    }

    void resume() {
        resumed = true;
        handler.removeCallbacks(tick);
        tick();
    }

    void pause() {
        resumed = false;
        handler.removeCallbacks(tick);
    }

    private void tick() {
        if (timeline == null) {
            return;
        }
        Instant now = Instant.now();
        if (!Objects.equals(shownDay, timeline.cityToday(now))) {
            // Gün döndü ya da veri bitti: durum ve takvim yeniden okunur
            onDayChanged.run();
            return;
        }
        PrayerCountdown value = PrayerCountdown.of(timeline, now);
        if (value == null) {
            showMessage(R.string.prayer_status_outdated_offline);
            return;
        }
        if (!value.next.instant.equals(shownNext)) {
            shownNext = value.next.instant;
            showNext(value.next, now);
        }
        countdown.setText(value.text());
        float elapsed = value.elapsedFraction(timeline, now);
        progress.setVisibility(elapsed < 0 ? View.INVISIBLE : View.VISIBLE);
        progress.setProgress(Math.round(elapsed * PROGRESS_MAX));
        handler.postDelayed(tick, value.millisUntilTick + TICK_MARGIN_MS);
    }

    private void showToday() {
        PrayerDayEntity today = timeline != null && shownDay != null ? timeline.day(shownDay) : null;
        for (PrayerSlot slot : PrayerSlot.values()) {
            String time = PrayerDisplay.time(today != null ? slot.timeOf(today) : null);
            ((TextView) slotView(slot).findViewById(R.id.slotTime)).setText(time);
        }
    }

    private void showNext(PrayerTimeline.Moment next, Instant now) {
        label.setText(PrayerDisplay.remainingLabelRes(next.slot));
        detail.setVisibility(View.VISIBLE);
        detail.setText(detail.getContext().getString(R.string.calendar_next_time, next.time));
        showPhoto(photoOf(next.slot));
        for (PrayerSlot slot : PrayerSlot.values()) {
            Instant at = timeline != null && shownDay != null ? timeline.instantOf(shownDay, slot) : null;
            boolean active = next.slot == slot && next.date.equals(shownDay);
            View view = slotView(slot);
            // Yazı renkleri "activated" durumuna bağlıdır (color_calendar_slot_*)
            view.setActivated(active);
            view.setAlpha(at != null && !at.isAfter(now) ? PASSED_ALPHA : 1f);
        }
    }

    private void showMessage(int text) {
        label.setText(text);
        countdown.setText("");
        detail.setVisibility(View.GONE);
        progress.setVisibility(View.INVISIBLE);
        showPhoto(R.drawable.imsak_mountly);
        for (PrayerSlot slot : PrayerSlot.values()) {
            View view = slotView(slot);
            view.setActivated(false);
            view.setAlpha(1f);
            ((TextView) view.findViewById(R.id.slotTime)).setText(PrayerDisplay.EMPTY_TIME);
        }
    }

    private View slotView(PrayerSlot slot) {
        return Objects.requireNonNull(slots.get(slot));
    }

    /** Glide resmi kartın boyutunda çözer; kaynaklar büyük olduğu için doğrudan yüklenmez. */
    private void showPhoto(@DrawableRes int id) {
        if (shownPhoto != id) {
            shownPhoto = id;
            Glide.with(photo).load(id).centerCrop().into(photo);
        }
    }

    @DrawableRes
    private static int photoOf(PrayerSlot slot) {
        switch (slot) {
            case GUNES:
                return R.drawable.gunes_mountly;
            case OGLE:
                return R.drawable.ogle_mountly;
            case IKINDI:
                return R.drawable.ikindi_mountly;
            case AKSAM:
                return R.drawable.aksam_mountly;
            case YATSI:
                return R.drawable.yatsi_mountly;
            default:
                return R.drawable.imsak_mountly;
        }
    }
}
