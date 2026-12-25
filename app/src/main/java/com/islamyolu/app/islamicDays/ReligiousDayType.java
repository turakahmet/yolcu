package com.islamyolu.app.islamicDays;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.islamyolu.app.R;

/** Dini gün çeşitleri: veri dosyasındaki adı, ekrandaki adı ve görseli. */
enum ReligiousDayType {
    THREE_MONTHS("Üç Ayların Başlangıcı", false, R.string.religious_three_months, R.drawable.islamic_day_1),
    REGAIB("Regaib Kandili", true, R.string.religious_regaib, R.drawable.islamic_day_2),
    MIRAC("Miraç Kandili", true, R.string.religious_mirac, R.drawable.islamic_day_3),
    BERAT("Berat Kandili", true, R.string.religious_berat, R.drawable.islamic_day_4),
    RAMADAN("Ramazan Başlangıcı", false, R.string.religious_ramadan, R.drawable.islamic_day_5),
    QADR("Kadir Gecesi", true, R.string.religious_qadr, R.drawable.islamic_day_6),
    EID_AL_FITR("Ramazan Bayramı", false, R.string.religious_eid_al_fitr, R.drawable.islamic_day_7),
    EID_AL_ADHA("Kurban Bayramı", false, R.string.religious_eid_al_adha, R.drawable.islamic_day_8),
    HIJRI_NEW_YEAR("Hicri Yılbaşı", false, R.string.religious_new_year, R.drawable.islamic_day_9),
    ASHURA("Aşure Günü", false, R.string.religious_ashura, R.drawable.islamic_day_11),
    MAWLID("Mevlid Kandili", true, R.string.religious_mawlid, R.drawable.islamic_day_10);

    private final String key;
    /** Günü ertesi güne bağlayan gece mi */
    final boolean night;
    @StringRes
    final int nameRes;
    @DrawableRes
    final int imageRes;

    ReligiousDayType(String key, boolean night, @StringRes int nameRes, @DrawableRes int imageRes) {
        this.key = key;
        this.night = night;
        this.nameRes = nameRes;
        this.imageRes = imageRes;
    }

    /** Bayram günleri ("Ramazan Bayramı (2. Gün)", "… Arefesi") bayramın kendisine eşlenir. */
    @Nullable
    static ReligiousDayType of(@NonNull String name) {
        for (ReligiousDayType type : values()) {
            if (name.equals(type.key) || (type.isEid() && name.startsWith(type.key + " "))) {
                return type;
            }
        }
        return null;
    }

    boolean isEid() {
        return this == EID_AL_FITR || this == EID_AL_ADHA;
    }
}
