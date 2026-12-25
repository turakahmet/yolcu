package com.islamyolu.app.zekat;

import android.content.Context;

import androidx.annotation.NonNull;

import com.islamyolu.app.R;
import com.islamyolu.app.zekat.db.ZekatItemEntity;
import com.islamyolu.app.zekat.db.ZekatRecord;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Zekât ekranlarında, PDF'te ve paylaşımda ortak yazılar. */
final class ZekatText {

    /** Bundan eski fiyat "eski" diye işaretlenir */
    static final long STALE_MS = 24 * 60 * 60 * 1000L;

    private final Context context;

    ZekatText(@NonNull Context context) {
        this.context = context;
    }

    @NonNull
    String itemTitle(@NonNull ZekatItemEntity item) {
        ZekatCategory category = ZekatCategory.find(item.category);
        ZekatUnit unit = ZekatUnit.find(item.unit);
        if (category == null || unit == null) {
            return "—";
        }
        // Döviz ve altında birimin adı ("Çeyrek altın"), diğerlerinde türün adı ("Alacak") öne çıkar
        return context.getString(category.kinds.length == 1 && category.units().size() > 1
                ? unit.nameRes : category.nameRes);
    }

    /** Ör. "45 gr × 5.514 ₺ · Düğün takıları". */
    @NonNull
    String itemDetail(@NonNull ZekatItemEntity item, @NonNull ZekatPrices prices) {
        StringBuilder text = new StringBuilder();
        ZekatUnit unit = ZekatUnit.find(item.unit);
        ZekatCategory category = ZekatCategory.find(item.category);
        if (unit != null && unit != ZekatUnit.TRY) {
            if (category != null && category.kinds.length > 1) {
                text.append(context.getString(unit.nameRes)).append(" · ");
            }
            BigDecimal quantity = ZekatNumbers.stored(item.quantity);
            BigDecimal price = ZekatCalculator.price(item, prices);
            text.append(quantity(unit, quantity == null ? BigDecimal.ZERO : quantity)).append(" × ")
                    .append(price == null ? context.getString(R.string.zekat_no_price)
                            : ZekatNumbers.plain(price) + " ₺");
        } else if (category == ZekatCategory.CROP) {
            text.append(context.getString(item.irrigated ? R.string.zekat_crop_irrigated : R.string.zekat_crop_rain));
        }
        if (item.note != null && !item.note.isEmpty()) {
            if (text.length() > 0) {
                text.append(" · ");
            }
            text.append(item.note);
        }
        return text.toString();
    }

    private String quantity(ZekatUnit unit, BigDecimal quantity) {
        String amount = ZekatNumbers.plain(quantity);
        switch (unit.measure) {
            case GRAM:
                return context.getString(R.string.zekat_quantity_gram, amount);
            case PIECE:
                return context.getString(R.string.zekat_quantity_piece, amount);
            default:
                return amount;
        }
    }

    @NonNull
    String counts(@NonNull ZekatCalculator.Result result) {
        String assets = context.getResources().getQuantityString(R.plurals.zekat_assets_count,
                result.assetCount, result.assetCount);
        return result.debtCount == 0 ? assets : assets + ", " + context.getResources()
                .getQuantityString(R.plurals.zekat_debts_count, result.debtCount, result.debtCount);
    }

    @NonNull
    String rate(boolean solarYear) {
        return context.getString(solarYear ? R.string.zekat_rate_solar : R.string.zekat_rate_lunar);
    }

    /** Nisaba göre durum: aşan ya da eksik tutar. */
    @NonNull
    String nisabStatus(@NonNull ZekatCalculator.Result result) {
        if (result.nisab == null) {
            return context.getString(R.string.zekat_nisab_unknown);
        }
        return context.getString(result.due ? R.string.zekat_above_nisab : R.string.zekat_below_nisab,
                ZekatNumbers.money(result.net.subtract(result.nisab).abs()));
    }

    @NonNull
    String day(long millis) {
        ZonedDateTime time = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault());
        LocalDate today = LocalDate.now();
        if (time.toLocalDate().equals(today)) {
            return context.getString(R.string.zekat_today);
        }
        return time.format(DateTimeFormatter.ofPattern(
                time.getYear() == today.getYear() ? "d MMMM" : "d MMMM yyyy", locale()));
    }

    @NonNull
    String dateTime(long millis) {
        return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("d MMMM yyyy HH:mm", locale()));
    }

    private Locale locale() {
        return context.getResources().getConfiguration().getLocales().get(0);
    }

    /** Paylaşılan yazı. @param full kalemlerin dökümü de eklenir */
    @NonNull
    String share(@NonNull ZekatRecord record, @NonNull ZekatPrices prices, boolean full) {
        ZekatCalculator.Result result = ZekatCalculator.calculate(record, prices);
        StringBuilder text = new StringBuilder();
        line(text, context.getString(R.string.zekat_share_title));
        line(text, dateTime(System.currentTimeMillis()));
        if (full) {
            line(text, "");
            line(text, record.info.name);
            section(text, record, prices, false, R.string.zekat_assets);
            section(text, record, prices, true, R.string.zekat_debts);
            line(text, "");
            line(text, context.getString(R.string.zekat_net) + ": " + ZekatNumbers.money(result.net));
            if (result.nisab != null) {
                line(text, context.getString(R.string.zekat_nisab) + ": " + ZekatNumbers.money(result.nisab));
            }
        }
        line(text, "");
        line(text, context.getString(R.string.zekat_due_with_rate, rate(record.info.solarYear)) + ": "
                + ZekatNumbers.money(result.zekat));
        if (result.cropDue.signum() > 0) {
            line(text, context.getString(R.string.zekat_crop_due) + ": " + ZekatNumbers.money(result.cropDue));
        }
        if (result.nisab == null || !result.due) {
            line(text, nisabStatus(result));
        }
        line(text, "");
        text.append(context.getString(R.string.zekat_disclaimer_short));
        return text.toString();
    }

    private void section(StringBuilder text, ZekatRecord record, ZekatPrices prices, boolean debt, int title) {
        boolean first = true;
        for (ZekatItemEntity item : record.items) {
            if (item.debt != debt) {
                continue;
            }
            if (first) {
                line(text, "");
                line(text, context.getString(title));
                first = false;
            }
            String detail = itemDetail(item, prices);
            line(text, "• " + itemTitle(item) + (detail.isEmpty() ? "" : " (" + detail + ")") + ": " + value(item, prices));
        }
    }

    @NonNull
    String value(@NonNull ZekatItemEntity item, @NonNull ZekatPrices prices) {
        BigDecimal value = ZekatCalculator.value(item, prices);
        return value == null ? "—" : (item.debt ? "−" : "") + ZekatNumbers.money(value);
    }

    private static void line(StringBuilder text, String line) {
        text.append(line).append('\n');
    }
}
