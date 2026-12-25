package com.islamyolu.app.zekat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.islamyolu.app.zekat.db.ZekatPriceEntity;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Bilinen birim fiyatları (₺, alış). */
public final class ZekatPrices {

    private final Map<ZekatUnit, BigDecimal> prices = new EnumMap<>(ZekatUnit.class);
    /** Nisapta kullanılan gram altın fiyatının zamanı ve kaynağı */
    public final long goldUpdatedAt;
    public final boolean goldManual;

    ZekatPrices(@NonNull List<ZekatPriceEntity> rows) {
        long updatedAt = 0;
        boolean manual = false;
        for (ZekatPriceEntity row : rows) {
            ZekatUnit unit = ZekatUnit.find(row.unit);
            BigDecimal price = ZekatNumbers.stored(row.price);
            if (unit == null || price == null || price.signum() <= 0) {
                continue;
            }
            prices.put(unit, price);
            if (unit == ZekatUnit.NISAB) {
                updatedAt = row.updatedAt;
                manual = row.manual;
            }
        }
        goldUpdatedAt = updatedAt;
        goldManual = manual;
    }

    /** Fiyat bilinmiyorsa null. */
    @Nullable
    public BigDecimal of(@NonNull ZekatUnit unit) {
        return unit == ZekatUnit.TRY ? BigDecimal.ONE : prices.get(unit);
    }

    /** Nisap (80,18 gr altın); gram altın fiyatı yoksa null. */
    @Nullable
    public BigDecimal nisab() {
        BigDecimal gold = of(ZekatUnit.NISAB);
        return gold == null ? null : ZekatCalculator.nisab(gold);
    }
}
