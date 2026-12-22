package com.islamyolu.app.weather;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.BackoffPolicy;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.util.concurrent.TimeUnit;

/**
 * Hava durumu güncellemelerinin WorkManager planlaması (tek giriş noktası).
 * <ul>
 *   <li>Saat başı periyodik iş: internet varken hava kartı ve widget güncel kalır.</li>
 *   <li>Şehir seçilince / konum ilk alınınca tek seferlik iş: hava hemen gelir.</li>
 * </ul>
 * İş adları namaz vakti işleriyle çakışmaz.
 */
public final class WeatherUpdateScheduler {

    private static final String PERIODIC_WORK = "WeatherRefreshHourly";
    private static final String ONE_TIME_WORK = "WeatherRefreshOnce";
    private static final long BACKOFF_MINUTES = 5;

    private WeatherUpdateScheduler() {
    }

    /** Uygulama açılışında: saatlik iş kurulur (varsa korunur, sayaç sıfırlanmaz). */
    public static void onAppStart(@NonNull Context context) {
        WorkManager.getInstance(context.getApplicationContext())
                .enqueueUniquePeriodicWork(PERIODIC_WORK, ExistingPeriodicWorkPolicy.KEEP, periodicRequest());
    }

    /**
     * Namaz vakti şehri / hava konumu değişti. Önbellek konuma bağlı olduğundan yeni konumun kaydı
     * yoktur ve hemen indirilir; aynı şehir yeniden seçildiyse 1 saat dolmadan istek atılmaz.
     */
    public static void onCityChanged(@NonNull Context context) {
        // Bekleyen eski konum işi yeni konumla değiştirilir
        enqueueOnce(context, WeatherService.UPDATE_INTERVAL_MS, ExistingWorkPolicy.REPLACE);
    }

    /**
     * Uygulama açılışı / ana sayfaya dönüş: son güncellemeden 1 saat geçtiyse yenilenir. Sırada
     * bekleyen veya çalışan iş varsa yenisi eklenmez (aynı anda iki istek gitmez).
     */
    public static void refreshIfStale(@NonNull Context context) {
        enqueueOnce(context, WeatherService.UPDATE_INTERVAL_MS, ExistingWorkPolicy.KEEP);
    }

    /**
     * Konumu bilinen çağıranlar (ana sayfa, widget) için: veri tazeyse iş hiç kurulmaz. Widget
     * dakikada bir çizildiğinden her çizimde iş açılıp uygulama boşuna uyandırılmaz.
     */
    public static void refreshIfStale(@NonNull Context context, @NonNull WeatherLocation location) {
        if (!new WeatherService(context.getApplicationContext()).isFresh(location, WeatherService.UPDATE_INTERVAL_MS)) {
            refreshIfStale(context);
        }
    }

    /**
     * Cihaz konumu alındı (ilk kurulum dahil): veri yoksa veya 1 saatten eskiyse hemen indirilir;
     * değilse istek atılmaz.
     */
    public static void onLocationAvailable(@NonNull Context context) {
        refreshIfStale(context);
    }

    private static void enqueueOnce(@NonNull Context context, long maxAgeMs, @NonNull ExistingWorkPolicy policy) {
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(WeatherRefreshWorker.class)
                .setConstraints(networkConstraint())
                .setInputData(WeatherRefreshWorker.input(maxAgeMs))
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_MINUTES, TimeUnit.MINUTES)
                .build();
        WorkManager workManager = WorkManager.getInstance(context.getApplicationContext());
        workManager.enqueueUniqueWork(ONE_TIME_WORK, policy, request);
        workManager.enqueueUniquePeriodicWork(PERIODIC_WORK, ExistingPeriodicWorkPolicy.KEEP, periodicRequest());
    }

    private static PeriodicWorkRequest periodicRequest() {
        return new PeriodicWorkRequest.Builder(WeatherRefreshWorker.class, 1, TimeUnit.HOURS)
                .setConstraints(networkConstraint())
                .setInputData(WeatherRefreshWorker.input(WeatherService.MAX_AGE_BACKGROUND_MS))
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_MINUTES, TimeUnit.MINUTES)
                .build();
    }

    private static Constraints networkConstraint() {
        return new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();
    }
}
