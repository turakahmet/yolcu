package com.islamyolu.app.zekat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.islamyolu.app.R;

import java.util.ArrayList;
import java.util.List;

/**
 * Varlık ve borçların ölçüldüğü birimler: lira, döviz, altın ve gümüş.
 * Adlar (name()) veritabanında ve yedek dosyasında saklanır; değiştirilmez.
 */
public enum ZekatUnit {
    TRY(Kind.LIRA, Measure.AMOUNT, R.string.zekat_unit_try),

    USD(Kind.CURRENCY, Measure.AMOUNT, R.string.zekat_unit_usd, "USD"),
    EUR(Kind.CURRENCY, Measure.AMOUNT, R.string.zekat_unit_eur, "EUR"),
    GBP(Kind.CURRENCY, Measure.AMOUNT, R.string.zekat_unit_gbp, "GBP"),
    CHF(Kind.CURRENCY, Measure.AMOUNT, R.string.zekat_unit_chf, "CHF"),
    SAR(Kind.CURRENCY, Measure.AMOUNT, R.string.zekat_unit_sar, "SAR"),
    AED(Kind.CURRENCY, Measure.AMOUNT, R.string.zekat_unit_aed, "AED"),
    KWD(Kind.CURRENCY, Measure.AMOUNT, R.string.zekat_unit_kwd, "KWD"),
    AZN(Kind.CURRENCY, Measure.AMOUNT, R.string.zekat_unit_azn, "AZN"),
    AUD(Kind.CURRENCY, Measure.AMOUNT, R.string.zekat_unit_aud, "AUD"),
    CAD(Kind.CURRENCY, Measure.AMOUNT, R.string.zekat_unit_cad, "CAD"),
    JPY(Kind.CURRENCY, Measure.AMOUNT, R.string.zekat_unit_jpy, "JPY"),
    CNY(Kind.CURRENCY, Measure.AMOUNT, R.string.zekat_unit_cny, "CNY"),
    RUB(Kind.CURRENCY, Measure.AMOUNT, R.string.zekat_unit_rub, "RUB"),
    RON(Kind.CURRENCY, Measure.AMOUNT, R.string.zekat_unit_ron, "RON"),

    GOLD_24(Kind.GOLD, Measure.GRAM, R.string.zekat_unit_gold24, "GA", "PGA"),
    GOLD_22_BRACELET(Kind.GOLD, Measure.GRAM, R.string.zekat_unit_bracelet, "PB"),
    GOLD_22(Kind.GOLD, Measure.GRAM, R.string.zekat_unit_gold22, "B_T"),
    GOLD_18(Kind.GOLD, Measure.GRAM, R.string.zekat_unit_gold18, "18", "P18"),
    GOLD_14(Kind.GOLD, Measure.GRAM, R.string.zekat_unit_gold14, "14", "P14"),
    GOLD_8(Kind.GOLD, Measure.GRAM, R.string.zekat_unit_gold8, "8"),
    GOLD_QUARTER(Kind.GOLD, Measure.PIECE, R.string.zekat_unit_quarter, "C", "PC"),
    GOLD_HALF(Kind.GOLD, Measure.PIECE, R.string.zekat_unit_half, "Y", "PY"),
    GOLD_FULL(Kind.GOLD, Measure.PIECE, R.string.zekat_unit_full, "T", "PT"),
    GOLD_REPUBLIC(Kind.GOLD, Measure.PIECE, R.string.zekat_unit_republic, "PA", "A_T"),
    GOLD_GREMSE(Kind.GOLD, Measure.PIECE, R.string.zekat_unit_gremse, "G", "PG"),
    GOLD_ATA_FIVE(Kind.GOLD, Measure.PIECE, R.string.zekat_unit_ata_five, "A5", "PA5"),
    GOLD_RESAT(Kind.GOLD, Measure.PIECE, R.string.zekat_unit_resat, "R", "PR"),
    GOLD_HAMIT(Kind.GOLD, Measure.PIECE, R.string.zekat_unit_hamit, "H", "PH"),

    SILVER(Kind.SILVER, Measure.GRAM, R.string.zekat_unit_silver, "AG_T");

    public enum Kind {LIRA, CURRENCY, GOLD, SILVER}

    public enum Measure {AMOUNT, GRAM, PIECE}

    /** Nisabın hesaplandığı birim */
    public static final ZekatUnit NISAB = GOLD_24;

    public final Kind kind;
    public final Measure measure;
    @StringRes
    public final int nameRes;
    /** Altınkaynak'taki kodlar; ilk bulunan kullanılır */
    final String[] serviceCodes;

    ZekatUnit(Kind kind, Measure measure, @StringRes int nameRes, String... serviceCodes) {
        this.kind = kind;
        this.measure = measure;
        this.nameRes = nameRes;
        this.serviceCodes = serviceCodes;
    }

    @NonNull
    static List<ZekatUnit> of(@NonNull Kind... kinds) {
        List<ZekatUnit> units = new ArrayList<>();
        for (Kind kind : kinds) {
            for (ZekatUnit unit : values()) {
                if (unit.kind == kind) {
                    units.add(unit);
                }
            }
        }
        return units;
    }

    @Nullable
    static ZekatUnit find(@Nullable String name) {
        for (ZekatUnit unit : values()) {
            if (unit.name().equals(name)) {
                return unit;
            }
        }
        return null;
    }
}
