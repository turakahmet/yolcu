package com.islamyolu.app.play;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Lifecycle;

import com.google.android.play.core.appupdate.AppUpdateInfo;
import com.google.android.play.core.appupdate.AppUpdateManagerFactory;
import com.google.android.play.core.install.model.UpdateAvailability;
import com.islamyolu.app.preferences.AppPreferences;
import com.islamyolu.app.preferences.PlayPromptPreferences;

/**
 * Uygulamaya girince Google Play hatırlatmaları: yeni sürüm varsa güncelleme penceresi, yoksa
 * birkaç ziyaretten sonra puanlama. Aynı girişte ikisi birden gösterilmez. Google Play'den
 * kurulmamış kopyada (ör. deneme sürümü) ikisi de görünmez.
 */
public final class PlayPrompts {

    private PlayPrompts() {
    }

    /** Açılış adımları bitince çağrılır. */
    public static void onAppOpened(@NonNull AppCompatActivity activity) {
        PlayPromptPreferences prefs = AppPreferences.from(activity).playPrompts();
        long now = System.currentTimeMillis();
        if (PlayPromptPolicy.isNewVisit(prefs.getLastVisit(), now)) {
            prefs.addVisit(now);
        }
        AppUpdateManagerFactory.create(activity).getAppUpdateInfo().addOnCompleteListener(task -> {
            if (!activity.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.STARTED)) {
                return;
            }
            AppUpdateInfo info = task.isSuccessful() ? task.getResult() : null;
            if (info != null && info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE) {
                offerUpdate(activity, prefs, info.availableVersionCode(), now);
            } else {
                ReviewPrompt.showIfDue(activity);
            }
        });
    }

    private static void offerUpdate(AppCompatActivity activity, PlayPromptPreferences prefs,
                                    int version, long now) {
        if (PlayPromptPolicy.shouldShowUpdate(version, prefs.getSnoozedVersion(), prefs.getSnoozedAt(), now)) {
            UpdateDialogFragment.show(activity.getSupportFragmentManager(), version);
        }
    }
}
