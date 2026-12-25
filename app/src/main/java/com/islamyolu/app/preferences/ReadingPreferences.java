package com.islamyolu.app.preferences;

import android.content.SharedPreferences;

import androidx.annotation.NonNull;

/** Okuma ekranları ("ReadingPrefs"): yazı boyutu ve içerik denetim zamanı. */
public final class ReadingPreferences {

    private static final String KEY_TEXT_PERCENT = "text_percent";
    private static final String KEY_LAST_CONTENT_CHECK = "ibadet_last_check";

    private final SharedPreferences prefs;

    ReadingPreferences(@NonNull SharedPreferences prefs) {
        this.prefs = prefs;
    }

    /** Okuma yazı boyutu, yüzde (100 = normal). */
    public int getTextPercent() {
        return prefs.getInt(KEY_TEXT_PERCENT, 100);
    }

    public void setTextPercent(int percent) {
        prefs.edit().putInt(KEY_TEXT_PERCENT, percent).apply();
    }

    /** İbadet yazılarının güncellemesine en son bakılan an (epoch ms); hiç bakılmadıysa 0. */
    public long getLastContentCheck() {
        return prefs.getLong(KEY_LAST_CONTENT_CHECK, 0);
    }

    public void setLastContentCheck(long epochMillis) {
        prefs.edit().putLong(KEY_LAST_CONTENT_CHECK, epochMillis).apply();
    }
}
