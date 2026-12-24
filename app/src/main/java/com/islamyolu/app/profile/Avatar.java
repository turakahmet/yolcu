package com.islamyolu.app.profile;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.islamyolu.app.R;

/**
 * Profil resimleri. Seçim cihazda enum adıyla saklanır (UserPreferences): var olan adları
 * değiştirme veya silme, yoksa kullanıcıların seçimi kaybolur. Yeni resim eklemek serbesttir.
 */
public enum Avatar {
    MAN_1(Group.MEN, R.drawable.avatar_man_1, R.string.avatar_man_1),
    MAN_2(Group.MEN, R.drawable.avatar_man_2, R.string.avatar_man_2),
    MAN_3(Group.MEN, R.drawable.avatar_man_3, R.string.avatar_man_3),
    MAN_4(Group.MEN, R.drawable.avatar_man_4, R.string.avatar_man_4),
    MAN_5(Group.MEN, R.drawable.avatar_man_5, R.string.avatar_man_5),
    MAN_6(Group.MEN, R.drawable.avatar_man_6, R.string.avatar_man_6),
    WOMEN_1(Group.WOMEN, R.drawable.avatar_woman_1, R.string.avatar_woman_1),
    WOMEN_2(Group.WOMEN, R.drawable.avatar_woman_2, R.string.avatar_woman_2),
    WOMEN_3(Group.WOMEN, R.drawable.avatar_woman_3, R.string.avatar_woman_3),
    WOMEN_4(Group.WOMEN, R.drawable.avatar_woman_4, R.string.avatar_woman_4),
    WOMEN_5(Group.WOMEN, R.drawable.avatar_woman_5, R.string.avatar_woman_5),
    WOMEN_6(Group.WOMEN, R.drawable.avatar_woman_6, R.string.avatar_woman_6),
    MOSQUE(Group.SYMBOLS, R.drawable.avatar_mosque, R.string.avatar_mosque),
    CRESCENT(Group.SYMBOLS, R.drawable.avatar_crescent, R.string.avatar_crescent),
    TULIP(Group.SYMBOLS, R.drawable.avatar_tulip, R.string.avatar_tulip),
    TASBIH(Group.SYMBOLS, R.drawable.avatar_tasbih, R.string.avatar_tasbih),
    LANTERN(Group.SYMBOLS, R.drawable.avatar_lantern, R.string.avatar_lantern),
    QURAN(Group.SYMBOLS, R.drawable.avatar_quran, R.string.avatar_quran);

    /** Seçme penceresindeki başlıklar */
    public enum Group {
        MEN(R.string.avatar_group_men),
        WOMEN(R.string.avatar_group_women),
        SYMBOLS(R.string.avatar_group_symbols);

        @StringRes
        private final int titleRes;

        Group(@StringRes int titleRes) {
            this.titleRes = titleRes;
        }

        @StringRes
        public int getTitleRes() {
            return titleRes;
        }
    }

    private final Group group;
    @DrawableRes
    private final int resId;
    @StringRes
    private final int descriptionRes;

    Avatar(@NonNull Group group, @DrawableRes int resId, @StringRes int descriptionRes) {
        this.group = group;
        this.resId = resId;
        this.descriptionRes = descriptionRes;
    }

    @NonNull
    public Group getGroup() {
        return group;
    }

    @DrawableRes
    public int getResId() {
        return resId;
    }

    /** Ekran okuyucu için kısa tanım */
    @StringRes
    public int getDescriptionRes() {
        return descriptionRes;
    }

    /** Kayıtlı ad; yoksa veya tanınmıyorsa varsayılan resim */
    @NonNull
    public static Avatar fromName(@Nullable String name) {
        for (Avatar avatar : values()) {
            if (avatar.name().equals(name)) {
                return avatar;
            }
        }
        return MAN_1;
    }
}
