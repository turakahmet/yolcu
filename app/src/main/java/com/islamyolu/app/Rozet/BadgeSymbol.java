package com.islamyolu.app.Rozet;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.islamyolu.app.R;

/** Rozetin hedefini anlatan simge: ya bir ikon ya da kısa bir yazı. */
enum BadgeSymbol {
    FLAG(R.drawable.ic_badge_flag, 1),
    BOLT(R.drawable.ic_badge_bolt, 1),
    SHIELD(R.drawable.ic_badge_shield, 1),
    CUP(R.drawable.ic_badge_cup, 1),
    JOINS(R.drawable.ic_badge_joins, 1),
    STAR(R.drawable.ic_badge_star, 1),
    TWO_STARS(R.drawable.ic_badge_star, 2),
    LETTER("A"),
    N10("10"),
    N33("33"),
    N50("50"),
    N66("66"),
    N99("99");

    @DrawableRes
    final int icon;
    final int count;
    @Nullable
    final String text;

    BadgeSymbol(@DrawableRes int icon, int count) {
        this.icon = icon;
        this.count = count;
        this.text = null;
    }

    BadgeSymbol(@NonNull String text) {
        this.icon = 0;
        this.count = 0;
        this.text = text;
    }
}
