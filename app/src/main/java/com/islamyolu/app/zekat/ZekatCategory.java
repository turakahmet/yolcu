package com.islamyolu.app.zekat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.islamyolu.app.R;
import com.islamyolu.app.zekat.ZekatUnit.Kind;

import java.util.ArrayList;
import java.util.List;

/**
 * Varlık türleri (TDV hesaplayıcısındaki başlıklar) ve borç türleri.
 * Adlar (name()) veritabanında ve yedek dosyasında saklanır; değiştirilmez.
 */
public enum ZekatCategory {
    CASH(R.string.zekat_category_cash, R.string.zekat_hint_cash, true, Kind.LIRA),
    CURRENCY(R.string.zekat_category_currency, R.string.zekat_hint_currency, true, Kind.CURRENCY),
    GOLD(R.string.zekat_category_gold, R.string.zekat_hint_gold, true, Kind.GOLD),
    SILVER(R.string.zekat_category_silver, R.string.zekat_hint_silver, true, Kind.SILVER),
    TRADE(R.string.zekat_category_trade, R.string.zekat_hint_trade, false, Kind.LIRA, Kind.CURRENCY),
    RECEIVABLE(R.string.zekat_category_receivable, R.string.zekat_hint_receivable, false,
            Kind.LIRA, Kind.CURRENCY, Kind.GOLD, Kind.SILVER),
    SECURITIES(R.string.zekat_category_securities, R.string.zekat_hint_securities, false,
            Kind.LIRA, Kind.CURRENCY),
    /** Toprak mahsulü: nisaba ve borca karışmaz, öşrü ayrıca hesaplanır */
    CROP(R.string.zekat_category_crop, R.string.zekat_hint_crop, false, Kind.LIRA);

    @StringRes
    public final int nameRes;
    @StringRes
    final int hintRes;
    /** Borç olarak da eklenebilir mi */
    final boolean debt;
    final Kind[] kinds;

    ZekatCategory(@StringRes int nameRes, @StringRes int hintRes, boolean debt, Kind... kinds) {
        this.nameRes = nameRes;
        this.hintRes = hintRes;
        this.debt = debt;
        this.kinds = kinds;
    }

    @NonNull
    List<ZekatUnit> units() {
        return ZekatUnit.of(kinds);
    }

    @NonNull
    static List<ZekatCategory> available(boolean debt) {
        List<ZekatCategory> categories = new ArrayList<>();
        for (ZekatCategory category : values()) {
            if (!debt || category.debt) {
                categories.add(category);
            }
        }
        return categories;
    }

    @Nullable
    static ZekatCategory find(@Nullable String name) {
        for (ZekatCategory category : values()) {
            if (category.name().equals(name)) {
                return category;
            }
        }
        return null;
    }
}
