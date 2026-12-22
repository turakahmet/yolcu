package com.islamyolu.app.settings;

import android.content.Intent;
import android.location.Location;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.islamyolu.app.R;
import com.islamyolu.app.Service.AddressResolver;
import com.islamyolu.app.Service.LocationAccess;
import com.islamyolu.app.Service.LocationService;
import com.islamyolu.app.prayertimes.PrayerCitySelection;
import com.islamyolu.app.prayertimes.ui.CitySelectionActivity;
import com.islamyolu.app.preferences.AppPreferences;
import com.islamyolu.app.preferences.LocationPreferences;
import com.islamyolu.app.weather.WeatherLocation;
import com.islamyolu.app.weather.WeatherLocationResolver;
import com.islamyolu.app.weather.WeatherUpdateScheduler;

import java.util.Locale;

/**
 * Diyanet vakit şehri ve hava durumu şehri.
 * Namaz vakitleri yalnızca Diyanet şehir seçiminden gelir. Hava durumu varsayılan olarak seçili
 * şehrin konumundan alınır; "Konumdan güncelle" onu cihazın bulunduğu noktaya çeker.
 */
public class LocationSettingsFragment extends Fragment {

    /** İzin, konum açık/kapalı ve konum alma merkezi LocationAccess'te */
    private final LocationAccess locationAccess = LocationAccess.register(this, new LocationAccess.Options(),
            new LocationAccess.Callback() {
                @Override
                public void onLocation(@NonNull Location location) {
                    onWeatherLocation(location);
                }

                @Override
                public void onUnavailable(@NonNull LocationService.Unavailable reason) {
                    showCityNotFound();
                }
            });

    private LocationPreferences locationPrefs;
    private SettingsRowView rowPrayerCity;
    private SettingsRowView rowWeatherCity;
    private MaterialButton updateButton;

    public LocationSettingsFragment() {
        super(R.layout.fragment_settings_location);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        locationPrefs = AppPreferences.from(requireContext()).location();
        rowPrayerCity = view.findViewById(R.id.rowPrayerCity);
        rowWeatherCity = view.findViewById(R.id.rowWeatherCity);
        updateButton = view.findViewById(R.id.updateLocationButton);

        // Adım adım seçim açılır; konum yalnızca o ekrandaki "Mevcut konumumu bul" ile aranır
        rowPrayerCity.setOnClickListener(v -> startActivity(new Intent(requireContext(), CitySelectionActivity.class)));

        showWeatherCity(locationPrefs.getLegacyCityName());
        updateButton.setOnClickListener(v -> {
            rowWeatherCity.setSubtitle(R.string.loadingProcess);
            // Arka arkaya basılmasın; sonuç gelmese de (izin penceresi kapatıldı vb.) 5 sn sonra açılır
            updateButton.setEnabled(false);
            updateButton.postDelayed(() -> updateButton.setEnabled(true), 5000);
            locationAccess.requestSingleLocation(true);
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        // Şehir seçim ekranından dönüldüğünde güncel seçimi göster
        PrayerCitySelection selection = locationPrefs.getPrayerCitySelection();
        rowPrayerCity.setSubtitle(selection != null
                ? getString(R.string.prayer_city_current, selection.getDisplayName())
                : getString(R.string.prayer_city_not_selected));
    }

    /**
     * Hava durumu cihazın bulunduğu noktadan alınır (yurt dışında da çalışır) ve hemen yenilenir.
     * Konum seçili şehre bağlanır: şehir değişene kadar korunur. İl adı yalnızca gösterim içindir.
     */
    private void onWeatherLocation(Location location) {
        PrayerCitySelection selection = locationPrefs.getPrayerCitySelection();
        int cityId = selection != null ? selection.getCityId() : WeatherLocation.NO_CITY;
        locationPrefs.saveLastKnownLocation(location.getLatitude(), location.getLongitude());
        WeatherLocationResolver.saveForCity(requireContext(), cityId, location.getLatitude(), location.getLongitude());
        WeatherUpdateScheduler.onCityChanged(requireContext());

        new AddressResolver(requireContext()).resolveAsync(location.getLatitude(), location.getLongitude(),
                Locale.forLanguageTag("tr"), address -> {
                    if (getView() == null) {
                        return; // ekran kapandı
                    }
                    updateButton.setEnabled(true);
                    String cityName = address == null ? null
                            : address.getAdminArea() != null ? address.getAdminArea() : address.getLocality();
                    if (cityName == null || cityName.isEmpty()) {
                        showCityNotFound();
                        return;
                    }
                    locationPrefs.setLegacyCityName(cityName);
                    showWeatherCity(cityName);
                });
    }

    private void showWeatherCity(@Nullable String cityName) {
        rowWeatherCity.setSubtitle(cityName != null
                ? getString(R.string.locaitonInfoText, cityName)
                : getString(R.string.settings_weather_city_subtitle));
    }

    private void showCityNotFound() {
        if (getView() == null) return;
        rowWeatherCity.setSubtitle(R.string.sehirBulunamadi);
        updateButton.setEnabled(true);
    }
}
