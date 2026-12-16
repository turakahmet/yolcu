package com.islamyolu.app.weather;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.google.gson.annotations.SerializedName;
import com.islamyolu.app.R;

import java.util.List;

public class WeatherData {
    @SerializedName("latitude")
    private double latitude;

    @SerializedName("longitude")
    private double longitude;

    @SerializedName("timezone")
    private String timezone;

    /** Yeni API "current"; eski önbellekte "current_weather" */
    @SerializedName(value = "current", alternate = {"current_weather"})
    private CurrentWeather currentWeather;

    @SerializedName("daily")
    private DailyWeatherForecast daily;

    public static class CurrentWeather {
        @SerializedName(value = "temperature_2m", alternate = {"temperature"})
        private double temperature;

        @SerializedName(value = "weather_code", alternate = {"weathercode"})
        private int weatherCode;

        @SerializedName("is_day")
        private int isDay;

        /** Hissedilen sıcaklık (°C); eski önbellekte yok */
        @SerializedName("apparent_temperature")
        private Double apparentTemperature;

        /** Bağıl nem (%) */
        @SerializedName("relative_humidity_2m")
        private Integer humidity;

        /** Rüzgar hızı (km/sa, 10 m) */
        @SerializedName("wind_speed_10m")
        private Double windSpeed;

        public double getTemperature() {
            return temperature;
        }

        public int getWeatherCode() {
            return weatherCode;
        }

        public boolean isDay() {
            return isDay == 1;
        }

        @Nullable
        public Double getApparentTemperature() {
            return apparentTemperature;
        }

        @Nullable
        public Integer getHumidity() {
            return humidity;
        }

        @Nullable
        public Double getWindSpeed() {
            return windSpeed;
        }
    }

    // Günlük tahminler
    public static class DailyWeatherForecast {
        @SerializedName("time")
        private List<String> dates;

        @SerializedName(value = "weather_code", alternate = {"weathercode"})
        private List<Integer> weatherCodes;

        @SerializedName("temperature_2m_max")
        private List<Double> maxTemperatures;

        public List<String> getDates() {
            return dates;
        }

        public List<Integer> getWeatherCodes() {
            return weatherCodes;
        }

        public List<Double> getMaxTemperatures() {
            return maxTemperatures;
        }
    }

    public DailyWeatherForecast getDaily() {
        return daily;
    }

    public CurrentWeather getCurrentWeather() {
        return currentWeather;
    }

    /**
     * Hava durumunun açıklaması (string kaynağı; TR/EN strings.xml). Veri yoksa
     * {@code R.string.weather_desc_unknown}.
     */
    @StringRes
    public int getWeatherDescriptionRes() {
        Integer value = null;
        if (currentWeather != null) {
            value = currentWeather.getWeatherCode();
        } else if (daily != null && daily.getWeatherCodes() != null && !daily.getWeatherCodes().isEmpty()) {
            value = daily.getWeatherCodes().get(0);
        }
        if (value == null) {
            return R.string.weather_desc_unknown;
        }

        switch (value) {
            // Açık Hava (0)
            case 0:
                return R.string.weather_desc_clear;

            // Bulutlu Durumlar (1-3, 5, 19)
            case 1:
                return R.string.weather_desc_mostly_clear;
            case 2:
                return R.string.weather_desc_partly_cloudy;
            case 3:
            case 5:
            case 19:
                return R.string.weather_desc_cloudy;

            // Kum Fırtınası (8-9, 30-39)
            case 8:
            case 9:
            case 30:
            case 31:
            case 32:
            case 33:
            case 34:
            case 35:
            case 36:
            case 37:
            case 38:
            case 39:
                return R.string.weather_desc_sandstorm;

            // Sis (10-12, 28, 40-45)
            case 10:
            case 11:
            case 12:
            case 28:
            case 40:
            case 41:
            case 42:
            case 43:
            case 44:
            case 45:
                return R.string.weather_desc_fog;

            // Yoğun Sis (46-49)
            case 46:
            case 47:
            case 48:
            case 49:
                return R.string.weather_desc_dense_fog;

            // Çiseleme (20, 50, 52, 54, 56-60, 62, 64)
            case 20:
            case 50:
            case 52:
            case 54:
            case 56:
            case 57:
            case 58:
            case 59:
            case 60:
            case 62:
            case 64:
                return R.string.weather_desc_drizzle;

            // Yağmur (21, 51, 53, 55, 61, 63, 80, 91, 92)
            case 21:
            case 51:
            case 53:
            case 55:
            case 61:
            case 63:
            case 80:
            case 91:
            case 92:
                return R.string.weather_desc_rain;

            // Şiddetli Yağmur (25, 65, 81, 82)
            case 25:
            case 65:
            case 81:
            case 82:
                return R.string.weather_desc_heavy_rain;

            // Kar (22, 70-77, 85, 86)
            case 22:
            case 70:
            case 71:
            case 72:
            case 73:
            case 74:
            case 75:
            case 77:
            case 85:
            case 86:
                return R.string.weather_desc_snow;

            // Karışık Kar (23, 26, 27, 66-69, 83, 84, 87-90, 93, 94)
            case 23:
            case 26:
            case 27:
            case 66:
            case 67:
            case 68:
            case 69:
            case 83:
            case 84:
            case 87:
            case 88:
            case 89:
            case 90:
            case 93:
            case 94:
                return R.string.weather_desc_sleet;

            // Kar Kristalleri (24, 76, 78, 79)
            case 24:
            case 76:
            case 78:
            case 79:
                return R.string.weather_desc_snow_grains;

            // Fırtına (17, 18, 13, 29, 98, 99)
            case 13:
            case 17:
            case 18:
            case 29:
            case 98:
            case 99:
                return R.string.weather_desc_storm;

            // Şiddetli Fırtına (95-97)
            case 95:
            case 96:
            case 97:
                return R.string.weather_desc_thunderstorm;

            // Bilinmeyen Durumlar
            default:
                return R.string.weather_desc_unknown;
        }
    }
} 