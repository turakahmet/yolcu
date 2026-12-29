package com.islamyolu.app.preferences;

import android.content.SharedPreferences;

import androidx.annotation.NonNull;

/** Google Play hatırlatmaları ("PlayPromptPrefs"): ziyaret sayısı, puanlama ve güncelleme zamanları. */
public final class PlayPromptPreferences {

    private static final String KEY_VISITS = "visits";
    private static final String KEY_LAST_VISIT = "last_visit";
    private static final String KEY_LAST_REVIEW = "last_review";
    private static final String KEY_SNOOZED_VERSION = "snoozed_version";
    private static final String KEY_SNOOZED_AT = "snoozed_at";

    private final SharedPreferences prefs;

    PlayPromptPreferences(@NonNull SharedPreferences prefs) {
        this.prefs = prefs;
    }

    public int getVisits() {
        return prefs.getInt(KEY_VISITS, 0);
    }

    /** Son sayılan ziyaret (epoch ms); yoksa 0. */
    public long getLastVisit() {
        return prefs.getLong(KEY_LAST_VISIT, 0);
    }

    public void addVisit(long epochMillis) {
        prefs.edit().putInt(KEY_VISITS, getVisits() + 1).putLong(KEY_LAST_VISIT, epochMillis).apply();
    }

    /** Puanlama penceresinin en son istendiği an (epoch ms); yoksa 0. */
    public long getLastReview() {
        return prefs.getLong(KEY_LAST_REVIEW, 0);
    }

    public void setLastReview(long epochMillis) {
        prefs.edit().putLong(KEY_LAST_REVIEW, epochMillis).apply();
    }

    /** "Daha sonra" denen güncellemenin sürüm kodu; yoksa 0. */
    public int getSnoozedVersion() {
        return prefs.getInt(KEY_SNOOZED_VERSION, 0);
    }

    public long getSnoozedAt() {
        return prefs.getLong(KEY_SNOOZED_AT, 0);
    }

    public void snoozeUpdate(int versionCode, long epochMillis) {
        prefs.edit().putInt(KEY_SNOOZED_VERSION, versionCode).putLong(KEY_SNOOZED_AT, epochMillis).apply();
    }
}
