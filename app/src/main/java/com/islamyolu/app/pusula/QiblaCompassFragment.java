package com.islamyolu.app.pusula;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.location.Location;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Display;
import android.view.HapticFeedbackConstants;
import android.view.LayoutInflater;
import android.view.Surface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.card.MaterialCardView;
import com.islamyolu.app.R;
import com.islamyolu.app.Service.LocationAccess;
import com.islamyolu.app.Service.LocationService;
import com.islamyolu.app.sound.AppSound;
import com.islamyolu.app.sound.SoundManager;
import com.islamyolu.app.ui.MessageSheetFragment;

import java.text.NumberFormat;

/**
 * Kıble yönü. Konum yönü belirler ({@link QiblaViewModel}), sensör telefonun yönünü verir
 * ({@link CompassSensor}), kadran ikisini gösterir ({@link QiblaDialView}).
 */
public class QiblaCompassFragment extends Fragment implements CompassSensor.Listener, QiblaDialView.Listener {

    private static final String KEY_PERMISSION = "qibla_permission";
    private static final String KEY_NOTICE = "qibla_notice";
    private static final String TAG_CALIBRATION = "qibla_calibration";
    /** Pusula ilk anda düşük güvenilirlik bildirebilir; pencere ancak bu süre sürerse açılır */
    private static final long CALIBRATION_DELAY_MS = 3_000;

    private QiblaViewModel model;

    /**
     * Kıble için yaklaşık konum yeterli: ~2 km sapma Kâbe yönünde 0,1°'nin altında hata verir,
     * pusula sensörünün kendi hatası bundan büyüktür. İzin, konum açık/kapalı ve ayarlara
     * yönlendirme merkezi LocationAccess'te.
     */
    private final LocationAccess.Options locationOptions = new LocationAccess.Options();
    private final LocationAccess locationAccess = LocationAccess.register(this, locationOptions,
            new LocationAccess.Callback() {
                @Override
                public void onLocation(@NonNull Location location) {
                    if (isAdded()) {
                        model.onLocation(location.getLatitude(), location.getLongitude());
                    }
                }

                @Override
                public void onUnavailable(@NonNull LocationService.Unavailable reason) {
                    if (isAdded()) {
                        onLocationUnavailable(reason);
                    }
                }
            });

    private final Runnable showCalibration = () -> {
        if (!model.calibrationShown) {
            model.calibrationShown = true;
            openCalibration();
        }
    };

    private CompassSensor compass;
    private double declination;
    private boolean headingReceived;
    @Nullable
    private QiblaGuide.Turn turn;

    private QiblaDialView dial;
    private MaterialCardView statusCard;
    private ImageView statusIcon;
    private TextView statusTitle;
    private TextView statusSubtitle;
    private TextView bearingText;
    private TextView distanceText;
    private TextView accuracyText;
    private TextView placeText;
    private TextView placeNote;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        model = new ViewModelProvider(this).get(QiblaViewModel.class);
        compass = new CompassSensor(requireContext(), this::displayRotation, this);
        getChildFragmentManager().setFragmentResultListener(KEY_PERMISSION, this, (key, result) -> {
            if (result.getBoolean(MessageSheetFragment.RESULT_ACCEPTED)) {
                askPermissionAgain();
            }
        });
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_compass, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SoundManager.from(requireContext()).play(AppSound.COMMON_BUTTON);
        dial = view.findViewById(R.id.qiblaDial);
        statusCard = view.findViewById(R.id.qiblaStatusCard);
        statusIcon = view.findViewById(R.id.qiblaStatusIcon);
        statusTitle = view.findViewById(R.id.qiblaStatusTitle);
        statusSubtitle = view.findViewById(R.id.qiblaStatusSubtitle);
        bearingText = view.findViewById(R.id.qiblaBearing);
        distanceText = view.findViewById(R.id.qiblaDistance);
        accuracyText = view.findViewById(R.id.qiblaAccuracy);
        placeText = view.findViewById(R.id.qiblaPlace);
        placeNote = view.findViewById(R.id.qiblaPlaceNote);
        headingReceived = false;
        turn = null;

