package com.islamyolu.app.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.database.Cursor;

import androidx.room.testing.MigrationTestHelper;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.IOException;

/**
 * 1 → 2 geçişi: user_account eklenir, mevcut namaz vakti verisi korunur.
 * Cihaz/emülatörde çalışır: gradlew.bat connectedDebugAndroidTest
 */
@RunWith(AndroidJUnit4.class)
public class AppDatabaseMigrationTest {

    private static final String TEST_DB = "migration-test.db";

    @Rule
    public final MigrationTestHelper helper = new MigrationTestHelper(
            InstrumentationRegistry.getInstrumentation(), AppDatabase.class);

    @Test
    public void migrate1To2_namazVerisiKorunurVeKullaniciTablosuEklenir() throws IOException {
        try (SupportSQLiteDatabase v1 = helper.createDatabase(TEST_DB, 1)) {
            v1.execSQL("INSERT INTO prayer_day (cityId, date, fajr, sunrise, dhuhr, asr, maghrib, isha,"
                    + " hijri, qibla, gmtOffsetMinutes) VALUES (9146, '2026-11-18', '05:40', '07:02',"
                    + " '12:27', '15:15', '17:42', '18:59', '27.5.1448', '11:30', 180)");
        }

        try (SupportSQLiteDatabase v2 = helper.runMigrationsAndValidate(
                TEST_DB, 2, true, AppDatabase.MIGRATION_1_2)) {
            try (Cursor prayer = v2.query("SELECT fajr FROM prayer_day WHERE cityId = 9146")) {
                assertTrue(prayer.moveToFirst());
                assertEquals("05:40", prayer.getString(0));
            }
            v2.execSQL("INSERT INTO user_account (id, firebaseUid, points, pointsUpdatedAt,"
                    + " pendingSync, createdAt) VALUES (1, NULL, 1000, 0, 0, 0)");
            try (Cursor account = v2.query("SELECT points FROM user_account WHERE id = 1")) {
                assertTrue(account.moveToFirst());
                assertEquals(1000, account.getInt(0));
            }
        }
    }
}
