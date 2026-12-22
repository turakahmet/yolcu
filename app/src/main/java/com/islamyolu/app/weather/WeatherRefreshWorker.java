package com.islamyolu.app.weather;

import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.work.Data;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.islamyolu.app.Utils.AppLogger;
import com.islamyolu.app.widget.PrayerTimesWidget;

/**
 * Hava durumunu arka planda yeniler (saat başı periyodik iş, şehir/konum değişiminde tek seferlik).
 * Konum yoksa (şehir seçilmemiş) hiçbir şey yapmaz. Veri {@link #KEY_MAX_AGE_MS}'den yeniyse
 * istek atılmaz; böylece uygulama açılışı ve periyodik iş aynı veriyi iki kez indirmez.
 * Yeni veri kaydedilince açık ana sayfa (tercih dinleyicisi) ve widget'lar kendini yeniler.
 */
public class WeatherRefreshWorker extends Worker {

    static final String KEY_MAX_AGE_MS = "max_age_ms";
    private static final String TAG = "WeatherRefresh";
    /** Geçici hatada en fazla bu kadar yeniden denenir; sonra bir sonraki saate bırakılır */
    private static final int MAX_ATTEMPTS = 3;

    public WeatherRefreshWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        WeatherService service = new WeatherService(context);
        WeatherLocation location = service.resolveLocation();
        if (location == null) {
            return Result.success(); // şehir seçilince yeniden tetiklenir
        }
        long maxAgeMs = getInputData().getLong(KEY_MAX_AGE_MS, WeatherService.MAX_AGE_BACKGROUND_MS);
        if (service.isFresh(location, maxAgeMs)) {
            return Result.success();
        }
        if (service.fetchAndStore(location)) {
            refreshWidgets(context);
            return Result.success();
        }
        if (getRunAttemptCount() + 1 < MAX_ATTEMPTS) {
            return Result.retry();
        }
        AppLogger.warn(TAG, "Hava durumu yenilenemedi; bir sonraki periyotta denenecek");
        return Result.failure();
    }

    @NonNull
    static Data input(long maxAgeMs) {
        return new Data.Builder().putLong(KEY_MAX_AGE_MS, maxAgeMs).build();
    }

    /** Widget'lar kayıtlı yeni veriyle yeniden çizilir (veri taze olduğundan yeni istek atılmaz). */
    private static void refreshWidgets(@NonNull Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        if (manager == null) {
            return;
        }
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, PrayerTimesWidget.class));
        if (ids == null || ids.length == 0) {
            return;
        }
        context.sendBroadcast(new Intent(context, PrayerTimesWidget.class)
                .setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids));
    }
}
