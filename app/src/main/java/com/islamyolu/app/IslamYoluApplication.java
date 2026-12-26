package com.islamyolu.app;

import android.app.Application;
import android.content.Context;

import androidx.annotation.NonNull;

import com.islamyolu.app.Rozet.BadgeCelebration;
import com.islamyolu.app.account.AccountService;
import com.islamyolu.app.account.UserAccountRepository;
import com.islamyolu.app.account.sync.AccountSyncScheduler;
import com.islamyolu.app.data.AppDatabase;
import com.islamyolu.app.points.PointsService;
import com.islamyolu.app.preferences.AppPreferences;
import com.islamyolu.app.prayertimes.PrayerTimesParser;
import com.islamyolu.app.prayertimes.PrayerTimesRepository;
import com.islamyolu.app.prayertimes.PrayerTimesValidator;
import com.islamyolu.app.prayertimes.remote.PrayerTimesApiClient;
import com.islamyolu.app.prayertimes.sync.PrayerTimesSyncScheduler;
import com.islamyolu.app.sound.SoundManager;
import com.islamyolu.app.theme.AppThemeManager;
import com.islamyolu.app.weather.WeatherUpdateScheduler;
import com.islamyolu.app.zekat.ZekatRepository;
import com.islamyolu.app.zekat.db.ZekatDatabase;

import java.time.Clock;

/**
 * Uygulama düzeyinde paylaşılan nesneler (gereksiz singleton yerine tek örnek burada tutulur).
 * Veritabanı ilk ihtiyaç anında oluşturulur; açılışta disk işlemi yapılmaz.
 */
public class IslamYoluApplication extends Application {

    private volatile AppDatabase database;
    private volatile PrayerTimesRepository prayerTimesRepository;
    private volatile SoundManager soundManager;
    private volatile UserAccountRepository userAccountRepository;
    private volatile AccountService accountService;
    private volatile PointsService pointsService;
    private volatile ZekatRepository zekatRepository;
    private BadgeCelebration badgeCelebration;

    @Override
    public void onCreate() {
        super.onCreate();
        // Kullanıcının tema seçimi (Sistem/Açık/Koyu) ilk ekran çizilmeden uygulanır
        AppThemeManager.applySaved(this);
        // Öndeki ekranı izlemesi gerektiğinden ilk ekrandan önce kurulur
        badgeCelebration = new BadgeCelebration(this);
        // Haftalık vakit senkronizasyonu + açılışta tek seferlik kontrol (veri yeterliyse indirmez)
        PrayerTimesSyncScheduler.onAppStart(this);
        // Hava durumu saat başı arka planda yenilenir (internet varken)
        WeatherUpdateScheduler.onAppStart(this);
        // Google hesabıyla giriş yapılmışsa puan bulutla eşitlenir (misafirde iş hemen biter)
        AccountSyncScheduler.onAppStart(this);
    }

    @NonNull
    public static IslamYoluApplication from(@NonNull Context context) {
        return (IslamYoluApplication) context.getApplicationContext();
    }

    /** Kazanılan rozetin ekranda gösterimi. */
    @NonNull
    public BadgeCelebration getBadgeCelebration() {
        return badgeCelebration;
    }

    @NonNull
    public AppDatabase getDatabase() {
        AppDatabase result = database;
        if (result == null) {
            synchronized (this) {
                result = database;
                if (result == null) {
                    result = AppDatabase.create(this);
                    database = result;
                }
            }
        }
        return result;
    }

    /** Uygulamadaki tüm seslerin tek giriş noktası (efektler, ezan, önizleme). */
    @NonNull
    public SoundManager getSoundManager() {
        SoundManager result = soundManager;
        if (result == null) {
            synchronized (this) {
                result = soundManager;
                if (result == null) {
                    result = new SoundManager(this);
                    soundManager = result;
                }
            }
        }
        return result;
    }

    /** Cihazdaki kullanıcı (misafir/hesap) ve puanı. İlk çağrıda kayıt arka planda yüklenir. */
    @NonNull
    public UserAccountRepository getUserAccountRepository() {
        UserAccountRepository result = userAccountRepository;
        if (result == null) {
            synchronized (this) {
                result = userAccountRepository;
                if (result == null) {
                    result = new UserAccountRepository(
                            getDatabase().userAccountDao(),
                            AppPreferences.from(this).game(),
                            System::currentTimeMillis,
                            () -> AccountSyncScheduler.requestPush(this));
                    userAccountRepository = result;
                }
            }
        }
        return result;
    }

    /** Puan kazanma/harcama işlemlerinin tek giriş noktası. */
    @NonNull
    public PointsService getPointsService() {
        PointsService result = pointsService;
        if (result == null) {
            synchronized (this) {
                result = pointsService;
                if (result == null) {
                    result = new PointsService(getUserAccountRepository());
                    pointsService = result;
                }
            }
        }
        return result;
    }

    /** Google ile giriş, çıkış, hesap silme ve eşitleme. */
    @NonNull
    public AccountService getAccountService() {
        AccountService result = accountService;
        if (result == null) {
            synchronized (this) {
                result = accountService;
                if (result == null) {
                    result = new AccountService(this, getUserAccountRepository(),
                            AppPreferences.from(this).user());
                    accountService = result;
                }
            }
        }
        return result;
    }

    @NonNull
    public PrayerTimesRepository getPrayerTimesRepository() {
        PrayerTimesRepository result = prayerTimesRepository;
        if (result == null) {
            synchronized (this) {
                result = prayerTimesRepository;
                if (result == null) {
                    result = new PrayerTimesRepository(
                            PrayerTimesApiClient.create(),
                            getDatabase().prayerTimesDao(),
                            new PrayerTimesParser(),
                            new PrayerTimesValidator(),
                            Clock.systemUTC());
                    prayerTimesRepository = result;
                }
            }
        }
        return result;
    }

    /** Zekât kayıtları; ana veritabanından ayrı dosyada tutulur (bkz. ZekatDatabase). */
    @NonNull
    public ZekatRepository getZekatRepository() {
        ZekatRepository result = zekatRepository;
        if (result == null) {
            synchronized (this) {
                result = zekatRepository;
                if (result == null) {
                    result = new ZekatRepository(ZekatDatabase.create(this).dao());
                    zekatRepository = result;
                }
            }
        }
        return result;
    }
}
