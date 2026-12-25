package com.islamyolu.app.pusula;

/** Kullanıcıya söylenecek yön. Sınırlarda gidip gelmesin diye giriş ve çıkış eşikleri farklıdır. */
final class QiblaGuide {

    enum Turn {RIGHT, LEFT, ALIGNED}

    private static final double ALIGN_ENTER = 3;
    private static final double ALIGN_EXIT = 6;
    /** Kıble tam arkadayken sağ/sol sürekli değişmesin */
    private static final double BEHIND = 165;

    private Turn turn;

    /** @param delta kıbleye en kısa dönüş: artı sağa, eksi sola */
    Turn update(double delta) {
        double distance = Math.abs(delta);
        if (distance <= ALIGN_ENTER || (turn == Turn.ALIGNED && distance <= ALIGN_EXIT)) {
            turn = Turn.ALIGNED;
        } else if (turn == null || turn == Turn.ALIGNED || distance < BEHIND) {
            turn = delta > 0 ? Turn.RIGHT : Turn.LEFT;
        }
        return turn;
    }

    void reset() {
        turn = null;
    }
}
