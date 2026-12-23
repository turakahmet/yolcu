package com.islamyolu.app.account.cloud;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Buluta yazılacak kullanıcı adının biçimi. Firestore kuralı 1–50 karakter ister; uygulamadaki
 * ad düzenleme penceresi de en çok 50 karakter kabul eder. Android'e bağımlı değildir.
 */
public final class UsernamePolicy {

    public static final int MAX_LENGTH = 50;

    private UsernamePolicy() {
    }

    /** Boşlukları kırpar, kontrol karakterlerini atar ve 50 karaktere kısaltır; boşsa yedeği döner. */
    @NonNull
    public static String sanitize(@Nullable String username, @NonNull String fallback) {
        String cleaned = clean(username);
        if (cleaned.isEmpty()) {
            cleaned = clean(fallback);
        }
        if (cleaned.length() > MAX_LENGTH) {
            int end = MAX_LENGTH;
            // Vekil çifti (emoji vb.) ortadan bölünmesin
            if (Character.isHighSurrogate(cleaned.charAt(end - 1))) {
                end--;
            }
            cleaned = cleaned.substring(0, end).trim();
        }
        return cleaned;
    }

    @NonNull
    private static String clean(@Nullable String value) {
        if (value == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            sb.append(Character.isISOControl(c) ? ' ' : c);
        }
        return sb.toString().trim();
    }
}
