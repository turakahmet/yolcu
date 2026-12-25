package com.islamyolu.app.zekat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.islamyolu.app.zekat.db.ZekatItemEntity;
import com.islamyolu.app.zekat.db.ZekatRecord;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Zekât kayıtlarının yedek dosyası (JSON). Okurken her alan doğrulanır; bozuk dosya reddedilir. */
final class ZekatBackup {

    static final int MAX_NAME = 60;
    static final int MAX_NOTE = 80;
    private static final String TYPE = "islam-yolu-zekat";
    private static final int VERSION = 1;
    private static final int MAX_RECORDS = 200;
    private static final int MAX_ITEMS = 500;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private ZekatBackup() {
    }

    @NonNull
    static String write(@NonNull List<ZekatRecord> records) {
        FileData file = new FileData();
        file.type = TYPE;
        file.version = VERSION;
        file.records = new ArrayList<>();
        for (ZekatRecord record : records) {
            file.records.add(toData(record));
        }
        return GSON.toJson(file);
    }

    /** İki kayıt aynı mı (ad, yıl türü ve kalemler)? Aynı yedek iki kez alınırsa kayıt çoğalmaz. */
    static boolean same(@NonNull ZekatRecord first, @NonNull ZekatRecord second) {
        return GSON.toJson(toData(first)).equals(GSON.toJson(toData(second)));
    }

    @NonNull
    static List<ZekatRecord> read(@NonNull String json) throws IOException {
        FileData file;
        try {
            file = GSON.fromJson(json, FileData.class);
        } catch (JsonParseException e) {
            throw new IOException("Yedek dosyası okunamadı", e);
        }
        if (file == null || !TYPE.equals(file.type) || file.version != VERSION || file.records == null
                || file.records.isEmpty() || file.records.size() > MAX_RECORDS) {
            throw new IOException("Dosya zekât yedeği değil");
        }
        List<ZekatRecord> records = new ArrayList<>();
        for (RecordData data : file.records) {
            records.add(fromData(data));
        }
        return records;
    }

    private static RecordData toData(ZekatRecord record) {
        RecordData data = new RecordData();
        data.name = record.info.name;
        data.solarYear = record.info.solarYear;
        data.items = new ArrayList<>();
        for (ZekatItemEntity item : record.items) {
            ItemData row = new ItemData();
            row.debt = item.debt;
            row.category = item.category;
            row.unit = item.unit;
            row.quantity = item.quantity;
            row.manualPrice = item.manualPrice;
            row.note = item.note;
            row.irrigated = item.irrigated;
            data.items.add(row);
        }
        return data;
    }

    private static ZekatRecord fromData(@Nullable RecordData data) throws IOException {
        if (data == null || data.name == null || data.name.trim().isEmpty() || data.items == null
                || data.items.size() > MAX_ITEMS) {
            throw new IOException("Yedekte eksik kayıt var");
        }
        ZekatRecord record = new ZekatRecord();
        record.info.name = limit(data.name.trim(), MAX_NAME);
        record.info.solarYear = data.solarYear;
        for (ItemData row : data.items) {
            ZekatCategory category = row == null ? null : ZekatCategory.find(row.category);
            ZekatUnit unit = row == null ? null : ZekatUnit.find(row.unit);
            if (category == null || unit == null || !category.units().contains(unit)
                    || (row.debt && !category.debt) || ZekatNumbers.stored(row.quantity) == null
                    || (row.manualPrice != null && ZekatNumbers.stored(row.manualPrice) == null)) {
                throw new IOException("Yedekte geçersiz kalem var");
            }
            ZekatItemEntity item = new ZekatItemEntity();
            item.debt = row.debt;
            item.category = category.name();
            item.unit = unit.name();
            item.quantity = row.quantity;
            item.manualPrice = row.manualPrice;
            item.note = row.note == null ? null : limit(row.note, MAX_NOTE);
            item.irrigated = row.irrigated;
            record.items.add(item);
        }
        return record;
    }

    private static String limit(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max);
    }

    private static final class FileData {
        String type;
        int version;
        List<RecordData> records;
    }

    private static final class RecordData {
        String name;
        boolean solarYear;
        List<ItemData> items;
    }

    private static final class ItemData {
        boolean debt;
        String category;
        String unit;
        String quantity;
        String manualPrice;
        String note;
        boolean irrigated;
    }
}
