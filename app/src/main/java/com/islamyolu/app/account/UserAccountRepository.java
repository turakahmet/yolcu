package com.islamyolu.app.account;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.islamyolu.app.account.db.UserAccountDao;
import com.islamyolu.app.account.db.UserAccountEntity;
import com.islamyolu.app.preferences.GamePreferences;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

/**
 * Cihazdaki kullanıcının (misafir veya hesap) ve puanının tek giriş noktası.
 * <p>
 * Kaynak Room'daki user_account satırıdır. Oyun ekranları puanı anlık okuduğu için satır bir
 * kez arka planda yüklenip bellekte tutulur: okumalar bellekten, yazmalar sırayla tek bir arka
 * plan thread'inde Room'a yapılır (sıra korunur, ana thread'de veritabanı işi yapılmaz).
 * <p>
 * İlk açılışta satır yoksa eski sürümün SharedPreferences'taki altını taşınır (tek seferlik).
 * Eski değer silinmez; geçiş geri alınabilir kalır. Uygulama sınıfında tek örnek tutulur.
 */
public final class UserAccountRepository {

    private static final String TAG = "UserAccountRepository";
    /** Eski kayıt yok işareti (geçerli altın hiçbir zaman negatif değildir). */
    private static final int NO_LEGACY_GOLD = -1;
    /**
     * Yükleme bitmeden puan istenirse (ör. süreç bir oyun ekranında yeniden başlatıldıysa)
     * beklenecek en uzun süre. Tek satırlık okuma normalde birkaç milisaniye sürer.
     */
    private static final long LOAD_WAIT_MS = 1500;

    private final UserAccountDao dao;
    private final GamePreferences legacyGame;
    private final LongSupplier clock;
    /** Hesaplı kullanıcının puanı değişince çağrılır (buluta eşitleme isteği); misafirde çağrılmaz. */
    @Nullable private final Runnable onPendingChange;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final CountDownLatch loaded = new CountDownLatch(1);
    private final MutableLiveData<Integer> points = new MutableLiveData<>();
    private final MutableLiveData<UserAccountEntity> account = new MutableLiveData<>();
    private final Object lock = new Object();

    /** Bellekteki güncel satır; {@link #lock} ile korunur. */
    private UserAccountEntity current;
    /** Yükleme bitmeden geçici değerle çalışılıyor mu; {@link #lock} ile korunur. */
    private boolean usingFallback;
    /** Geçici değerle çalışılırken yapılan toplam değişiklik; yükleme bitince gerçek puana eklenir. */
    private long fallbackDelta;

    public UserAccountRepository(@NonNull UserAccountDao dao,
                                 @NonNull GamePreferences legacyGame,
                                 @NonNull LongSupplier clock,
                                 @Nullable Runnable onPendingChange) {
        this.dao = dao;
        this.legacyGame = legacyGame;
        this.clock = clock;
        this.onPendingChange = onPendingChange;
        io.execute(this::load);
    }

    /** Güncel puan; ekranlar değişikliği gözlemlemek için kullanabilir. */
    @NonNull
    public LiveData<Integer> observePoints() {
        return points;
    }

    /** Güncel kullanıcı kaydı (misafir/hesap, puan, eşitleme durumu); hesap ekranı gözlemler. */
    @NonNull
    public LiveData<UserAccountEntity> observeAccount() {
        return account;
    }

    /** Güncel kayıt; yükleme bitene kadar bekler. Yalnızca arka plan thread'inde çağrılır. */
    @WorkerThread
    @NonNull
    public UserAccountEntity current() {
        awaitLoadedFully();
        return snapshot();
    }

    /**
     * Kaydı tümüyle değiştirir (girişte hesaba bağlama, çıkışta/silmede yeni misafir).
     * Yazma sırayla arka planda yapılır.
     */
    @WorkerThread
    public void replace(@NonNull UserAccountEntity next) {
        awaitLoadedFully();
        synchronized (lock) {
            current = next;
            usingFallback = false;
            fallbackDelta = 0;
        }
        publish(next);
        persist(next);
    }

    /**
     * Kayıt eşitleme başladığından beri değişmediyse yenisiyle değiştirir. Eşitleme sırasında
     * oyunda puan değiştiyse hiçbir şey yapmaz ve false döner (sonraki eşitleme ele alır).
     */
    @WorkerThread
    public boolean replaceIfUnchanged(@NonNull UserAccountEntity expected,
                                      @NonNull UserAccountEntity next) {
        awaitLoadedFully();
        synchronized (lock) {
            if (!expected.sameStateAs(current)) {
                return false;
            }
            current = next;
        }
        publish(next);
        persist(next);
        return true;
    }

    /** Yeni misafir: hesaptan çıkışta ve hesap silindiğinde puan varsayılandan başlar. */
    @WorkerThread
    public void resetToGuest() {
        replace(UserAccountEntity.newGuest(PointsMath.DEFAULT_POINTS, clock.getAsLong()));
    }

    private void publish(@NonNull UserAccountEntity entity) {
        points.postValue(entity.getPoints());
        account.postValue(entity);
    }

    /** Güncel puan (bellekten, anlık). */
    public int getPoints() {
        return snapshot().getPoints();
    }

    /** Kullanıcı misafir mi (Google ile giriş yapılmamış). */
    public boolean isGuest() {
        return snapshot().isGuest();
    }

