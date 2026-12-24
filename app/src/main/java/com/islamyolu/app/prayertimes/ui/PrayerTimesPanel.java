package com.islamyolu.app.prayertimes.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.os.Handler;
import android.os.Looper;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.RelativeSizeSpan;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;

import com.islamyolu.app.R;
import com.islamyolu.app.preferences.SettingsPreferences;
import com.islamyolu.app.prayertimes.PrayerCountdown;
import com.islamyolu.app.prayertimes.PrayerDisplay;
import com.islamyolu.app.prayertimes.Kerahat;
import com.islamyolu.app.prayertimes.PrayerSlot;
import com.islamyolu.app.prayertimes.PrayerTimeline;
import com.islamyolu.app.prayertimes.db.PrayerDayEntity;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;

/**
 * Ana ekrandaki vakit şeridi ve geri sayım (eski PrayerTimesFetcher'ın yerini alır).
 * Davranış korunur: sıradaki vakit vurgulanır, son 20/10 dakikada renk değişir, kerahat vakti
 * (ayar açıksa) öğle/akşamdan önceki 45 dakikada ve güneş doğduktan sonraki 45 dakikada gösterilir.
 * Hesaplar Room'daki vakitlerle, şehrin gmt farkına göre yapılır (cihaz saat diliminden bağımsız).
 */
public class PrayerTimesPanel {


    public static final class Views {
        public final Map<PrayerSlot, TextView> times = new EnumMap<>(PrayerSlot.class);
        public final Map<PrayerSlot, LinearLayout> layouts = new EnumMap<>(PrayerSlot.class);
        public TextView remainingLabel;
        /**
         * İsteğe bağlı: kerahat uyarısı vakit etiketinin üstünde ayrı satırda. Yoksa uyarı vakit
         * etiketine eklenir ("Öğle vaktine kalan / KERAHAT VAKTİ İÇİNDESİNİZ").
         */
        @Nullable
        public TextView kerahatLabel;
        public TextView remainingTime;
        /** İsteğe bağlı: şehir adını gösteren alan (Ana Sayfa'da başlıktaki şehir düğmesi) */
        @Nullable
        public TextView cityName;
        public View refreshLayout;
        /** İsteğe bağlı: Ana Sayfa'nın büyük sayacı (saniyesi küçük yazılır) */
        @Nullable public TextView remainingLarge;
        /** İsteğe bağlı: içinde bulunulan vaktin ne kadarının geçtiği (en çok {@link #PROGRESS_MAX}) */
        @Nullable public ProgressBar progress;
    }

