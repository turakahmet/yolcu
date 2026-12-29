package com.islamyolu.app.play;

import android.app.Dialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;

import com.islamyolu.app.R;
import com.islamyolu.app.preferences.AppPreferences;

/** "Yeni güncelleme hazır" penceresi; güncelleme Google Play sayfasından yapılır. */
public class UpdateDialogFragment extends DialogFragment {

    private static final String TAG = "updateDialog";
    private static final String ARG_VERSION = "version";

    static void show(@NonNull FragmentManager fragments, int versionCode) {
        if (fragments.isStateSaved() || fragments.findFragmentByTag(TAG) != null) {
            return;
        }
        UpdateDialogFragment dialog = new UpdateDialogFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_VERSION, versionCode);
        dialog.setArguments(args);
        dialog.show(fragments, TAG);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.dialog_update, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        ViewCompat.setAccessibilityHeading(view.findViewById(R.id.updateTitle), true);
        view.findViewById(R.id.updateNow).setOnClickListener(v -> {
            dismiss();
            PlayStorePage.open(requireContext());
        });
        view.findViewById(R.id.updateLater).setOnClickListener(v -> {
            snooze();
            dismiss();
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        Dialog dialog = getDialog();
        Window window = dialog == null ? null : dialog.getWindow();
        if (window == null) {
            return;
        }
        // Dar pencerede kenarlardan boşluk bırakır, geniş pencerede (tablet, yatay) büyümez
        int available = getResources().getDisplayMetrics().widthPixels
                - 2 * getResources().getDimensionPixelSize(R.dimen.update_dialog_margin);
        int max = getResources().getDimensionPixelSize(R.dimen.update_dialog_max_width);
        window.setLayout(Math.min(available, max), ViewGroup.LayoutParams.WRAP_CONTENT);
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
    }

    /** Geri tuşu veya boşluğa dokunma da "daha sonra" sayılır. */
    @Override
    public void onCancel(@NonNull DialogInterface dialog) {
        super.onCancel(dialog);
        snooze();
    }

    private void snooze() {
        AppPreferences.from(requireContext()).playPrompts()
                .snoozeUpdate(requireArguments().getInt(ARG_VERSION), System.currentTimeMillis());
    }
}
