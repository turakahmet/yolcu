package com.islamyolu.app.zekat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.islamyolu.app.zekat.db.ZekatItemEntity;
import com.islamyolu.app.zekat.db.ZekatRecord;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Zekât hesabı (Türkiye Diyanet Vakfı'nın hesaplayıcısıyla aynı kurallar):
 * varlıklar − borçlar ≥ 80,18 gr altın ise ay yılında %2,5, güneş yılında %2,577.
 * Toprak mahsulünün öşrü (%10 ya da %5) nisaba ve borca karışmadan eklenir.
 */
public final class ZekatCalculator {

    static final BigDecimal NISAB_GRAMS = new BigDecimal("80.18");
    static final BigDecimal LUNAR_RATE = new BigDecimal("0.025");
    static final BigDecimal SOLAR_RATE = new BigDecimal("0.02577");
    private static final BigDecimal CROP_RATE = new BigDecimal("0.10");
    private static final BigDecimal CROP_IRRIGATED_RATE = new BigDecimal("0.05");

    private ZekatCalculator() {
    }

    @NonNull
    static BigDecimal nisab(@NonNull BigDecimal goldGram) {
        return money(goldGram.multiply(NISAB_GRAMS));
    }

    /** Kalemin birim fiyatı: elle yazılan, yoksa bilinen; ikisi de yoksa null. */
    @Nullable
    static BigDecimal price(@NonNull ZekatItemEntity item, @NonNull ZekatPrices prices) {
        ZekatUnit unit = ZekatUnit.find(item.unit);
        if (unit == null) {
            return null;
        }
        BigDecimal manual = unit == ZekatUnit.TRY ? null : ZekatNumbers.stored(item.manualPrice);
        return manual != null && manual.signum() > 0 ? manual : prices.of(unit);
    }

    /** Kalemin lira karşılığı; fiyatı bilinmiyorsa null. */
    @Nullable
    static BigDecimal value(@NonNull ZekatItemEntity item, @NonNull ZekatPrices prices) {
        BigDecimal price = price(item, prices);
        BigDecimal quantity = ZekatNumbers.stored(item.quantity);
        return price == null || quantity == null ? null : money(quantity.multiply(price));
    }

    @NonNull
    public static Result calculate(@NonNull ZekatRecord record, @NonNull ZekatPrices prices) {
        BigDecimal assets = money(BigDecimal.ZERO);
        BigDecimal debts = assets;
        BigDecimal crops = assets;
        BigDecimal cropDue = assets;
        int assetCount = 0;
        int debtCount = 0;
        int missing = 0;
        for (ZekatItemEntity item : record.items) {
            if (item.debt) {
                debtCount++;
            } else {
                assetCount++;
            }
            BigDecimal value = value(item, prices);
            if (value == null) {
                missing++;
            } else if (item.debt) {
                debts = debts.add(value);
            } else if (ZekatCategory.CROP.name().equals(item.category)) {
                crops = crops.add(value);
                cropDue = cropDue.add(money(value.multiply(item.irrigated ? CROP_IRRIGATED_RATE : CROP_RATE)));
            } else {
                assets = assets.add(value);
            }
        }
        BigDecimal net = assets.subtract(debts).max(money(BigDecimal.ZERO));
        BigDecimal nisab = prices.nisab();
        boolean due = nisab != null && net.compareTo(nisab) >= 0;
        BigDecimal zekat = due
                ? money(net.multiply(record.info.solarYear ? SOLAR_RATE : LUNAR_RATE))
                : money(BigDecimal.ZERO);
        return new Result(assets, debts, net, nisab, due, zekat, crops, cropDue, assetCount, debtCount, missing);
    }

    private static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    public static final class Result {
        /** Mahsul dışındaki varlıklar */
        public final BigDecimal assets;
        public final BigDecimal debts;
        public final BigDecimal net;
        /** Altın fiyatı bilinmiyorsa null; o zaman zekât gerekip gerekmediği söylenmez */
        @Nullable
        public final BigDecimal nisab;
        public final boolean due;
        public final BigDecimal zekat;
        public final BigDecimal crops;
        public final BigDecimal cropDue;
        public final int assetCount;
        public final int debtCount;
        /** Fiyatı bilinmediği için hesaba katılamayan kalemler */
        public final int missing;

        Result(BigDecimal assets, BigDecimal debts, BigDecimal net, @Nullable BigDecimal nisab, boolean due,
               BigDecimal zekat, BigDecimal crops, BigDecimal cropDue, int assetCount, int debtCount, int missing) {
            this.assets = assets;
            this.debts = debts;
            this.net = net;
            this.nisab = nisab;
            this.due = due;
            this.zekat = zekat;
            this.crops = crops;
            this.cropDue = cropDue;
            this.assetCount = assetCount;
            this.debtCount = debtCount;
            this.missing = missing;
        }

        /** Verilecek toplam: zekât ve öşür. */
        @NonNull
        public BigDecimal total() {
            return zekat.add(cropDue);
        }
    }
}
