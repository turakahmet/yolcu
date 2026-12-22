package com.islamyolu.app.weather;

import androidx.annotation.NonNull;

import java.util.Locale;

/**
 * Hava durumunun istendiği nokta. {@code cityId} hangi namaz vakti şehri için çözümlendiğini
 * gösterir: şehir değişince konum yeniden çözümlenir. Şehirden bağımsız (yalnızca cihaz konumu)
 * kayıtta {@link #NO_CITY}.
 */
public final class WeatherLocation {

    public static final int NO_CITY = -1;

    private final double latitude;
    private final double longitude;
    private final int cityId;

    public WeatherLocation(double latitude, double longitude, int cityId) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.cityId = cityId;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public int getCityId() {
        return cityId;
    }

    /** Önbellek anahtarı: ~1 km hassasiyet yeterli (aynı şehirde küçük kaymalar yeni istek açmasın) */
    @NonNull
    public String cacheKey() {
        return String.format(Locale.ROOT, "%.2f,%.2f", latitude, longitude);
    }

    /** Geçerli bir koordinat mı (0,0 veya NaN kayıtları elenir) */
    public static boolean isValid(double latitude, double longitude) {
        return !Double.isNaN(latitude) && !Double.isNaN(longitude)
                && latitude >= -90 && latitude <= 90 && longitude >= -180 && longitude <= 180
                && !(latitude == 0 && longitude == 0);
    }
}
