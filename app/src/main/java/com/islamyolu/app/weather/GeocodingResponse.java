package com.islamyolu.app.weather;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.Collections;
import java.util.List;

/** Open-Meteo Geocoding cevabı (yalnızca kullanılan alanlar). */
public final class GeocodingResponse {

    @SerializedName("results")
    private List<Result> results;

    public List<Result> getResults() {
        return results != null ? results : Collections.emptyList();
    }

    public static final class Result {
        /** Dil parametresine göre yer adı (language=tr → "Münih") */
        @SerializedName("name")
        private String name;
        @SerializedName("latitude")
        private double latitude;
        @SerializedName("longitude")
        private double longitude;
        /** Dil parametresine göre ülke adı (language=tr → "Türkiye", "Almanya") */
        @SerializedName("country")
        private String country;
        /** Birinci idari bölüm (Türkiye'de il, Almanya'da eyalet) */
        @SerializedName("admin1")
        private String admin1;

        @Nullable
        public String getName() {
            return name;
        }

        public double getLatitude() {
            return latitude;
        }

        public double getLongitude() {
            return longitude;
        }

        @Nullable
        public String getCountry() {
            return country;
        }

        @Nullable
        public String getAdmin1() {
            return admin1;
        }
    }
}
