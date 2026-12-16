package com.islamyolu.app.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.islamyolu.app.account.db.UserAccountDao;
import com.islamyolu.app.account.db.UserAccountEntity;
import com.islamyolu.app.prayertimes.db.PrayerCityEntity;
import com.islamyolu.app.prayertimes.db.PrayerDayEntity;
import com.islamyolu.app.prayertimes.db.PrayerTimesDao;

/**
 * Uygulamanın tek Room veritabanı. Örnek {@link com.islamyolu.app.IslamYoluApplication}
 * tarafından bir kez oluşturulur.
 * Şema değişikliğinde sürüm artırılır, Migration yazılır ve app/schemas altındaki JSON
 * sürüm kontrolüne eklenir. Destructive migration ve ana thread sorgusu kullanılmaz.
 * <p>
 * Sürüm geçmişi:
 * <ul>
 *     <li>1: prayer_day, prayer_city (namaz vakitleri)</li>
 *     <li>2: user_account (misafir/hesap kullanıcısı ve puanı)</li>
 * </ul>
 */
@Database(
        entities = {PrayerDayEntity.class, PrayerCityEntity.class, UserAccountEntity.class},
        version = 2,
        exportSchema = true
)
public abstract class AppDatabase extends RoomDatabase {

    public static final String DATABASE_NAME = "islamyolu.db";

    /** 1 → 2: kullanıcı tablosu eklenir; mevcut namaz vakti verisine dokunulmaz. */
    public static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `user_account` ("
                    + "`id` INTEGER NOT NULL, "
                    + "`firebaseUid` TEXT, "
                    + "`points` INTEGER NOT NULL, "
                    + "`pointsUpdatedAt` INTEGER NOT NULL, "
                    + "`pendingSync` INTEGER NOT NULL, "
                    + "`createdAt` INTEGER NOT NULL, "
                    + "PRIMARY KEY(`id`))");
        }
    };

    public abstract PrayerTimesDao prayerTimesDao();

    public abstract UserAccountDao userAccountDao();

    /** Yalnızca uygulama sınıfı çağırır; ekranlar kendi örneğini oluşturmaz. */
    @NonNull
    public static AppDatabase create(@NonNull Context context) {
        return Room.databaseBuilder(context.getApplicationContext(), AppDatabase.class, DATABASE_NAME)
                .addMigrations(MIGRATION_1_2)
                .build();
    }
}