    /** Puana ekler (negatif değer düşer); sonuç 0'ın altına inmez. Yazma arka planda yapılır. */
    public void addPoints(int delta) {
        if (delta == 0) {
            return;
        }
        UserAccountEntity updated;
        boolean fallback;
        synchronized (lock) {
            UserAccountEntity base = currentOrFallbackLocked();
            updated = base.withPoints(PointsMath.apply(base.getPoints(), delta), clock.getAsLong());
            current = updated;
            fallback = usingFallback;
            if (fallback) {
                fallbackDelta += delta;
            }
        }
        afterPointsChange(updated, fallback);
    }

    /**
     * Bakiye yeterliyse puanı tek adımda (kontrol + düşme birlikte, kilit altında) düşer.
     * Yetmezse hiçbir şey değişmez; böylece bakiye hiçbir zaman eksiye düşmez ve
     * "önce oku sonra düş" arasındaki yarış durumu oluşmaz.
     *
     * @param amount düşülecek pozitif miktar
     * @return puan düşüldüyse true
     */
    public boolean trySpend(int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Harcama miktarı pozitif olmalı: " + amount);
        }
        // Bakiye kontrolü gerçek (yüklenmiş) puanla yapılsın
        awaitLoaded();
        UserAccountEntity updated;
        boolean fallback;
        synchronized (lock) {
            UserAccountEntity base = currentOrFallbackLocked();
            if (base.getPoints() < amount) {
                return false;
            }
            updated = base.withPoints(base.getPoints() - amount, clock.getAsLong());
            current = updated;
            fallback = usingFallback;
            if (fallback) {
                fallbackDelta -= amount;
            }
        }
        afterPointsChange(updated, fallback);
        return true;
    }

    private void afterPointsChange(@NonNull UserAccountEntity updated, boolean fallback) {
        publish(updated);
        if (!fallback) {
            // Geçici değer yazılmaz; yükleme bitince gerçek puanla birleştirilip kaydedilir
            persist(updated);
            if (updated.isPendingSync() && onPendingChange != null) {
                onPendingChange.run();
            }
        }
    }

    @NonNull
    private UserAccountEntity snapshot() {
        awaitLoaded();
        synchronized (lock) {
            return currentOrFallbackLocked();
        }
    }

    /**
     * Arka plan işleri (giriş, eşitleme) için: yükleme bitene kadar süre sınırı olmadan bekler.
     * Böylece geç biten yükleme, yeni yazılan kaydın (ör. girişin) üzerine eski satırı yazamaz.
     */
    @WorkerThread
    private void awaitLoadedFully() {
        try {
            loaded.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            Log.w(TAG, "Kullanıcı kaydı beklenirken kesildi", e);
        }
    }

    private void awaitLoaded() {
        try {
            if (!loaded.await(LOAD_WAIT_MS, TimeUnit.MILLISECONDS)) {
                Log.w(TAG, "Kullanıcı kaydı zamanında yüklenemedi; geçici değer kullanılıyor");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            Log.w(TAG, "Kullanıcı kaydı beklenirken kesildi", e);
        }
    }

    /**
     * Yükleme henüz bitmediyse eski altından geçici bir misafir üretir. Bu sırada yapılan
     * değişiklikler {@link #fallbackDelta} içinde biriktirilir ve yükleme bitince Room'daki
     * gerçek puana uygulanır; böylece ne kayıtlı puan ne de yeni kazanım kaybolur.
     */
    @NonNull
    private UserAccountEntity currentOrFallbackLocked() {
        if (current == null) {
            current = UserAccountEntity.newGuest(
                    PointsMath.initialGuestPoints(legacyGame.getGold(NO_LEGACY_GOLD)),
                    clock.getAsLong());
            usingFallback = true;
        }
        return current;
    }

    /** Arka plan thread'inde: satırı okur, yoksa eski altını taşıyarak oluşturur. */
    private void load() {
        UserAccountEntity row;
        try {
            row = dao.get();
            if (row == null) {
                row = UserAccountEntity.newGuest(
                        PointsMath.initialGuestPoints(legacyGame.getGold(NO_LEGACY_GOLD)),
                        clock.getAsLong());
                dao.upsert(row);
            }
        } catch (RuntimeException e) {
            // Veritabanı açılamazsa uygulama eski altınla çalışmaya devam eder
            Log.e(TAG, "Kullanıcı kaydı okunamadı", e);
            row = null;
        }
        UserAccountEntity effective;
        boolean mergeNeeded = false;
        synchronized (lock) {
            if (row != null) {
                if (usingFallback && fallbackDelta != 0) {
                    // Bekleme süresinde yapılan kazanım/harcamalar gerçek puana eklenir
                    int delta = (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, fallbackDelta));
                    row = row.withPoints(PointsMath.apply(row.getPoints(), delta), clock.getAsLong());
                    mergeNeeded = true;
                }
                current = row;
            }
            usingFallback = false;
            fallbackDelta = 0;
            effective = currentOrFallbackLocked();
            // Veritabanı okunamadıysa da sonraki değişiklikler kaydedilmeye çalışılır
            usingFallback = false;
        }
        loaded.countDown();
        publish(effective);
        if (mergeNeeded) {
            persist(effective);
            if (effective.isPendingSync() && onPendingChange != null) {
                onPendingChange.run();
            }
        }
    }

    private void persist(@NonNull UserAccountEntity account) {
        io.execute(() -> {
            try {
                dao.upsert(account);
            } catch (RuntimeException e) {
                Log.e(TAG, "Puan kaydedilemedi", e);
            }
        });
    }
}
