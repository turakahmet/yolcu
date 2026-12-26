package com.islamyolu.app.Service;

import com.islamyolu.app.sound.AppSound;
import com.islamyolu.app.sound.SoundManager;

import android.app.Activity;
import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.gms.tasks.Task;
import com.google.android.play.core.review.ReviewException;
import com.google.android.play.core.review.ReviewInfo;
import com.google.android.play.core.review.ReviewManager;
import com.google.android.play.core.review.ReviewManagerFactory;
import com.islamyolu.app.Rozet.BadgeCelebration;
import com.islamyolu.app.Rozet.BadgeGroup;
import com.islamyolu.app.Rozet.BadgeShelf;
import com.islamyolu.app.Rozet.BadgeType;
import com.islamyolu.app.home.ContestGame;
import com.islamyolu.app.preferences.AppPreferences;
import com.islamyolu.app.preferences.BadgePreferences;
import com.islamyolu.app.preferences.GamePreferences;


/** Rozet kazandırma ve sorgulama; kazanılanlar BadgePreferences'ta tutulur. */
public class BadgeService {

    private final Context context;
    private final BadgePreferences badgePrefs;
    private final GamePreferences gamePrefs;

    public BadgeService(@NonNull Context context) {
        this.context = context.getApplicationContext();
        badgePrefs = AppPreferences.from(context).badges();
        gamePrefs = AppPreferences.from(context).game();
    }

    /** Toplam rozet sayısı */
    public static int total() {
        return BadgeType.values().length;
    }

    public boolean isEarned(@NonNull BadgeType badge) {
        return badgePrefs.isEarned(badge.name());
    }

    public int earnedCount() {
        int count = 0;
        for (BadgeType badge : BadgeType.values()) {
            count += isEarned(badge) ? 1 : 0;
        }
        return count;
    }

    /** Yarışmaya katılım sayısı */
    public int joins(@NonNull BadgeGroup group) {
        return gamePrefs.getJoinCount(ContestGame.of(group).countKey);
    }

    /** Sıradaki hedef; bütün rozetler kazanıldıysa null. */
    @Nullable
    public BadgeType nearest() {
        return BadgeShelf.nearest(this::isEarned, this::joins);
    }

    /** Rozeti ilk kez kazandırır ve kullanıcıya gösterir; daha önce kazanıldıysa bir şey yapmaz. */
    public void enableBadge(@NonNull BadgeType badge) {
        if (isEarned(badge)) {
            return;
        }
        badgePrefs.setEarned(badge.name());
        SoundManager.from(context).play(AppSound.BADGE);
        BadgeCelebration.from(context).show(badge);
    }
    public void showInAppReview(Activity activity) {
        // ReviewManager oluştur
        ReviewManager manager = ReviewManagerFactory.create(activity);

        // İnceleme bilgilerini talep et
        Task<ReviewInfo> request = manager.requestReviewFlow();
        request.addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                // Başarılı bir şekilde ReviewInfo alındı
                ReviewInfo reviewInfo = task.getResult();

                // İnceleme akışını başlat
                Task<Void> flow = manager.launchReviewFlow(activity, reviewInfo);
                flow.addOnCompleteListener(flowTask -> {
                    // İnceleme akışı tamamlandı
                    // Kullanıcının puanlama yapıp yapmadığı bilgisi API tarafından sağlanmaz
                    Log.d("InAppReview", "İnceleme akışı tamamlandı");
                });
            } else {
                // Hata durumunda güvenli hata kontrolü
                Exception exception = task.getException();
                if (exception instanceof ReviewException) {
                    int reviewErrorCode = ((ReviewException) exception).getErrorCode();
                    Log.e("InAppReview", "İnceleme isteği başarısız oldu. Hata kodu: " + reviewErrorCode);
                } else {
                    Log.e("InAppReview", "Bilinmeyen hata: " + exception);
                }
            }
        });
    }

}


