package com.islamyolu.app.account;

/**
 * Puan hesaplarının saf (Android'e bağımlı olmayan) kuralları; birim testle doğrulanır.
 */
public final class PointsMath {

    /** Yeni misafirin ve ilk kez açılan hesabın başlangıç puanı. */
    public static final int DEFAULT_POINTS = 1000;

    private PointsMath() {
    }

    /**
     * Eski sürümden (SharedPreferences "userGold") geçişte misafirin başlangıç puanı.
     * Daha önce kaydedilmiş altın varsa korunur; yoksa varsayılan verilir.
     *
     * @param legacyGold eski kayıtlı altın; kayıt yoksa negatif bir değer
     */
    public static int initialGuestPoints(int legacyGold) {
        return legacyGold >= 0 ? legacyGold : DEFAULT_POINTS;
    }

    /** Puana değişiklik uygular; sonuç 0'ın altına inmez ve taşma olmaz. */
    public static int apply(int current, int delta) {
        long result = (long) current + delta;
        if (result < 0) {
            return 0;
        }
        return result > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) result;
    }
}
