package com.islamyolu.app.weather;

import android.content.Context;
import android.location.Address;
import android.location.Geocoder;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import com.islamyolu.app.Service.WeatherApiService;
import com.islamyolu.app.Utils.AppLogger;
import com.islamyolu.app.VakitApi.City;
import com.islamyolu.app.prayertimes.PlaceNameNormalizer;
import com.islamyolu.app.prayertimes.PrayerCitySelection;
import com.islamyolu.app.preferences.AppPreferences;
import com.islamyolu.app.preferences.LocationPreferences;
import com.islamyolu.app.preferences.WeatherPreferences;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

import retrofit2.Response;

/**
 * Hava durumunun hangi koordinat için isteneceğini belirleyen tek yer.
 * <p>
 * Öncelik: seçili namaz vakti şehri (ana sayfadaki hava kartı bu şehrin adını gösterir) →
 * son bilinen cihaz konumu → eski sürümün il adı. Şehrin koordinatı bir kez çözümlenip saklanır;
 * şehir değişince yeniden çözümlenir. Çözümleme sırası: konumdan seçildiyse cihaz konumu,
 * cihazın Geocoder'ı, Open-Meteo Geocoding (Geocoder'ı olmayan cihazlar), Türkiye'de il merkezi.
 * Ağ/Geocoder kullandığı için ana thread'de çağrılmaz. Koordinat ve adres loglanmaz (kişisel veri).
 */
public final class WeatherLocationResolver {

    private static final String TAG = "WeatherLocation";
    private static final Locale TURKISH = Locale.forLanguageTag("tr");
    private static final int TURKEY_COUNTRY_ID = 2;
    private static final int GEOCODE_RESULTS = 10;

    private final Context context;
    private final WeatherApiService api;

    public WeatherLocationResolver(@NonNull Context context, @NonNull WeatherApiService api) {
        this.context = context.getApplicationContext();
        this.api = api;
    }

    /** Hava durumu için kullanılacak konum; hiçbir kaynak yoksa null (kullanıcı henüz şehir seçmedi). */
    @WorkerThread
    @Nullable
    public WeatherLocation resolve() {
        AppPreferences preferences = AppPreferences.from(context);
        LocationPreferences locationPrefs = preferences.location();
        WeatherPreferences weatherPrefs = preferences.weather();
        WeatherLocation stored = weatherPrefs.getPlace();
        PrayerCitySelection selection = locationPrefs.getPrayerCitySelection();

        if (selection != null) {
            if (stored != null && stored.getCityId() == selection.getCityId()) {
                return stored;
            }
            WeatherLocation resolved = geocode(selection);
            if (resolved != null) {
                weatherPrefs.savePlace(resolved);
                return resolved;
            }
            AppLogger.warn(TAG, "Seçili şehrin koordinatı bulunamadı; yedek konum kullanılıyor");
        } else if (stored != null) {
            return stored;
        }

        WeatherLocation device = lastDeviceLocation(locationPrefs);
        if (device != null) {
            return device;
        }
        if (stored != null) {
            return stored; // önceki şehrin konumu: hiç hava göstermemekten iyidir
        }
        City legacy = legacyCity(locationPrefs.getLegacyCityName());
        return legacy != null
                ? new WeatherLocation(legacy.getLatitude(), legacy.getLongitude(), WeatherLocation.NO_CITY)
                : null;
    }

    /**
     * Şehir konumdan ("Mevcut konumumu bul") seçildiğinde cihaz koordinatı doğrudan bu şehrin
     * hava konumu olarak saklanır; Geocoder'a gerek kalmaz.
     */
    public static void saveForCity(@NonNull Context context, int cityId, double latitude, double longitude) {
        if (WeatherLocation.isValid(latitude, longitude)) {
            AppPreferences.from(context).weather().savePlace(new WeatherLocation(latitude, longitude, cityId));
        }
    }

    @Nullable
    private WeatherLocation geocode(@NonNull PrayerCitySelection selection) {
        WeatherLocation result = geocodeOnDevice(selection);
        if (result == null) {
            result = geocodeOnline(selection);
        }
        if (result == null && selection.getCountryId() == TURKEY_COUNTRY_ID) {
            // Son çare: il merkezi (81 il sabit koordinatlı)
            City province = legacyCity(selection.getStateName());
            if (province != null) {
                result = new WeatherLocation(province.getLatitude(), province.getLongitude(), selection.getCityId());
            }
        }
        return result;
    }

    @Nullable
    @SuppressWarnings("deprecation") // Senkron sürüm tüm API seviyelerinde aynı çalışır; ana thread'de çağrılmaz
    private WeatherLocation geocodeOnDevice(@NonNull PrayerCitySelection selection) {
        if (!Geocoder.isPresent()) {
            return null;
        }
        try {
            List<Address> addresses = new Geocoder(context, TURKISH)
                    .getFromLocationName(query(selection), 1);
            if (addresses == null || addresses.isEmpty()) {
                return null;
            }
            Address address = addresses.get(0);
            if (!address.hasLatitude() || !address.hasLongitude()
                    || !WeatherLocation.isValid(address.getLatitude(), address.getLongitude())) {
                return null;
            }
            return new WeatherLocation(address.getLatitude(), address.getLongitude(), selection.getCityId());
        } catch (IOException | IllegalArgumentException e) {
            AppLogger.error(TAG, "Geocoder şehir koordinatını bulamadı", e);
            return null;
        }
    }

