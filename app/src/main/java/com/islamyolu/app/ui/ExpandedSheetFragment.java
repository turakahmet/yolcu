package com.islamyolu.app.ui;

import android.app.Dialog;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.islamyolu.app.R;

/** Uygulama görünümünde, tam açık gelen alt pencere. */
public abstract class ExpandedSheetFragment extends BottomSheetDialogFragment {

    @Override
    public int getTheme() {
        return R.style.ThemeOverlay_Yolcu_BottomSheet;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        BottomSheetDialog dialog = (BottomSheetDialog) super.onCreateDialog(savedInstanceState);
        dialog.getBehavior().setSkipCollapsed(true);
        dialog.getBehavior().setShouldRemoveExpandedCorners(false);
        dialog.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        return dialog;
    }
}
