package com.islamyolu.app.zekat.db;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Transaction;

import java.util.List;

@Dao
public abstract class ZekatDao {

    @Transaction
    @Query("SELECT * FROM zekat_record ORDER BY updatedAt DESC, id DESC")
    public abstract LiveData<List<ZekatRecord>> observeRecords();

    @Transaction
    @Query("SELECT * FROM zekat_record WHERE id = :id")
    public abstract LiveData<ZekatRecord> observeRecord(long id);

    @Transaction
    @Query("SELECT * FROM zekat_record ORDER BY id")
    public abstract List<ZekatRecord> records();

    @Transaction
    @Query("SELECT * FROM zekat_record WHERE id = :id")
    public abstract ZekatRecord record(long id);

    @Insert
    public abstract long insertRecord(ZekatRecordEntity record);

    @Query("UPDATE zekat_record SET name = :name, updatedAt = :now WHERE id = :id")
    public abstract void rename(long id, String name, long now);

    @Query("UPDATE zekat_record SET solarYear = :solar, updatedAt = :now WHERE id = :id")
    public abstract void setSolarYear(long id, boolean solar, long now);

    @Query("UPDATE zekat_record SET updatedAt = :now WHERE id = :id")
    public abstract void touch(long id, long now);

    @Query("DELETE FROM zekat_record WHERE id = :id")
    public abstract void deleteRecord(long id);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public abstract void putItem(ZekatItemEntity item);

    @Query("DELETE FROM zekat_item WHERE id = :id")
    public abstract void deleteItem(long id);

    @Query("SELECT COUNT(*) FROM zekat_record WHERE id = :id")
    public abstract int recordExists(long id);

    @Query("SELECT * FROM zekat_price")
    public abstract LiveData<List<ZekatPriceEntity>> observePrices();

    @Query("SELECT MAX(updatedAt) FROM zekat_price WHERE manual = 0")
    public abstract long lastServiceUpdate();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public abstract void putPrices(List<ZekatPriceEntity> prices);

    /** Kalem ile kaydın "değişti" zamanı birlikte yazılır. */
    @Transaction
    public void saveItem(ZekatItemEntity item, long now) {
        if (recordExists(item.recordId) > 0) {
            putItem(item);
            touch(item.recordId, now);
        }
    }

    @Transaction
    public void removeItem(ZekatItemEntity item, long now) {
        deleteItem(item.id);
        touch(item.recordId, now);
    }

    /** Kaydı kalemleriyle yeni kayıt olarak ekler (kopya ve yedekten alma). */
    @Transaction
    public long insertCopy(ZekatRecord source, long now) {
        ZekatRecordEntity info = new ZekatRecordEntity();
        info.name = source.info.name;
        info.solarYear = source.info.solarYear;
        info.createdAt = now;
        info.updatedAt = now;
        long id = insertRecord(info);
        for (ZekatItemEntity item : source.items) {
            ZekatItemEntity copy = new ZekatItemEntity();
            copy.recordId = id;
            copy.debt = item.debt;
            copy.category = item.category;
            copy.unit = item.unit;
            copy.quantity = item.quantity;
            copy.manualPrice = item.manualPrice;
            copy.note = item.note;
            copy.irrigated = item.irrigated;
            putItem(copy);
        }
        return id;
    }
}
