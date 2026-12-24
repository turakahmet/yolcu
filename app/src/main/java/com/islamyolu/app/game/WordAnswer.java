package com.islamyolu.app.game;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Locale;

/**
 * Kelime oyununda yanıtın kutulara dağıtılan hali ve yazılanla karşılaştırılması. Türkçe harflerle
 * Latin karşılıkları (Ş/S, Ğ/G, İ/I) ve şapkalı harfler eşit sayılır; her klavyeyle yazılabilir.
 */
final class WordAnswer {

    private static final Locale TURKISH = Locale.forLanguageTag("tr-TR");

    private WordAnswer() {
    }

    @NonNull
    static String upper(@NonNull String text) {
        return text.toUpperCase(TURKISH);
    }

    /** Yanıtın büyük harfli kelimeleri; boşluklar kutu olmaz. */
    @NonNull
    static String[] words(@NonNull String answer) {
        return upper(answer.trim()).split("\\s+");
    }

    static boolean matches(@Nullable String typed, @Nullable String answer) {
        return typed != null && answer != null && normalize(typed).equals(normalize(answer));
    }

    private static String normalize(String text) {
        return upper(text)
                .replace("İ", "I").replace("Î", "I")
                .replace("Ş", "S")
                .replace("Ğ", "G")
                .replace("Ü", "U").replace("Û", "U")
                .replace("Ö", "O")
                .replace("Ç", "C")
                .replace("Â", "A");
    }
}
