package com.islamyolu.app.game;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;

import com.islamyolu.app.R;
import com.islamyolu.app.sound.AppSound;

/** Oyunun bitiş nedeni ve oyun sonu penceresindeki görünümü. */
enum GameEndReason {
    WIN(R.string.game_end_win, R.drawable.ic_game_trophy, R.color.color_game_gold_container,
            R.color.color_game_gold_stroke, AppSound.WIN_GAME),
    WRONG_ANSWER(R.string.game_end_wrong, R.drawable.ic_game_close, R.color.color_game_wrong_container,
            R.color.color_error, AppSound.FAILURE),
    TIME_UP(R.string.game_end_time, R.drawable.ic_game_timer, R.color.color_game_wrong_container,
            R.color.color_error, AppSound.TIMEOUT),
    LEFT(R.string.game_end_exit, R.drawable.ic_game_exit, R.color.color_surface_variant,
            R.color.color_secondary, AppSound.TIMEOUT);

    @StringRes
    final int title;
    @DrawableRes
    final int icon;
    @ColorRes
    final int circleColor;
    @ColorRes
    final int iconColor;
    final AppSound sound;

    GameEndReason(@StringRes int title, @DrawableRes int icon, @ColorRes int circleColor,
                  @ColorRes int iconColor, AppSound sound) {
        this.title = title;
        this.icon = icon;
        this.circleColor = circleColor;
        this.iconColor = iconColor;
        this.sound = sound;
    }
}
