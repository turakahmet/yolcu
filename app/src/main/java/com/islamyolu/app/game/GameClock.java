package com.islamyolu.app.game;

import androidx.annotation.NonNull;

import java.util.Locale;

/** Kalan sürenin ekrandaki biçimi: 215 saniye yerine 3:35. */
final class GameClock {

    private GameClock() {
    }

    @NonNull
    static String format(int seconds) {
        int safe = Math.max(0, seconds);
        return String.format(Locale.getDefault(), "%d:%02d", safe / 60, safe % 60);
    }
}
