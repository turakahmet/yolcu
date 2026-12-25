package com.islamyolu.app.zekat;

import android.view.WindowManager;

import com.islamyolu.app.ui.ExpandedSheetFragment;

/** Yazı girilen alt pencere: klavye açılınca pencere klavyenin üstüne sığar. */
abstract class ZekatInputSheet extends ExpandedSheetFragment {

    @Override
    @SuppressWarnings("deprecation") // Pencere içinde ADJUST_RESIZE'ın yerine geçen bir ayar yok
    public void onStart() {
        super.onStart();
        if (requireDialog().getWindow() != null) {
            requireDialog().getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
    }
}
