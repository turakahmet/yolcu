package com.islamyolu.app.Service;

import com.islamyolu.app.sound.AppSound;
import com.islamyolu.app.sound.SoundManager;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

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
}