        dial.setKeepScreenOn(true);
        dial.setListener(this);
        dial.setCompassAvailable(compass.isAvailable());
        view.findViewById(R.id.qiblaRefresh).setOnClickListener(v -> refreshLocation());
        view.findViewById(R.id.qiblaHelp).setOnClickListener(v -> show(new QiblaHelpSheet(), QiblaHelpSheet.TAG));
        if (compass.isAvailable()) {
            view.findViewById(R.id.qiblaAccuracyTile).setOnClickListener(v -> openCalibration());
        }
        model.getPlace().observe(getViewLifecycleOwner(), this::showPlace);
        updateStatus();
    }

    @Override
    public void onResume() {
        super.onResume();
        compass.start();
        boolean permitted = LocationService.getInstance(requireContext()).hasLocationPermission();
        if (!model.requested || (model.waitingForSettings && permitted)) {
            model.requested = true;
            model.waitingForSettings = false;
            // Kayıtlı konum varsa ekran zaten çalışıyor; konum kapalıyken pencere açılmaz
            locationAccess.requestSingleLocation(!model.hasPlace());
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        compass.stop();
        if (dial != null) {
            dial.removeCallbacks(showCalibration);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        dial.setListener(null);
        dial = null;
    }

    // --- Konum ---

    private void refreshLocation() {
        SoundManager.from(requireContext()).play(AppSound.COMMON_BUTTON);
        // Kullanıcı yer değiştirmiş olabilir: hazır konum yerine taze konum istenir
        locationOptions.fresh(true);
        model.locationFailed = false;
        placeNote.setText(R.string.qibla_place_searching);
        updateStatus();
        locationAccess.requestSingleLocation(true);
    }

    private void onLocationUnavailable(LocationService.Unavailable reason) {
        model.locationFailed = true;
        if (reason == LocationService.Unavailable.PERMISSION_DENIED && !model.hasPlace()) {
            show(MessageSheetFragment.newInstance(MessageSheetFragment.args(KEY_PERMISSION,
                    R.drawable.baseline_location_on_24, R.string.location_permission_required_header,
                    getString(R.string.qibla_permission_message),
                    R.string.qibla_permission_allow, R.string.qibla_permission_later)), KEY_PERMISSION);
        } else if (reason == LocationService.Unavailable.NO_FIX) {
            Toast.makeText(requireContext(), R.string.location_no_fix, Toast.LENGTH_LONG).show();
        }
        if (dial != null) {
            showPlace(model.getPlace().getValue());
        }
    }

    /** Android izin penceresini artık göstermiyorsa (iki kez reddedilmiş) uygulama ayarları açılır. */
    private void askPermissionAgain() {
        if (shouldShowRequestPermissionRationale(android.Manifest.permission.ACCESS_COARSE_LOCATION)) {
            locationAccess.requestSingleLocation(true);
            return;
        }
        model.waitingForSettings = true;
        startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", requireContext().getPackageName(), null)));
    }

    private void showPlace(@Nullable QiblaViewModel.Place place) {
        if (place == null) {
            dial.setQibla(Double.NaN);
            placeText.setText(model.locationFailed ? R.string.qibla_place_none : R.string.find_location_label);
            placeNote.setText(model.locationFailed ? R.string.qibla_place_none_note : R.string.qibla_place_searching);
        } else {
            declination = place.declination;
            dial.setQibla(place.bearing);
            NumberFormat number = NumberFormat.getIntegerInstance();
            bearingText.setText(getString(R.string.qibla_degrees, Math.round(place.bearing)));
            distanceText.setText(getString(R.string.qibla_km, number.format(Math.round(place.distanceKm))));
            placeText.setText(place.label != null ? place.label : getString(R.string.qibla_place_found));
            placeNote.setText(place.saved ? R.string.qibla_place_saved : R.string.qibla_place_current);
            dial.setContentDescription(getString(R.string.qibla_dial_cd, Math.round(place.bearing)));
            showNoSensorOnce(place);
        }
        updateStatus();
    }

    private void showNoSensorOnce(QiblaViewModel.Place place) {
        if (!compass.isAvailable() && !model.noSensorShown) {
            model.noSensorShown = true;
            show(notice(R.drawable.ic_qibla_compass, R.string.qibla_no_sensor_title,
                    getString(R.string.qibla_no_sensor_message, Math.round(place.bearing))), KEY_NOTICE);
        }
    }

    // --- Pusula ---

    @Override
    public void onHeading(double magneticHeading) {
        if (dial == null) {
            return;
        }
        // Sensör manyetik kuzeyi, kıble açısı gerçek kuzeyi esas alır
        dial.setHeading(magneticHeading + declination);
        if (!headingReceived) {
            headingReceived = true;
            updateStatus();
        }
    }

    @Override
    public void onAccuracy(@NonNull CompassSensor.Accuracy accuracy) {
        if (dial == null) {
            return;
        }
        boolean low = accuracy == CompassSensor.Accuracy.LOW;
        accuracyText.setText(low ? R.string.qibla_accuracy_low
                : accuracy == CompassSensor.Accuracy.MEDIUM ? R.string.qibla_accuracy_medium
                : R.string.qibla_accuracy_high);
        accuracyText.setTextColor(color(low ? R.color.color_error : R.color.color_text_primary));
        dial.removeCallbacks(showCalibration);
        if (low) {
            dial.postDelayed(showCalibration, CALIBRATION_DELAY_MS);
        } else {
            Fragment sheet = getChildFragmentManager().findFragmentByTag(TAG_CALIBRATION);
            if (sheet instanceof DialogFragment) {
                ((DialogFragment) sheet).dismissAllowingStateLoss();
            }
        }
    }

    private void openCalibration() {
        show(notice(R.drawable.ic_qibla_calibrate, R.string.qibla_calibrate_title,
                getString(R.string.qibla_calibrate_message)), TAG_CALIBRATION);
    }

    @Override
    public void onTurnChanged(@NonNull QiblaGuide.Turn next) {
        if (dial == null) {
            return;
        }
        turn = next;
        if (next == QiblaGuide.Turn.ALIGNED) {
            dial.performHapticFeedback(Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                    ? HapticFeedbackConstants.CONFIRM : HapticFeedbackConstants.LONG_PRESS);
        }
        updateStatus();
    }

    private int displayRotation() {
        View view = getView();
        Display display = view == null ? null : view.getDisplay();
        return display == null ? Surface.ROTATION_0 : display.getRotation();
    }

    // --- Durum kartı ---

    private void updateStatus() {
        if (!model.hasPlace()) {
            dial.setMessage(getString(model.locationFailed ? R.string.qibla_place_none : R.string.find_location_label));
            if (model.locationFailed) {
                status(R.drawable.baseline_location_on_24, false, R.string.qibla_status_no_location,
                        R.string.qibla_status_no_location_sub, false);
            } else {
                status(R.drawable.baseline_location_on_24, false, R.string.qibla_status_searching,
                        R.string.qibla_status_searching_sub, false);
            }
        } else if (!compass.isAvailable()) {
            status(R.drawable.ic_qibla_compass, false, R.string.qibla_no_sensor_title,
                    R.string.qibla_status_no_sensor_sub, false);
        } else if (!headingReceived || turn == null) {
            dial.setMessage(getString(R.string.qibla_status_preparing));
            status(R.drawable.ic_qibla_compass, false, R.string.qibla_status_preparing,
                    R.string.qibla_status_preparing_sub, false);
        } else if (turn == QiblaGuide.Turn.ALIGNED) {
            status(R.drawable.ic_qibla_check, false, R.string.qibla_status_aligned,
                    R.string.qibla_status_aligned_sub, true);
        } else {
            boolean left = turn == QiblaGuide.Turn.LEFT;
            status(R.drawable.ic_qibla_turn, left, left ? R.string.qibla_status_left : R.string.qibla_status_right,
                    R.string.qibla_status_turn_sub, false);
        }
    }

    private void status(@DrawableRes int icon, boolean mirrored, @StringRes int title, @StringRes int subtitle,
                        boolean aligned) {
        statusIcon.setImageResource(icon);
        statusIcon.setScaleX(mirrored ? -1 : 1);
        statusTitle.setText(title);
        statusSubtitle.setText(subtitle);
        // Yeşil zemin her iki temada koyu yeşildir, yazı beyaz kalır
        statusCard.setCardBackgroundColor(color(aligned ? R.color.color_header_end : R.color.color_surface));
        statusTitle.setTextColor(color(aligned ? R.color.color_on_header : R.color.color_text_primary));
        statusSubtitle.setTextColor(color(aligned
                ? R.color.color_on_header_secondary : R.color.color_text_secondary));
        statusIcon.setImageTintList(ColorStateList.valueOf(
                color(aligned ? R.color.color_on_header : R.color.color_icon)));
        statusIcon.setBackgroundTintList(ColorStateList.valueOf(
                color(aligned ? R.color.color_header_glass_stroke : R.color.color_surface_variant)));
    }

    private int color(@ColorRes int id) {
        return ContextCompat.getColor(requireContext(), id);
    }

    private static MessageSheetFragment notice(@DrawableRes int icon, @StringRes int title, String message) {
        return MessageSheetFragment.newInstance(
                MessageSheetFragment.args(KEY_NOTICE, icon, title, message, R.string.tamam, 0));
    }

    /** Aynı pencere üst üste açılmaz; ekran arka plandayken açılmaz. */
    private void show(DialogFragment sheet, String tag) {
        FragmentManager manager = getChildFragmentManager();
        if (!manager.isStateSaved() && manager.findFragmentByTag(tag) == null) {
            sheet.show(manager, tag);
        }
    }
}
