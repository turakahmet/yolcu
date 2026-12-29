package com.islamyolu.app.play;

import android.app.Activity;
import android.content.pm.PackageManager;
import android.util.Log;

import androidx.annotation.NonNull;

import com.google.android.play.core.review.ReviewManager;
import com.google.android.play.core.review.ReviewManagerFactory;
import com.islamyolu.app.preferences.AppPreferences;
import com.islamyolu.app.preferences.PlayPromptPreferences;

/**
 * Google Play'in uygulama içi puanlama penceresi. Pencerenin gerçekten görünüp görünmeyeceğine
 * Google karar verir (kullanıcı başına kota); puan verilip verilmediği bildirilmez.
 */
public final class ReviewPrompt {

    private static final String TAG = "ReviewPrompt";

    private ReviewPrompt() {
    }

    /** Uygulama birkaç kez açıldıysa ve yakında sorulmadıysa pencereyi ister ({@link PlayPromptPolicy}). */
    public static void showIfDue(@NonNull Activity activity) {
        PlayPromptPreferences prefs = AppPreferences.from(activity).playPrompts();
        long now = System.currentTimeMillis();
        long installedAt;
        try {
            installedAt = activity.getPackageManager()
                    .getPackageInfo(activity.getPackageName(), 0).firstInstallTime;
        } catch (PackageManager.NameNotFoundException e) {
            Log.w(TAG, "Kurulum zamanı okunamadı", e);
            return;
        }
        if (PlayPromptPolicy.shouldAskReview(prefs.getVisits(), installedAt, prefs.getLastReview(), now)) {
            request(activity, () -> prefs.setLastReview(now));
        }
    }

    /** @param onRequested istek Google'a iletilince çalışır (hata olursa çalışmaz) */
    private static void request(Activity activity, Runnable onRequested) {
        ReviewManager manager = ReviewManagerFactory.create(activity);
        manager.requestReviewFlow().addOnCompleteListener(request -> {
            if (!request.isSuccessful()) {
                Log.i(TAG, "Puanlama penceresi alınamadı", request.getException());
                return;
            }
            if (activity.isFinishing() || activity.isDestroyed()) {
                return;
            }
            onRequested.run();
            manager.launchReviewFlow(activity, request.getResult());
        });
    }
}
