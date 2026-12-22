package com.islamyolu.app.preferences;

import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.islamyolu.app.weather.WeatherLocation;

/** Hava durumu önbelleği ("WeatherPrefs"). */
public final class WeatherPreferences {

    private static final String KEY_LAST_UPDATE = "last_update";
    private static final String KEY_DATA = "weather_data";
    private static final String KEY_LOCATION = "weather_location";
    private static final String KEY_PLACE_LAT = "weather_place_lat";
    private static final String KEY_PLACE_LON = "weather_place_lon";
    private static final String KEY_PLACE_CITY_ID = "weather_place_city_id";

    private final SharedPreferences prefs;

    WeatherPreferences(@NonNull SharedPreferences prefs) {
        this.prefs = prefs;
    }

    /** Son başarılı güncelleme (epoch ms); hiç yoksa 0. */
    public long getLastUpdate() {
        return prefs.getLong(KEY_LAST_UPDATE, 0);
    }

    public void setLastUpdate(long epochMillis) {
        prefs.edit().putLong(KEY_LAST_UPDATE, epochMillis).apply();
    }

    /** Bir sonraki istekte önbellek yerine sunucudan yenilenmesini sağlar. */
    public void invalidate() {
        setLastUpdate(0);
    }

    /** Kayıtlı hava durumu JSON'u; yoksa null. */
    @Nullable
    public String getDataJson() {
        return prefs.getString(KEY_DATA, null);
    }

    public void setDataJson(@NonNull String json) {
        prefs.edit().putString(KEY_DATA, json).apply();
    }

    /** Kayıtlı verinin konumu ("enlem,boylam"); eski kayıtlarda yok (null). */
    @Nullable
    public String getLocationKey() {
        return prefs.getString(KEY_LOCATION, null);
    }

    /** Veri, zaman ve konum birlikte yazılır: yarım kalmış önbellek oluşmaz. */
    public void save(@NonNull String json, long epochMillis, @NonNull String locationKey) {
        prefs.edit()
                .putString(KEY_DATA, json)
                .putLong(KEY_LAST_UPDATE, epochMillis)
                .putString(KEY_LOCATION, locationKey)
                .apply();
    }

    // --- Hava durumunun istendiği nokta (koordinat; seçili namaz vakti şehrine bağlı) ---

    /** Kayıtlı hava konumu; yoksa null. */
    @Nullable
    public WeatherLocation getPlace() {
        if (!prefs.contains(KEY_PLACE_LAT) || !prefs.contains(KEY_PLACE_LON)) {
            return null;
        }
        double lat = Double.longBitsToDouble(prefs.getLong(KEY_PLACE_LAT, 0));
        double lon = Double.longBitsToDouble(prefs.getLong(KEY_PLACE_LON, 0));
        if (!WeatherLocation.isValid(lat, lon)) {
            return null;
        }
        return new WeatherLocation(lat, lon, prefs.getInt(KEY_PLACE_CITY_ID, WeatherLocation.NO_CITY));
    }

    /** Yeni konum kaydedilir; eski konumun verisi sonraki istekte sunucudan yenilenir. */
    public void savePlace(@NonNull WeatherLocation place) {
        prefs.edit()
                .putLong(KEY_PLACE_LAT, Double.doubleToRawLongBits(place.getLatitude()))
                .putLong(KEY_PLACE_LON, Double.doubleToRawLongBits(place.getLongitude()))
                .putInt(KEY_PLACE_CITY_ID, place.getCityId())
                .apply();
    }

    /** Ekranlar yeni veri yazıldığında kendini yenilesin diye (ör. saatlik arka plan güncellemesi). */
    public void registerListener(@NonNull SharedPreferences.OnSharedPreferenceChangeListener listener) {
        prefs.registerOnSharedPreferenceChangeListener(listener);
    }

    public void unregisterListener(@NonNull SharedPreferences.OnSharedPreferenceChangeListener listener) {
        prefs.unregisterOnSharedPreferenceChangeListener(listener);
    }

    /** Değişen anahtar hava verisinin kendisi mi */
    public static boolean isDataKey(@Nullable String key) {
        return KEY_DATA.equals(key);
    }
}
