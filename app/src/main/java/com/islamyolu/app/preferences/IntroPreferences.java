package com.islamyolu.app.preferences;

import android.content.SharedPreferences;

import androidx.annotation.NonNull;

/** Tanıtım ekranı ve açılıştaki giriş önerisi ("IntroPrefs"). */
public final class IntroPreferences {

    private static final String KEY_COMPLETED = "isIntroCompleted";
    private static final String KEY_SIGN_IN_OFFERED = "isSignInOffered";

    private final SharedPreferences prefs;

    IntroPreferences(@NonNull SharedPreferences prefs) {
        this.prefs = prefs;
    }

    public boolean isCompleted() {
        return prefs.getBoolean(KEY_COMPLETED, false);
    }

    public void setCompleted() {
        prefs.edit().putBoolean(KEY_COMPLETED, true).apply();
    }

    /** Açılıştaki "Google ile giriş yap" önerisi cevaplandı mı (bir kez sorulur). */
    public boolean isSignInOffered() {
        return prefs.getBoolean(KEY_SIGN_IN_OFFERED, false);
    }

    public void setSignInOffered() {
        prefs.edit().putBoolean(KEY_SIGN_IN_OFFERED, true).apply();
    }
}