    /** Open-Meteo'da şehir adıyla arar; aynı ülkede adı ve il/eyaleti en iyi eşleşen sonucu seçer. */
    @Nullable
    private WeatherLocation geocodeOnline(@NonNull PrayerCitySelection selection) {
        try {
            Response<GeocodingResponse> response = api
                    .searchPlace(titleCase(selection.getCityName()), GEOCODE_RESULTS, "tr")
                    .execute();
            GeocodingResponse body = response.body();
            if (!response.isSuccessful() || body == null) {
                AppLogger.warn(TAG, "Şehir arama başarısız: HTTP " + response.code());
                return null;
            }
            String city = PlaceNameNormalizer.normalize(selection.getCityName());
            String country = PlaceNameNormalizer.normalize(selection.getCountryName());
            String state = PlaceNameNormalizer.normalize(selection.getStateName());
            GeocodingResponse.Result best = null;
            int bestScore = 0;
            for (GeocodingResponse.Result r : body.getResults()) {
                if (!WeatherLocation.isValid(r.getLatitude(), r.getLongitude())) continue;
                if (!sameCountry(country, PlaceNameNormalizer.normalize(r.getCountry()))) continue;
                // Arama benzer adları da döndürür (ör. "Bala" → "Balakovo"); yerelleştirilmiş ad
                // farklı olabilir ("MÜNCHEN" → "Münih"). Ad ve il/eyalet eşleşmesine puan verilir.
                boolean nameMatches = city.equals(PlaceNameNormalizer.normalize(r.getName()));
                boolean stateMatches = !state.isEmpty() && state.equals(PlaceNameNormalizer.normalize(r.getAdmin1()));
                // Türkiye'de aynı ilçe adı başka ilde de olabilir (ör. "MERKEZ"): il eşleşmesi zorunlu
                if (selection.getCountryId() == TURKEY_COUNTRY_ID && !stateMatches) continue;
                int score = (nameMatches ? 2 : 0) + (stateMatches ? 1 : 0);
                // Yurt dışında aynı ülkedeki ilk (en çok nüfuslu) sonuç yedektir
                if (score == 0 && best == null) {
                    best = r;
                }
                if (score > bestScore) {
                    best = r;
                    bestScore = score;
                }
            }
            return best != null
                    ? new WeatherLocation(best.getLatitude(), best.getLongitude(), selection.getCityId())
                    : null;
        } catch (IOException | RuntimeException e) {
            AppLogger.error(TAG, "Şehir arama hatası", e);
            return null;
        }
    }

    /**
     * Ülke adları kaynaklar arasında farklı uzunlukta olabilir ("TÜRKİYE" / "Türkiye Cumhuriyeti"):
     * normalize edilmiş adlardan biri diğeriyle başlıyorsa aynı ülke sayılır. Ülke bilinmiyorsa kabul.
     */
    static boolean sameCountry(@NonNull String expected, @NonNull String actual) {
        if (expected.isEmpty()) {
            return true;
        }
        return !actual.isEmpty() && (actual.startsWith(expected) || expected.startsWith(actual));
    }

    @Nullable
    private static WeatherLocation lastDeviceLocation(@NonNull LocationPreferences prefs) {
        float lat = prefs.getLastKnownLatitude();
        float lon = prefs.getLastKnownLongitude();
        return WeatherLocation.isValid(lat, lon) ? new WeatherLocation(lat, lon, WeatherLocation.NO_CITY) : null;
    }

    @Nullable
    private static City legacyCity(@Nullable String name) {
        return name == null || name.isEmpty() ? null : City.fromCityName(name);
    }

    /** "FATİH, İSTANBUL, TÜRKİYE" (tekrar eden adlar bir kez) */
    @NonNull
    private static String query(@NonNull PrayerCitySelection selection) {
        StringBuilder sb = new StringBuilder(selection.getCityName());
        String state = selection.getStateName();
        if (state != null && !state.equals(selection.getCityName())) {
            sb.append(", ").append(state);
        }
        if (selection.getCountryName() != null) {
            sb.append(", ").append(selection.getCountryName());
        }
        return sb.toString();
    }

    /** "FATİH" → "Fatih" (arama servisi büyük harfli Türkçe adlarda daha az sonuç veriyor) */
    @NonNull
    static String titleCase(@NonNull String name) {
        String lower = name.toLowerCase(TURKISH);
        StringBuilder sb = new StringBuilder(lower.length());
        boolean start = true;
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            sb.append(start ? String.valueOf(c).toUpperCase(TURKISH) : String.valueOf(c));
            start = c == ' ' || c == '-';
        }
        return sb.toString();
    }
}
