package com.islamyolu.app.zekat;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.islamyolu.app.zekat.db.ZekatItemEntity;
import com.islamyolu.app.zekat.db.ZekatPriceEntity;
import com.islamyolu.app.zekat.db.ZekatRecord;

import org.junit.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class ZekatTest {

    private static ZekatPrices prices(Object... unitAndPrice) {
        List<ZekatPriceEntity> rows = new ArrayList<>();
        for (int i = 0; i < unitAndPrice.length; i += 2) {
            ZekatPriceEntity row = new ZekatPriceEntity();
            row.unit = ((ZekatUnit) unitAndPrice[i]).name();
            row.price = (String) unitAndPrice[i + 1];
            rows.add(row);
        }
        return new ZekatPrices(rows);
    }

    private static ZekatItemEntity item(boolean debt, ZekatCategory category, ZekatUnit unit, String quantity) {
        ZekatItemEntity item = new ZekatItemEntity();
        item.debt = debt;
        item.category = category.name();
        item.unit = unit.name();
        item.quantity = quantity;
        return item;
    }

    private static ZekatRecord record(ZekatItemEntity... items) {
        ZekatRecord record = new ZekatRecord();
        record.info.name = "Deneme";
        Collections.addAll(record.items, items);
        return record;
    }

    private static final ZekatPrices TODAY = prices(ZekatUnit.GOLD_24, "6017",
            ZekatUnit.GOLD_22_BRACELET, "5514", ZekatUnit.GOLD_QUARTER, "9829", ZekatUnit.USD, "51.364");

    /** Onaylanan tasarımdaki örnek hesap. */
    @Test
    public void debtsAreDeductedAndRateApplied() {
        ZekatRecord record = record(
                item(false, ZekatCategory.CASH, ZekatUnit.TRY, "250000"),
                item(false, ZekatCategory.GOLD, ZekatUnit.GOLD_22_BRACELET, "45"),
                item(false, ZekatCategory.CURRENCY, ZekatUnit.USD, "3000"),
                item(false, ZekatCategory.RECEIVABLE, ZekatUnit.TRY, "40000"),
                item(true, ZekatCategory.CASH, ZekatUnit.TRY, "60000"),
                item(true, ZekatCategory.GOLD, ZekatUnit.GOLD_QUARTER, "5"));
        ZekatCalculator.Result result = ZekatCalculator.calculate(record, TODAY);
        assertEquals("482443.06", result.nisab.toPlainString());
        assertEquals("692222.00", result.assets.toPlainString());
        assertEquals("109145.00", result.debts.toPlainString());
        assertEquals("583077.00", result.net.toPlainString());
        assertEquals("14576.93", result.zekat.toPlainString());
    }

    /** TDV hesaplayıcısının 1.000.000 ₺ için verdiği sonuçlar. */
    @Test
    public void lunarAndSolarRatesMatchTdv() {
        ZekatRecord record = record(item(false, ZekatCategory.CASH, ZekatUnit.TRY, "1000000"));
        assertEquals("25000.00", ZekatCalculator.calculate(record, TODAY).zekat.toPlainString());
        record.info.solarYear = true;
        assertEquals("25770.00", ZekatCalculator.calculate(record, TODAY).zekat.toPlainString());
    }

    @Test
    public void nisabBoundary() {
        assertTrue(ZekatCalculator.calculate(
                record(item(false, ZekatCategory.CASH, ZekatUnit.TRY, "482443.06")), TODAY).due);
        ZekatCalculator.Result below = ZekatCalculator.calculate(
                record(item(false, ZekatCategory.CASH, ZekatUnit.TRY, "482443.05")), TODAY);
        assertFalse(below.due);
        assertEquals(0, below.total().signum());
    }

    /** Eski sürümde altın fiyatı gelmeden her tutara zekât çıkıyordu. */
    @Test
    public void noZekatWithoutGoldPrice() {
        ZekatCalculator.Result result = ZekatCalculator.calculate(
                record(item(false, ZekatCategory.CASH, ZekatUnit.TRY, "1000000")), prices());
        assertNull(result.nisab);
        assertFalse(result.due);
        assertEquals(0, result.total().signum());
    }

    @Test
    public void missingPriceIsCountedAndManualPriceUsed() {
        ZekatItemEntity silver = item(false, ZekatCategory.SILVER, ZekatUnit.SILVER, "100");
        assertEquals(1, ZekatCalculator.calculate(record(silver), TODAY).missing);
        silver.manualPrice = "67.13";
        ZekatCalculator.Result result = ZekatCalculator.calculate(record(silver), TODAY);
        assertEquals(0, result.missing);
        assertEquals("6713.00", result.assets.toPlainString());
    }

    @Test
    public void cropIsSeparateFromNisabAndDebts() {
        ZekatItemEntity rain = item(false, ZekatCategory.CROP, ZekatUnit.TRY, "100000");
        ZekatItemEntity irrigated = item(false, ZekatCategory.CROP, ZekatUnit.TRY, "100000");
        irrigated.irrigated = true;
        ZekatCalculator.Result result = ZekatCalculator.calculate(record(rain, irrigated,
                item(true, ZekatCategory.CASH, ZekatUnit.TRY, "500000")), TODAY);
        assertFalse(result.due);
        assertEquals("0.00", result.net.toPlainString());
        assertEquals("15000.00", result.total().toPlainString());
    }

    @Test
    public void servicePricesAreRead() throws IOException {
        Map<ZekatUnit, BigDecimal> prices = ZekatPriceService.toUnits(ZekatPriceService.parse("["
                + "{\"Kod\":\"GA\",\"Aciklama\":\"Gram Altın\",\"Alis\":\"6.017\",\"Satis\":\"6.127\"},"
                + "{\"Kod\":\"PC\",\"Alis\":\"9.829\"},{\"Kod\":\"AG_T\",\"Alis\":\"67,13\"},"
                + "{\"Kod\":\"JPY\",\"Alis\":\"0,3128\"},{\"Kod\":\"USD\",\"Alis\":\"\"},{\"Kod\":\"EUR\"}]"));
        assertEquals("6017", prices.get(ZekatUnit.GOLD_24).toPlainString());
        assertEquals("9829", prices.get(ZekatUnit.GOLD_QUARTER).toPlainString());
        assertEquals("67.13", prices.get(ZekatUnit.SILVER).toPlainString());
        assertEquals("0.3128", prices.get(ZekatUnit.JPY).toPlainString());
        assertFalse(prices.containsKey(ZekatUnit.USD));
        assertFalse(prices.containsKey(ZekatUnit.EUR));
        try {
            ZekatPriceService.parse("<html>bakım</html>");
            fail();
        } catch (IOException expected) {
            // beklenen
        }
    }

    @Test
    public void numbersAreGroupedWhileTyping() {
        assertEquals("1.250", ZekatNumbers.regroup("1250"));
        assertEquals("1.250.000,5", ZekatNumbers.regroup("1.250000,5"));
        assertEquals("0,", ZekatNumbers.regroup(","));
        assertEquals("12,3456", ZekatNumbers.regroup("012,34567"));
        assertEquals("", ZekatNumbers.regroup(""));
        assertEquals(new BigDecimal("1250.5"), ZekatNumbers.parse("1.250,5"));
        assertNull(ZekatNumbers.parse(""));
        assertNull(ZekatNumbers.stored("1E999999999"));
        assertEquals("1.250,50 ₺", ZekatNumbers.money(new BigDecimal("1250.5")));
        assertEquals("51,364", ZekatNumbers.plain(new BigDecimal("51.3640")));
    }

    @Test
    public void backupRoundTripAndValidation() throws IOException {
        ZekatItemEntity gold = item(false, ZekatCategory.GOLD, ZekatUnit.GOLD_22_BRACELET, "45.5");
        gold.note = "Düğün takıları";
        gold.manualPrice = "5500";
        ZekatRecord record = record(gold, item(true, ZekatCategory.CASH, ZekatUnit.TRY, "60000"));
        record.info.solarYear = true;
        String json = ZekatBackup.write(Collections.singletonList(record));
        List<ZekatRecord> read = ZekatBackup.read(json);
        assertEquals(1, read.size());
        assertTrue(ZekatBackup.same(record, read.get(0)));
        for (String broken : new String[]{"", "{}", "bozuk", json.replace("45.5", "1E99"),
                json.replace("GOLD_22_BRACELET", "TRY"), json.replace("islam-yolu-zekat", "baska")}) {
            try {
                ZekatBackup.read(broken);
                fail(broken);
            } catch (IOException expected) {
                // beklenen
            }
        }
    }
}
