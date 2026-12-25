package com.islamyolu.app.pusula;

/** Kıble ve yön hesapları (saf Java; açılar derece, 0 = kuzey, saat yönünde artar). */
final class QiblaMath {

    private static final double KAABA_LAT = 21.4225;
    private static final double KAABA_LON = 39.8262;
    private static final double EARTH_RADIUS_KM = 6371.0;

    /** Ekranın doğal yönüne göre dönüşü; Surface.ROTATION_* ile aynı değerler. */
    private static final int ROTATION_90 = 1;
    private static final int ROTATION_180 = 2;
    private static final int ROTATION_270 = 3;

    private QiblaMath() {
    }

    /** Verilen noktadan Kâbe'ye, gerçek kuzeye göre yön (büyük daire başlangıç açısı). */
    static double bearing(double latitude, double longitude) {
        double deltaLon = Math.toRadians(KAABA_LON - longitude);
        double from = Math.toRadians(latitude);
        double to = Math.toRadians(KAABA_LAT);
        double y = Math.sin(deltaLon) * Math.cos(to);
        double x = Math.cos(from) * Math.sin(to) - Math.sin(from) * Math.cos(to) * Math.cos(deltaLon);
        return normalize(Math.toDegrees(Math.atan2(y, x)));
    }

    static double distanceKm(double latitude, double longitude) {
        double dLat = Math.toRadians(KAABA_LAT - latitude);
        double dLon = Math.toRadians(KAABA_LON - longitude);
        double a = Math.pow(Math.sin(dLat / 2), 2) + Math.cos(Math.toRadians(latitude))
                * Math.cos(Math.toRadians(KAABA_LAT)) * Math.pow(Math.sin(dLon / 2), 2);
        return 2 * EARTH_RADIUS_KM * Math.asin(Math.min(1, Math.sqrt(a)));
    }

    /** 0 (dahil) ile 360 arası. */
    static double normalize(double degrees) {
        double result = degrees % 360;
        return result < 0 ? result + 360 : result;
    }

    /** İki yön arasındaki en kısa dönüş: artı sağa, eksi sola (-180, 180]. */
    static double shortestTurn(double from, double to) {
        double delta = normalize(to - from);
        return delta > 180 ? delta - 360 : delta;
    }

    /**
     * Ekranın üst kenarının baktığı yön (manyetik kuzeye göre). Telefon yatık tutulunca üst kenar,
     * dik tutulunca arka yüz esas alınır; ikisinin toplamı arada sıçrama yapmadan geçiş sağlar.
     *
     * @param r        SensorManager dönüş matrisi (3x3, cihazdan dünyaya: doğu, kuzey, yukarı)
     * @param rotation ekran yönü (Surface.ROTATION_*)
     */
    static double heading(float[] r, int rotation) {
        double upEast;
        double upNorth;
        switch (rotation) {
            case ROTATION_90:
                upEast = r[0];
                upNorth = r[3];
                break;
            case ROTATION_180:
                upEast = -r[1];
                upNorth = -r[4];
                break;
            case ROTATION_270:
                upEast = -r[0];
                upNorth = -r[3];
                break;
            default:
                upEast = r[1];
                upNorth = r[4];
                break;
        }
        return normalize(Math.toDegrees(Math.atan2(upEast - r[2], upNorth - r[5])));
    }
}
