package com.islamyolu.app.home;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.islamyolu.app.Entity.SoruTip;
import com.islamyolu.app.R;
import com.islamyolu.app.Rozet.BadgeGroup;
import com.islamyolu.app.Rozet.BadgeType;

/** Yarışma menüsündeki oyunlar: görseli, bilgisi, katılım sayacı ve katılım rozeti. */
public enum ContestGame {
    INFO("infoGameCount", R.string.bilgi_yarisma, R.string.contest_info_quiz,
            R.drawable.bilgi_oyunu, BadgeType.BILGI_YARISMA_5, null),
    WORD("wordGameCount", R.string.kelime_yarismasi, R.string.contest_info_word,
            R.drawable.kelime_oyunu, BadgeType.KELIME_YARISMA_5, null),
    MATCHES("matchesGameCount", R.string.esleme_yarismasi, R.string.contest_info_matches,
            R.drawable.esleme_kapak, null, null),
    KURAN("kuranGameCount", R.string.yarisma_kuran, R.string.contest_info_category,
            R.drawable.kuran_yarisma_logo, BadgeType.KURAN_YARISMA_3, SoruTip.KURAN),
    SIYER("siyerGameCount", R.string.siyeri_nebi, R.string.contest_info_category,
            R.drawable.siyer_nebi, BadgeType.SIYER_YARISMA_3, SoruTip.SIYER),
    PROPHETS("peygamberlerGameCount", R.string.peygamberler_tarihi, R.string.contest_info_category,
            R.drawable.peygamberler_tarihi, BadgeType.PEYGAMBERLER_YARISMA_3, SoruTip.PEYGAMBERLER_TARIHI),
    HISTORY("islamTarihiGameCount", R.string.islam_tarihi, R.string.contest_info_category,
            R.drawable.islam_tarihi, BadgeType.ISLAMTARIHI_YARISMA_3, SoruTip.ISLAM_TARIHI);

    /** Katılım rozeti için gereken oyun sayısı */
    public static final int BADGE_JOINS = 10;

    /** Kayıtlı sayaç anahtarı; değişirse kullanıcının katılımları sıfırlanır */
    @NonNull
    public final String countKey;
    @StringRes
    public final int title;
    @StringRes
    final int info;
    @DrawableRes
    final int image;
    /** Katılım rozeti; yoksa null */
    @Nullable
    public final BadgeType badge;
    /** Konu yarışmasının soru türü; süre ve seviye yalnızca bunlarda seçilir */
    @Nullable
    final SoruTip category;

    ContestGame(@NonNull String countKey, @StringRes int title, @StringRes int info,
                @DrawableRes int image, @Nullable BadgeType badge, @Nullable SoruTip category) {
        this.countKey = countKey;
        this.title = title;
        this.info = info;
        this.image = image;
        this.badge = badge;
        this.category = category;
    }

    /** Rozet grubunun yarışması */
    @NonNull
    public static ContestGame of(@NonNull BadgeGroup group) {
        return valueOf(group.name());
    }

    /** Rozete kalan katılım; kazanıldıysa 0. */
    public static int joinsLeft(int joins) {
        return Math.max(0, BADGE_JOINS - joins);
    }
}
