package com.islamyolu.app.Rozet;

import androidx.annotation.ColorRes;

import com.islamyolu.app.R;

/** Rozetin ait olduğu yarışma ve rengi. Adlar ContestGame ile aynıdır. */
public enum BadgeGroup {
    INFO(R.color.badge_info_start, R.color.badge_info_end),
    WORD(R.color.badge_word_start, R.color.badge_word_end),
    MATCHES(R.color.badge_matches_start, R.color.badge_matches_end),
    KURAN(R.color.badge_kuran_start, R.color.badge_kuran_end),
    SIYER(R.color.badge_siyer_start, R.color.badge_siyer_end),
    PROPHETS(R.color.badge_prophets_start, R.color.badge_prophets_end),
    HISTORY(R.color.badge_history_start, R.color.badge_history_end);

    @ColorRes
    final int start;
    @ColorRes
    final int end;

    BadgeGroup(@ColorRes int start, @ColorRes int end) {
        this.start = start;
        this.end = end;
    }
}
