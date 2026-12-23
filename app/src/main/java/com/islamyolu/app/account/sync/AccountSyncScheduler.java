package com.islamyolu.app.account.sync;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.BackoffPolicy;
import androidx.work.Constraints;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import java.util.concurrent.TimeUnit;

/**
 * Puan eşitleme işinin zamanlanması. Tek bir benzersiz iş kullanılır; internet yokken bekler,
 * gelince çalışır. Oyunda art arda puan değişse de istekler birleşir (her değişiklik ayrı
 * istek atmaz; ücretsiz Firestore kotası korunur).
 */
public final class AccountSyncScheduler {

    static final String WORK_NAME = "AccountPointsSync";
    /** Oyun sırasındaki ardışık değişiklikler tek eşitlemede toplansın diye kısa bekleme. */
    private static final long PUSH_DELAY_SECONDS = 30;

    private AccountSyncScheduler() {
    }

    /** Açılışta: hesaplıysa başka cihazdaki değişiklikleri almak için bir kez eşitler. */
    public static void onAppStart(@NonNull Context context) {
        enqueue(context, 0, ExistingWorkPolicy.KEEP);
    }

    /** Puan değişti: kısa bir beklemeyle eşitler; bekleyen iş varsa yenisi eklenmez. */
    public static void requestPush(@NonNull Context context) {
        enqueue(context, PUSH_DELAY_SECONDS, ExistingWorkPolicy.KEEP);
    }

    /** Hemen eşitle (giriş sonrası, "Şimdi eşitle"). Bekleyen gecikmeli işin yerini alır. */
    public static void requestSync(@NonNull Context context) {
        enqueue(context, 0, ExistingWorkPolicy.REPLACE);
    }

    /** Çıkışta ve hesap silinirken bekleyen eşitleme iptal edilir. */
    public static void cancel(@NonNull Context context) {
        WorkManager.getInstance(context.getApplicationContext()).cancelUniqueWork(WORK_NAME);
    }

    private static void enqueue(@NonNull Context context, long delaySeconds,
                                @NonNull ExistingWorkPolicy policy) {
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(AccountSyncWorker.class)
                .setConstraints(new Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build())
                .setInitialDelay(delaySeconds, TimeUnit.SECONDS)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
                .build();
        WorkManager.getInstance(context.getApplicationContext())
                .enqueueUniqueWork(WORK_NAME, policy, request);
    }
}
