package com.islamyolu.app.pusula;

import android.app.Application;
import android.hardware.GeomagneticField;
import android.location.Address;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.islamyolu.app.Service.AddressResolver;
import com.islamyolu.app.preferences.AppPreferences;
import com.islamyolu.app.preferences.LocationPreferences;

import java.util.Locale;

/** Kıble ekranının konumu; ekran dönünce yeniden aranmaz. */
public final class QiblaViewModel extends AndroidViewModel {

    /** Konuma bağlı bilgiler. Adres yalnızca gösterim içindir; yön onsuz da hesaplanır. */
    static final class Place {
        final double latitude;
        final double longitude;
        /** Güncel konum alınana kadar kullanılan son kayıtlı konum */
        final boolean saved;
        final double bearing;
        final double distanceKm;
        /** Manyetik kuzeyden gerçek kuzeye düzeltme */
        final double declination;
        @Nullable
        final String label;

        Place(double latitude, double longitude, boolean saved, @Nullable String label) {
            this.latitude = latitude;
            this.longitude = longitude;
            this.saved = saved;
            this.label = label;
            bearing = QiblaMath.bearing(latitude, longitude);
            distanceKm = QiblaMath.distanceKm(latitude, longitude);
            declination = new GeomagneticField((float) latitude, (float) longitude, 0,
                    System.currentTimeMillis()).getDeclination();
        }
    }

    private final MutableLiveData<Place> place = new MutableLiveData<>();

    /** İlk konum isteği yapıldı mı */
    boolean requested;
    /** Konum isteği sonuçsuz kaldı */
    boolean locationFailed;
    /** İzin için uygulama ayarlarına gidildi; dönüşte yeniden denenir */
    boolean waitingForSettings;
    boolean noSensorShown;
    boolean calibrationShown;

    public QiblaViewModel(@NonNull Application application) {
        super(application);
        LocationPreferences prefs = AppPreferences.from(application).location();
        float latitude = prefs.getLastKnownLatitude();
        float longitude = prefs.getLastKnownLongitude();
        if (!Float.isNaN(latitude) && !Float.isNaN(longitude)) {
            show(latitude, longitude, true);
        }
    }

    @NonNull
    LiveData<Place> getPlace() {
        return place;
    }

    boolean hasPlace() {
        return place.getValue() != null;
    }

    void onLocation(double latitude, double longitude) {
        locationFailed = false;
        show(latitude, longitude, false);
    }

    private void show(double latitude, double longitude, boolean saved) {
        Place next = new Place(latitude, longitude, saved, null);
        place.setValue(next);
        new AddressResolver(getApplication()).resolveAsync(latitude, longitude, Locale.getDefault(), address -> {
            // Bu arada yeni konum geldiyse eski adres yazılmaz
            if (address != null && place.getValue() == next) {
                place.setValue(new Place(latitude, longitude, saved, label(address)));
            }
        });
    }

    @Nullable
    private static String label(Address address) {
        String district = address.getSubAdminArea() != null ? address.getSubAdminArea() : address.getLocality();
        String province = address.getAdminArea() != null ? address.getAdminArea() : address.getCountryName();
        if (district == null || district.equals(province)) {
            return province;
        }
        return province == null ? district : district + ", " + province;
    }
}
