package com.islamyolu.app.points;

import android.app.Dialog;
import android.content.Context;

import androidx.annotation.NonNull;

import com.islamyolu.app.R;
import com.islamyolu.app.game.GameDialogs;
import com.islamyolu.app.sound.AppSound;
import com.islamyolu.app.sound.SoundManager;

/** Puan yetmediğinde oyun ekranlarında gösterilen ortak uyarı. */
public final class InsufficientPointsDialog {

    private InsufficientPointsDialog() {
    }

    @NonNull
    public static Dialog show(@NonNull Context context) {
        SoundManager sounds = SoundManager.from(context);
        Dialog dialog = GameDialogs.message(context, R.drawable.ic_game_close, R.string.game_insufficient_title,
                context.getString(R.string.game_insufficient_message), false,
                () -> sounds.play(AppSound.COMMON_BUTTON));
        dialog.show();
        return dialog;
    }
}
