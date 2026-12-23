package com.islamyolu.app.account.sync;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Objects;

/**
 * Cihazdaki puan ile buluttaki puanın nasıl birleştirileceği: "en son güncellenen kazanır".
 * Android'e bağımlı değildir; birim testle doğrulanır.
 */
public enum SyncDecision {
    /** Bulut daha yeni: cihazdaki puan buluttakiyle değiştirilir. */
    PULL,
    /** Cihaz daha yeni ya da yalnızca kullanıcı adı değişti: bulut güncellenir. */
    PUSH,
    /** İkisi aynı: yapılacak bir şey yok. */
    NONE;

    /**
     * @param localPending    cihazda buluta gönderilmemiş puan değişikliği var mı
     * @param localUpdatedAt  cihazdaki puanın son değiştiği an (epoch ms)
     * @param cloudUpdatedAt  buluttaki puanın son değiştiği an (epoch ms)
     * @param localUsername   cihazdaki kullanıcı adı (buluta gidecek biçimde)
     * @param cloudUsername   buluttaki kullanıcı adı
     */
    @NonNull
    public static SyncDecision decide(boolean localPending, int localPoints, long localUpdatedAt,
                                      int cloudPoints, long cloudUpdatedAt,
                                      @NonNull String localUsername, @Nullable String cloudUsername) {
        if (cloudUpdatedAt > localUpdatedAt) {
            // Başka cihazda daha sonra oynanmış; o puan geçerli
            return PULL;
        }
        if (localPending || localPoints != cloudPoints) {
            return PUSH;
        }
        return Objects.equals(localUsername, cloudUsername) ? NONE : PUSH;
    }
}
