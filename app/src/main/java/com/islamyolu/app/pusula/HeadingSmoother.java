package com.islamyolu.app.pusula;

/**
 * Pusula yönünü akıcı izler: hedefe yaylı ve salınımsız yaklaşır, hep kısa yoldan döner.
 * Sonuç kare hızından bağımsızdır (60/120 Hz ekranlarda aynı hareket).
 */
final class HeadingSmoother {

    /** Yay hızı: büyüdükçe daha çabuk, küçüldükçe daha yumuşak. */
    private static final double SPEED = 10;
    private static final double SETTLED = 0.02;

    private double value;
    private double target;
    private double velocity;
    private boolean started;

    void setTarget(double degrees) {
        target = QiblaMath.normalize(degrees);
        if (!started) {
            started = true;
            value = target;
        }
    }

    boolean isStarted() {
        return started;
    }

    double get() {
        return value;
    }

    /** @return hedefe ulaşılmadıysa true (yeni kare gerekir) */
    boolean advance(double seconds) {
        double offset = -QiblaMath.shortestTurn(value, target);
        // Kritik sönümlü yayın kesin çözümü: uzun karelerde de taşmaz
        double pull = (velocity + SPEED * offset) * seconds;
        double decay = Math.exp(-SPEED * seconds);
        velocity = (velocity - SPEED * pull) * decay;
        offset = (offset + pull) * decay;
        boolean moving = Math.abs(offset) > SETTLED || Math.abs(velocity) > SETTLED;
        if (!moving) {
            velocity = 0;
            offset = 0;
        }
        value = QiblaMath.normalize(target + offset);
        return moving;
    }
}
