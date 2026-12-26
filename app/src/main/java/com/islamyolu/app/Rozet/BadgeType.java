package com.islamyolu.app.Rozet;

import android.content.Context;

import androidx.annotation.ArrayRes;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;

import com.islamyolu.app.R;
import com.islamyolu.app.home.ContestGame;

/** Rozetler. Kazanılanlar enum adıyla saklanır; adlar değişirse kullanıcının rozeti kaybolur. */
public enum BadgeType {
    BILGI_YARISMA_1(BadgeGroup.INFO, BadgeSymbol.FLAG, R.string.badge_info_1, R.array.badge_goal_first_three),
    BILGI_YARISMA_2(BadgeGroup.INFO, BadgeSymbol.N10, R.string.badge_info_2, R.array.badge_goal_question_10),
    BILGI_YARISMA_3(BadgeGroup.INFO, BadgeSymbol.BOLT, R.string.badge_info_3, R.array.badge_goal_fast),
    BILGI_YARISMA_4(BadgeGroup.INFO, BadgeSymbol.SHIELD, R.string.badge_info_4, R.array.badge_goal_no_joker),
    BILGI_YARISMA_5(BadgeGroup.INFO, BadgeSymbol.JOINS, R.string.badge_info_5, R.array.badge_goal_joins),
    BILGI_YARISMA_KAZANAN(BadgeGroup.INFO, BadgeSymbol.CUP, R.string.badge_info_win, R.array.badge_goal_all),
    KELIME_YARISMA_1(BadgeGroup.WORD, BadgeSymbol.LETTER, R.string.badge_word_1, R.array.badge_goal_no_letter),
    KELIME_YARISMA_2(BadgeGroup.WORD, BadgeSymbol.N10, R.string.badge_word_2, R.array.badge_goal_question_10),
    KELIME_YARISMA_3(BadgeGroup.WORD, BadgeSymbol.BOLT, R.string.badge_word_3, R.array.badge_goal_fast),
    KELIME_YARISMA_4(BadgeGroup.WORD, BadgeSymbol.SHIELD, R.string.badge_word_4, R.array.badge_goal_no_joker),
    KELIME_YARISMA_5(BadgeGroup.WORD, BadgeSymbol.JOINS, R.string.badge_word_5, R.array.badge_goal_joins),
    KELIME_YARISMA_KAZANAN(BadgeGroup.WORD, BadgeSymbol.CUP, R.string.badge_word_win, R.array.badge_goal_all),
    ESMA_YARISMA_1(BadgeGroup.MATCHES, BadgeSymbol.N33, R.string.badge_esma_1, R.array.badge_goal_match_33),
    ESMA_YARISMA_2(BadgeGroup.MATCHES, BadgeSymbol.N66, R.string.badge_esma_2, R.array.badge_goal_match_66),
    ESMA_YARISMA_3(BadgeGroup.MATCHES, BadgeSymbol.N99, R.string.badge_esma_3, R.array.badge_goal_match_99),
    ESMA_YARISMA_4(BadgeGroup.MATCHES, BadgeSymbol.N50, R.string.badge_esma_4, R.array.badge_goal_match_50_flawless),
    ESMA_YARISMA_5(BadgeGroup.MATCHES, BadgeSymbol.SHIELD, R.string.badge_esma_5, R.array.badge_goal_match_flawless),
    ESMA_YARISMA_KAZANAN(BadgeGroup.MATCHES, BadgeSymbol.CUP, R.string.badge_esma_win, R.array.badge_goal_match_all),
    KURAN_YARISMA_1(BadgeGroup.KURAN, BadgeSymbol.STAR, R.string.badge_kuran_1, R.array.badge_goal_normal),
    KURAN_YARISMA_2(BadgeGroup.KURAN, BadgeSymbol.TWO_STARS, R.string.badge_kuran_2, R.array.badge_goal_hard),
    KURAN_YARISMA_3(BadgeGroup.KURAN, BadgeSymbol.JOINS, R.string.badge_kuran_3, R.array.badge_goal_joins),
    SIYER_YARISMA_1(BadgeGroup.SIYER, BadgeSymbol.STAR, R.string.badge_siyer_1, R.array.badge_goal_normal),
    SIYER_YARISMA_2(BadgeGroup.SIYER, BadgeSymbol.TWO_STARS, R.string.badge_siyer_2, R.array.badge_goal_hard),
    SIYER_YARISMA_3(BadgeGroup.SIYER, BadgeSymbol.JOINS, R.string.badge_siyer_3, R.array.badge_goal_joins),
    PEYGAMBERLER_YARISMA_1(BadgeGroup.PROPHETS, BadgeSymbol.STAR, R.string.badge_prophets_1, R.array.badge_goal_normal),
    PEYGAMBERLER_YARISMA_2(BadgeGroup.PROPHETS, BadgeSymbol.TWO_STARS, R.string.badge_prophets_2, R.array.badge_goal_hard),
    PEYGAMBERLER_YARISMA_3(BadgeGroup.PROPHETS, BadgeSymbol.JOINS, R.string.badge_prophets_3, R.array.badge_goal_joins),
    ISLAMTARIHI_YARISMA_1(BadgeGroup.HISTORY, BadgeSymbol.STAR, R.string.badge_history_1, R.array.badge_goal_normal),
    ISLAMTARIHI_YARISMA_2(BadgeGroup.HISTORY, BadgeSymbol.TWO_STARS, R.string.badge_history_2, R.array.badge_goal_hard),
    ISLAMTARIHI_YARISMA_3(BadgeGroup.HISTORY, BadgeSymbol.JOINS, R.string.badge_history_3, R.array.badge_goal_joins);

    public final BadgeGroup group;
    final BadgeSymbol symbol;
    /** Kısa ad ("Hidayet"); tam ad için {@link #fullName} */
    @StringRes
    final int shortName;
    /** İki hâli var: kazanılmamış, kazanılmış */
    @ArrayRes
    private final int goal;

    BadgeType(BadgeGroup group, BadgeSymbol symbol, @StringRes int shortName, @ArrayRes int goal) {
        this.group = group;
        this.symbol = symbol;
        this.shortName = shortName;
        this.goal = goal;
    }

    /** Yarışmaya katılım sayısıyla kazanılır; yalnızca bunların ara ilerlemesi bilinir. */
    boolean countsJoins() {
        return symbol == BadgeSymbol.JOINS;
    }

    @NonNull
    public String fullName(@NonNull Context context) {
        return context.getString(R.string.badge_full_name, context.getString(shortName));
    }

    @NonNull
    public String goal(@NonNull Context context, boolean earned) {
        return String.format(context.getResources().getStringArray(goal)[earned ? 1 : 0],
                context.getString(ContestGame.of(group).title));
    }
}
