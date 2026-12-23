package com.islamyolu.app.points;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Window;
import android.widget.Button;

import androidx.annotation.NonNull;

import com.islamyolu.app.R;
import com.islamyolu.app.sound.AppSound;
import com.islamyolu.app.sound.SoundManager;

/** Puan yetmediğinde oyun ekranlarında gösterilen ortak uyarı. */
public final class InsufficientPointsDialog {

    private InsufficientPointsDialog() {
    }

    public static void show(@NonNull Context context) {
        SoundManager sounds = SoundManager.from(context);
        Dialog dialog = new Dialog(context);
        dialog.setContentView(R.layout.yetersiz_kaynak_popup);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        dialog.setCancelable(false);
        Button closeButton = dialog.findViewById(R.id.closeButtonYetersizKaynak);
        closeButton.setOnClickListener(view -> {
            sounds.play(AppSound.COMMON_BUTTON);
            dialog.dismiss();
        });
        dialog.show();
    }
}
