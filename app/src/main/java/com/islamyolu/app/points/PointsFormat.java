package com.islamyolu.app.points;

import androidx.annotation.NonNull;

import java.util.Locale;

/** Puanın bütün ekranlarda aynı biçimde (binlik ayraçlı) gösterilmesi. */
public final class PointsFormat {

    private PointsFormat() {
    }

    /** Ör. Türkçede 12.450, İngilizcede 12,450. */
    @NonNull
    public static String format(int points) {
        return String.format(Locale.getDefault(), "%,d", points);
    }

    /** Kazanım etiketi, ör. +1.250 */
    @NonNull
    public static String signedGain(int points) {
        return "+" + format(points);
    }

    /** Harcama etiketi, ör. -120 */
    @NonNull
    public static String signedLoss(int points) {
        return "-" + format(points);
    }
}
