package com.islamyolu.app.zekat.db;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** Kullanıcının açtığı zekât kaydı (ör. "Benim mal varlığım"). */
@Entity(tableName = "zekat_record")
public class ZekatRecordEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;
    @NonNull
    public String name = "";
    /** true: güneş yılı (%2,577), false: ay yılı (%2,5) */
    public boolean solarYear;
    public long createdAt;
    public long updatedAt;
}
