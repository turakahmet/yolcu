package com.islamyolu.app.main;

import androidx.annotation.NonNull;

/**
 * Hadis metnini gösterim için ikiye ayırır: giriş ("Resûlullah (sav) şöyle buyurmuştur:") ve hadisin
 * kendisi (açılan tırnaktan sonrası). Metin değiştirilmez; giriş açıkça ":" ile bitip tırnakla devam
 * etmiyorsa metin tek parça kalır. Saf Java.
 */
final class HadithText {

    private static final char OPENING_QUOTE = '“';

    /** Giriş; ayrılamadıysa boş */
    @NonNull
    final String intro;
    @NonNull
    final String body;

    private HadithText(@NonNull String intro, @NonNull String body) {
        this.intro = intro;
        this.body = body;
    }

    @NonNull
    static HadithText of(@NonNull String text) {
        int quote = text.indexOf(OPENING_QUOTE);
        if (quote > 0) {
            String intro = text.substring(0, quote).trim();
            if (intro.endsWith(":")) {
                return new HadithText(intro, text.substring(quote));
            }
        }
        return new HadithText("", text);
    }
}
