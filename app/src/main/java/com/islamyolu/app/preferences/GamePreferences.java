package com.islamyolu.app.preferences;

import android.content.SharedPreferences;

import androidx.annotation.NonNull;

/**
 * Oyun verileri: altın miktarı ("GamePreferences") ve yarışma katılım sayaçları ("GameJoinPreferences").
 */
public final class GamePreferences {

    private static final String KEY_GOLD = "userGold";

    private final SharedPreferences gold;
    private final SharedPreferences joins;

    GamePreferences(@NonNull SharedPreferences gold, @NonNull SharedPreferences joins) {
        this.gold = gold;
        this.joins = joins;
    }

    /**
     * Eski sürümlerde SharedPreferences'ta tutulan altın; yalnızca Room'a tek seferlik geçişte okunur.
     * Puan artık {@link com.islamyolu.app.points.PointsService} üzerinden yönetilir.
     */
    public int getGold(int defaultValue) {
        return gold.getInt(KEY_GOLD, defaultValue);
    }

    /** Yarışmaya katılım sayısı. */
    public int getJoinCount(@NonNull String gameKey) {
        return joins.getInt(gameKey, 0);
    }

    /** Katılım sayısını bir artırır ve yeni değeri döndürür. */
    public int incrementJoinCount(@NonNull String gameKey) {
        int next = getJoinCount(gameKey) + 1;
        joins.edit().putInt(gameKey, next).apply();
        return next;
    }
}
