package com.islamyolu.app.Service;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;

import com.islamyolu.app.R;
import com.islamyolu.app.ui.MessageSheetFragment;

/**
 * "Konum kapalı — Konumu aç" penceresi. Ekran döndürme ve bölünmüş ekrana geçişte kaybolmaz.
 * Cevap {@link LocationAccess}'e Fragment Result ile iletilir.
 */
public class LocationEnableDialogFragment extends MessageSheetFragment {

    static final String TAG = "location_enable_dialog";
    static final String RESULT_KEY = "location_enable_result";

    @NonNull
    static LocationEnableDialogFragment newInstance(@NonNull Context context, @StringRes int message,
                                                    @StringRes int declineLabel) {
        LocationEnableDialogFragment fragment = new LocationEnableDialogFragment();
        fragment.setArguments(args(RESULT_KEY, R.drawable.baseline_location_on_24, R.string.location_off_title,
                context.getString(message), R.string.location_open_settings, declineLabel));
        fragment.setCancelable(false);
        return fragment;
    }
}
