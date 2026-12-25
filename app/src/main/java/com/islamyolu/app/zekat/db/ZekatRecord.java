package com.islamyolu.app.zekat.db;

import androidx.annotation.NonNull;
import androidx.room.Embedded;
import androidx.room.Relation;

import java.util.ArrayList;
import java.util.List;

/** Kayıt ve kalemleri. */
public class ZekatRecord {
    @Embedded
    @NonNull
    public ZekatRecordEntity info = new ZekatRecordEntity();
    @Relation(parentColumn = "id", entityColumn = "recordId")
    @NonNull
    public List<ZekatItemEntity> items = new ArrayList<>();
}
