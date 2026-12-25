package com.islamyolu.app.zekat.db;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

/**
 * Zekât kayıtlarının veritabanı. Mal varlığı bilgisi Google yedeğine çıkmasın diye ana
 * veritabanından ayrıdır: dosya res/xml/backup_rules.xml ve data_extraction_rules.xml içinde
 * bulut yedeğinin dışında bırakılır. Dosya adı değişirse o kurallar da değişmelidir.
 * Şema değişikliğinde sürüm artırılır ve Migration yazılır.
 */
@Database(entities = {ZekatRecordEntity.class, ZekatItemEntity.class, ZekatPriceEntity.class},
        version = 1, exportSchema = true)
public abstract class ZekatDatabase extends RoomDatabase {

    static final String DATABASE_NAME = "zekat.db";

    public abstract ZekatDao dao();

    /** Yalnızca uygulama sınıfı çağırır. */
    @NonNull
    public static ZekatDatabase create(@NonNull Context context) {
        return Room.databaseBuilder(context.getApplicationContext(), ZekatDatabase.class, DATABASE_NAME).build();
    }
}
