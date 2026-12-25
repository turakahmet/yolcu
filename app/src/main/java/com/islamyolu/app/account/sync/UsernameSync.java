package com.islamyolu.app.account.sync;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Cihazdaki ad ile hesaptaki adın nasıl birleştirileceği. Hesaptaki ad esastır; yalnızca bu
 * cihazda düzenlenip henüz gönderilmemiş ad onun yerine geçer.
 * Android'e bağımlı değildir; birim testle doğrulanır.
 */
public enum UsernameSync {
    /** Hesaptaki ad cihaza alınır. */
    PULL,
    /** Cihazdaki ad hesaba yazılır. */
    PUSH,
    /** İkisi aynı ya da hiçbirinde ad yok. */
    NONE;

    /**
     * @param localName    cihazdaki ad; girilmemişse null
     * @param localPending ad bu cihazda düzenlendi ve henüz gönderilmedi mi
     * @param cloudName    hesaptaki ad; girilmemişse (yalnızca varsayılan ad varsa) null
     */
    @NonNull
    public static UsernameSync decide(@Nullable String localName, boolean localPending,
                                      @Nullable String cloudName) {
        if (localName == null) {
            // Yeni cihaz: boş ad, hesaptaki adın üzerine yazılmaz
            return cloudName == null ? NONE : PULL;
        }
        if (cloudName == null) {
            return PUSH;
        }
        if (localName.equals(cloudName)) {
            return NONE;
        }
        return localPending ? PUSH : PULL;
    }
}
