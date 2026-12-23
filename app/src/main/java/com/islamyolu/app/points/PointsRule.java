package com.islamyolu.app.points;

/**
 * Puanı artıran ve azaltan bütün durumların tek listesi. Miktarlar yalnızca burada tanımlanır;
 * oyun ekranları sabit sayı tutmaz, kuralı adıyla kullanır.
 * <p>
 * Saf Java'dır (Android'e bağımlı değildir); birim testle doğrulanır.
 */
public enum PointsRule {

    // --- Kazanımlar ---
    /** Bilgi yarışması: kolay soruya doğru cevap. */
    QUIZ_CORRECT_EASY(Kind.EARN, 80),
    /** Bilgi yarışması: orta soruya doğru cevap. */
    QUIZ_CORRECT_MEDIUM(Kind.EARN, 100),
    /** Bilgi yarışması: zor soruya doğru cevap. */
    QUIZ_CORRECT_HARD(Kind.EARN, 150),
    /** Esma eşleştirme: doğru eşleşme. */
    MATCH_CORRECT(Kind.EARN, 50),
    /** Kelime oyunu: doğru cevapta kendi bulunan her harf için. */
    WORD_CORRECT_PER_LETTER(Kind.EARN, 30),

    // --- Harcamalar ---
    /** Bilgi yarışması: %50 jokeri. */
    QUIZ_JOKER_FIFTY(Kind.SPEND, 120),
    /** Bilgi yarışması: ipucu jokeri. */
    QUIZ_JOKER_HINT(Kind.SPEND, 180),
    /** Bilgi yarışması: çift cevap jokeri. */
    QUIZ_JOKER_DOUBLE(Kind.SPEND, 200),
    /** Bilgi yarışması: yanlış cevaptan sonra devam; her kullanımda çarpan bir artar. */
    QUIZ_CONTINUE_AFTER_WRONG(Kind.SPEND, 1000),
    /** Esma eşleştirme: yanlış eşleşme cezası (bakiye yetmezse düşülmez). */
    MATCH_WRONG(Kind.SPEND, 20),
    /** Kelime oyunu: harf jokeri. */
    WORD_JOKER_LETTER(Kind.SPEND, 100);

    /** Kuralın puanı artırıp artırmadığı. */
    public enum Kind {
        EARN,
        SPEND
    }

    private final Kind kind;
    private final int baseAmount;

    PointsRule(Kind kind, int baseAmount) {
        this.kind = kind;
        this.baseAmount = baseAmount;
    }

    public Kind getKind() {
        return kind;
    }

    /** Tek seferlik miktar. */
    public int amount() {
        return baseAmount;
    }

    /**
     * Çarpanlı miktar (ör. kelime oyununda harf sayısı, devam hakkında kullanım sırası).
     * Taşma olmaz; sonuç {@link Integer#MAX_VALUE} ile sınırlanır.
     *
     * @param multiplier 0 veya pozitif çarpan
     */
    public int amount(int multiplier) {
        if (multiplier < 0) {
            throw new IllegalArgumentException("Çarpan negatif olamaz: " + multiplier);
        }
        long result = (long) baseAmount * multiplier;
        return result > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) result;
    }

    /**
     * Soru zorluğuna göre doğru cevap kuralı (1 kolay, 2 orta, 3 zor).
     *
     * @return bilinmeyen zorlukta null (puan verilmez)
     */
    public static PointsRule quizCorrect(int difficulty) {
        switch (difficulty) {
            case 1:
                return QUIZ_CORRECT_EASY;
            case 2:
                return QUIZ_CORRECT_MEDIUM;
            case 3:
                return QUIZ_CORRECT_HARD;
            default:
                return null;
        }
    }
}