    private final Context context;
    private final Views views;
    private final SettingsPreferences settings;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            long delay = renderCountdown();
            if (delay > 0) {
                // Gösterilen saniyenin değiştiği anda çizilir (sabit 1 sn aralık kayıp saniye atlıyordu)
                handler.postDelayed(this, delay + TICK_SLACK_MS);
            }
        }
    };

    /** Saniye sınırının hemen sonrasına düşmek için küçük pay */
    private static final long TICK_SLACK_MS = 15;
    private static final long RELOAD_THROTTLE_MS = 60_000;
    /** Büyük sayaçta saniye bölümünün (":26") boyut oranı ve başladığı yer */
    private static final float SECONDS_SCALE = 0.57f;
    private static final int SECONDS_START = 5;
    private static final int PROGRESS_MAX = 1000;
    /** Geçmiş vakitlerin opaklığı */
    private static final float PAST_ALPHA = 0.6f;
    private long lastReloadRequestMs;

    @Nullable private PrayerTimesViewModel.State state;
    @Nullable private PrayerSlot highlighted;
    /** Vakit şeridi yeşil başlıkta mı (beyaz yazı) yoksa kart üstünde mi (tema renkleri) */
    private boolean onHeader;
    /** Sıradaki vakit bugünse ondan öncekiler geçmiş sayılır */
    private boolean nextIsToday;
    @Nullable private final Runnable onTimelineExhausted;

    /**
     * @param onTimelineExhausted eldeki günler bittiğinde (uygulama günlerce açık kaldıysa) yeniden
     *                            yükleme için çağrılır
     */
    public PrayerTimesPanel(@NonNull Context context, @NonNull Views views, @NonNull SettingsPreferences settings,
                            @Nullable Runnable onTimelineExhausted) {
        this.context = context;
        this.views = views;
        this.settings = settings;
        this.onTimelineExhausted = onTimelineExhausted;
    }

    public void render(@NonNull PrayerTimesViewModel.State newState) {
        state = newState;
        highlighted = null;
        if (views.cityName != null) {
            views.cityName.setText(newState.selection != null
                    ? newState.selection.getCityName()
                    : context.getString(R.string.prayer_choose_city));
        }

        showTodayTimes(newState.status == PrayerTimesViewModel.Status.OK
                ? newState.timeline.today(Instant.now()) : null);
        styleCells();

        if (newState.status == PrayerTimesViewModel.Status.OK) {
            views.refreshLayout.setVisibility(View.GONE);
            start();
        } else {
            stop();
            views.refreshLayout.setVisibility(View.VISIBLE);
            views.remainingTime.setText("");
            showLarge(null, -1f);
            showKerahat(false);
            views.remainingLabel.setText(statusMessage(newState.status));
            views.remainingTime.setTextColor(color(R.color.color_on_header));
        }
    }

    public void start() {
        handler.removeCallbacks(tick);
        handler.post(tick);
    }

    public void stop() {
        handler.removeCallbacks(tick);
    }

    private void showTodayTimes(@Nullable PrayerDayEntity today) {
        for (PrayerSlot slot : PrayerSlot.values()) {
            views.times.get(slot).setText(today != null ? PrayerDisplay.time(slot.timeOf(today)) : PrayerDisplay.EMPTY_TIME);
        }
    }

    /** @return bir sonraki çizime kadar ms; geri sayım durduysa 0 */
    private long renderCountdown() {
        if (state == null) return 0;
        Instant now = Instant.now();
        PrayerTimeline timeline = state.timeline;
        PrayerCountdown countdown = PrayerCountdown.of(timeline, now);
        PrayerDayEntity today = timeline.today(now);
        if (countdown == null || today == null) {
            // Eldeki günler bitti (ör. uygulama günlerce açık kaldı): Room'dan yeniden yüklenir;
            // gerçekten veri yoksa ViewModel durumu belirler
            views.remainingTime.setText("");
            showLarge(null, -1f);
            showKerahat(false);
            views.remainingLabel.setText(statusMessage(PrayerTimesViewModel.Status.OUTDATED_OFFLINE));
            // Room'da da sonraki gün yoksa yükleme aynı sonucu verir: döngüye girmesin diye dakikada bir
            long nowMs = System.currentTimeMillis();
            if (onTimelineExhausted != null && nowMs - lastReloadRequestMs > RELOAD_THROTTLE_MS) {
                lastReloadRequestMs = nowMs;
                onTimelineExhausted.run();
            }
            return 0;
        }
        PrayerTimeline.Moment next = countdown.next;
        // Gece yarısı sıradaki vakit (imsak) aynı kalır ama artık bugünündür
        if (next.slot != highlighted || nextIsToday != next.date.equals(timeline.cityToday(now))) {
            // Vakit değişti (gece yarısı yeni gün de dahil): bugünün vakitleri ve vurgu yenilenir
            showTodayTimes(today);
            highlighted = next.slot;
            nextIsToday = next.date.equals(timeline.cityToday(now));
            styleCells();
        }

        Duration remaining = countdown.remaining();
        views.remainingTime.setText(countdown.text());
        showLarge(countdown.text(), countdown.elapsedFraction(timeline, now));
        String label = context.getString(PrayerDisplay.remainingLabelRes(next.slot));
        long minutes = remaining.toMinutes();
        boolean kerahatEnabled = settings.isKerahatOn();

        boolean kerahat = false;
        if (minutes < 10) {
            setCountdownColor(R.color.color_countdown_urgent);
        } else if (minutes < 20) {
            setCountdownColor(R.color.color_countdown_soon);
        } else if (kerahatEnabled && minutes < Kerahat.MINUTES
                && Kerahat.precedes(next.slot)) {
            setCountdownColor(R.color.color_countdown_kerahat);
            kerahat = true;
        } else if (kerahatEnabled && next.slot == PrayerSlot.OGLE && isAfterSunriseKerahat(timeline, next.date, now)) {
            setCountdownColor(R.color.color_countdown_kerahat);
            kerahat = true;
        } else {
            setCountdownColor(R.color.color_on_header);
        }
        showKerahat(kerahat);
        if (kerahat && views.kerahatLabel == null) {
            views.remainingLabel.setText(context.getString(R.string.prayer_remaining_with_kerahat,
                    label, context.getString(R.string.kerahat_in_progress)));
        } else {
            views.remainingLabel.setText(label);
        }
        return countdown.millisUntilTick;
    }

    /** Kerahat uyarısını vakit etiketinin üstünde gösterir/gizler (ayrı etiket varsa). */
    private void showKerahat(boolean visible) {
        if (views.kerahatLabel != null) {
            views.kerahatLabel.setVisibility(visible ? View.VISIBLE : View.GONE);
        }
    }

    /** Güneş doğduktan sonraki 45 dakika */
    private static boolean isAfterSunriseKerahat(PrayerTimeline timeline, LocalDate date, Instant now) {
        Instant sunrise = timeline.instantOf(date, PrayerSlot.GUNES);
        return sunrise != null && now.isAfter(sunrise)
                && now.isBefore(sunrise.plus(Duration.ofMinutes(Kerahat.MINUTES)));
    }

    /** Uyarı (son 20/10 dk, kerahat) yalnızca geri sayım rakamlarının rengiyle gösterilir. */
    private void setCountdownColor(@ColorRes int colorRes) {
        int value = color(colorRes);
        views.remainingTime.setTextColor(value);
        if (views.remainingLarge != null) {
            views.remainingLarge.setTextColor(value);
        }
    }

    /**
     * Büyük sayaç ve ilerleme çubuğu.
     *
     * @param text     "02:11:26"; null ise boş sayaç
     * @param fraction geçen oran (0..1); eksi ise çubuk gizlenir (yeri korunur)
     */
    private void showLarge(@Nullable String text, float fraction) {
        if (views.remainingLarge != null) {
            SpannableString value = new SpannableString(
                    text != null ? text : context.getString(R.string.countdown_empty));
            value.setSpan(new RelativeSizeSpan(SECONDS_SCALE), SECONDS_START, value.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            views.remainingLarge.setText(value);
        }
        if (views.progress != null) {
            views.progress.setVisibility(fraction < 0 ? View.INVISIBLE : View.VISIBLE);
            views.progress.setProgress(Math.round(PROGRESS_MAX * Math.max(0f, fraction)));
        }
    }

    /** Vakit şeridi üstte sabitlenince (yeşil zemin) veya kart görünümüne dönünce çağrılır. */
    public void setOnHeader(boolean onHeader) {
        if (this.onHeader != onHeader) {
            this.onHeader = onHeader;
            styleCells();
        }
    }

    private void styleCells() {
        for (Map.Entry<PrayerSlot, LinearLayout> cell : views.layouts.entrySet()) {
            PrayerSlot slot = cell.getKey();
            boolean past = highlighted != null && nextIsToday && slot.compareTo(highlighted) < 0;
            styleCell(cell.getValue(), slot == highlighted, past);
        }
    }

    /**
     * Sıradaki vakit: kartta yeşil, yeşil başlıkta altın dolgu. Geçmiş vakitler soluk.
     * Hücrede sırasıyla ikon, vakit adı ve saat bulunur.
     */
    private void styleCell(LinearLayout cell, boolean active, boolean past) {
        int background = 0;
        int icon;
        int name;
        int time;
        if (active) {
            background = onHeader ? R.drawable.bg_home_prayer_active_pinned : R.drawable.bg_home_prayer_active;
            name = onHeader ? R.color.color_on_prayer_active : R.color.color_on_header;
            time = name;
            icon = onHeader ? name : R.color.color_highlight;
        } else if (onHeader) {
            icon = R.color.color_on_header;
            name = R.color.color_on_header;
            time = R.color.color_on_header;
        } else {
            icon = R.color.color_secondary;
            name = R.color.color_text_secondary;
            time = R.color.color_text_primary;
        }
        cell.setBackgroundResource(background);
        cell.setAlpha(past ? PAST_ALPHA : 1f);
        ImageViewCompat.setImageTintList((ImageView) cell.getChildAt(0), ColorStateList.valueOf(color(icon)));
        ((TextView) cell.getChildAt(1)).setTextColor(color(name));
        ((TextView) cell.getChildAt(2)).setTextColor(color(time));
    }
    private int statusMessage(PrayerTimesViewModel.Status status) {
        switch (status) {
            case NO_CITY:
                return R.string.prayer_status_no_city;
            case UPDATING:
                return R.string.prayer_status_updating;
            default:
                return R.string.prayer_status_outdated_offline;
        }
    }

    private int color(@ColorRes int res) {
        return ContextCompat.getColor(context, res);
    }
}
