package com.islamyolu.app.zekat;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.islamyolu.app.IslamYoluApplication;
import com.islamyolu.app.Utils.AppLogger;
import com.islamyolu.app.zekat.db.ZekatDao;
import com.islamyolu.app.zekat.db.ZekatItemEntity;
import com.islamyolu.app.zekat.db.ZekatPriceEntity;
import com.islamyolu.app.zekat.db.ZekatRecord;
import com.islamyolu.app.zekat.db.ZekatRecordEntity;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Zekât kayıtları ve fiyatların tek giriş noktası. Kayıtlar yalnızca cihazdaki Room veritabanında
 * tutulur; ağdan yalnızca fiyatlar okunur.
 */
public final class ZekatRepository {

    public enum PriceState {IDLE, LOADING, FAILED}

    private static final String TAG = "ZekatRepository";
    /** Servise bundan sık gidilmez */
    private static final long REFRESH_MS = 30 * 60 * 1000L;

    private final ZekatDao dao;
    private final ZekatPriceService service = new ZekatPriceService();
    private final ExecutorService disk = Executors.newSingleThreadExecutor();
    /** Yavaş ağ, kayıt işlemlerini bekletmesin */
    private final ExecutorService network = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final AtomicBoolean refreshing = new AtomicBoolean();
    private final MutableLiveData<PriceState> priceState = new MutableLiveData<>(PriceState.IDLE);

    public ZekatRepository(@NonNull ZekatDao dao) {
        this.dao = dao;
    }

    @NonNull
    public static ZekatRepository from(@NonNull Context context) {
        return IslamYoluApplication.from(context).getZekatRepository();
    }

    @NonNull
    LiveData<List<ZekatRecord>> observeRecords() {
        return dao.observeRecords();
    }

    /** Kayıt silinince null gelir. */
    @NonNull
    LiveData<ZekatRecord> observeRecord(long id) {
        return Transformations.map(dao.observeRecord(id), ZekatRepository::sorted);
    }

    @NonNull
    LiveData<ZekatPrices> observePrices() {
        return Transformations.map(dao.observePrices(), ZekatPrices::new);
    }

    @NonNull
    LiveData<PriceState> observePriceState() {
        return priceState;
    }

    /** @param force kullanıcı istediğinde bekleme süresine bakılmaz */
    void refreshPrices(boolean force) {
        if (!refreshing.compareAndSet(false, true)) {
            return;
        }
        network.execute(() -> {
            PriceState result = PriceState.IDLE;
            try {
                long now = System.currentTimeMillis();
                long age = now - dao.lastServiceUpdate();
                if (force || age < 0 || age > REFRESH_MS) {
                    priceState.postValue(PriceState.LOADING);
                    dao.putPrices(rows(service.fetch(), now));
                }
            } catch (IOException e) {
                AppLogger.error(TAG, "Fiyatlar alınamadı", e);
                result = PriceState.FAILED;
            }
            refreshing.set(false);
            priceState.postValue(result);
        });
    }

    private static List<ZekatPriceEntity> rows(Map<ZekatUnit, BigDecimal> prices, long now) {
        List<ZekatPriceEntity> rows = new ArrayList<>();
        for (Map.Entry<ZekatUnit, BigDecimal> price : prices.entrySet()) {
            rows.add(row(price.getKey(), price.getValue(), now, false));
        }
        return rows;
    }

    private static ZekatPriceEntity row(ZekatUnit unit, BigDecimal price, long now, boolean manual) {
        ZekatPriceEntity row = new ZekatPriceEntity();
        row.unit = unit.name();
        row.price = ZekatNumbers.store(price);
        row.updatedAt = now;
        row.manual = manual;
        return row;
    }

    /** Servis çalışmadığında kullanıcının yazdığı gram altın fiyatı; servis gelince yenilenir. */
    void setManualGold(@NonNull BigDecimal price) {
        disk.execute(() -> dao.putPrices(Collections.singletonList(
                row(ZekatUnit.NISAB, price, System.currentTimeMillis(), true))));
    }

    void create(@NonNull String name, @NonNull Consumer<Long> onCreated) {
        disk.execute(() -> {
            ZekatRecordEntity record = new ZekatRecordEntity();
            record.name = name;
            record.createdAt = System.currentTimeMillis();
            record.updatedAt = record.createdAt;
            long id = dao.insertRecord(record);
            main.post(() -> onCreated.accept(id));
        });
    }

    void rename(long id, @NonNull String name) {
        disk.execute(() -> dao.rename(id, name, System.currentTimeMillis()));
    }

    void setSolarYear(long id, boolean solar) {
        disk.execute(() -> dao.setSolarYear(id, solar, System.currentTimeMillis()));
    }

    void delete(long id) {
        disk.execute(() -> dao.deleteRecord(id));
    }

    void duplicate(long id, @NonNull String name, @NonNull Consumer<Long> onCreated) {
        disk.execute(() -> {
            ZekatRecord source = sorted(dao.record(id));
            if (source != null) {
                source.info.name = name;
                long copy = dao.insertCopy(source, System.currentTimeMillis());
                main.post(() -> onCreated.accept(copy));
            }
        });
    }

    void saveItem(@NonNull ZekatItemEntity item) {
        disk.execute(() -> dao.saveItem(item, System.currentTimeMillis()));
    }

    void deleteItem(@NonNull ZekatItemEntity item) {
        disk.execute(() -> dao.removeItem(item, System.currentTimeMillis()));
    }

    /** Diskte çalışan iş (PDF ve yedek dosyası); sonuç ana iş parçacığında verilir. */
    void runOnDisk(@NonNull DiskWork work, @NonNull Consumer<Boolean> onDone) {
        disk.execute(() -> {
            boolean done = false;
            try {
                work.run();
                done = true;
            } catch (IOException | RuntimeException e) {
                AppLogger.error(TAG, "Dosya işlemi tamamlanamadı", e);
            }
            boolean result = done;
            main.post(() -> onDone.accept(result));
        });
    }

    /** {@link #runOnDisk} içinde çağrılır. */
    @NonNull
    String exportAll() {
        List<ZekatRecord> records = dao.records();
        for (ZekatRecord record : records) {
            sorted(record);
        }
        return ZekatBackup.write(records);
    }

    /**
     * {@link #runOnDisk} içinde çağrılır. Dosyadaki kayıtları ekler; aynısı zaten varsa atlar.
     *
     * @return eklenen kayıt sayısı
     */
    int importAll(@NonNull String json) throws IOException {
        List<ZekatRecord> incoming = ZekatBackup.read(json);
        List<ZekatRecord> existing = dao.records();
        for (ZekatRecord record : existing) {
            sorted(record);
        }
        int added = 0;
        long now = System.currentTimeMillis();
        for (ZekatRecord record : incoming) {
            boolean known = false;
            for (ZekatRecord current : existing) {
                known |= ZekatBackup.same(current, record);
            }
            if (!known) {
                dao.insertCopy(record, now);
                added++;
            }
        }
        return added;
    }

    interface DiskWork {
        void run() throws IOException;
    }

    /** Kalemler eklenme sırasıyla. */
    @Nullable
    private static ZekatRecord sorted(@Nullable ZekatRecord record) {
        if (record != null) {
            record.items.sort((a, b) -> Long.compare(a.id, b.id));
        }
        return record;
    }
}
