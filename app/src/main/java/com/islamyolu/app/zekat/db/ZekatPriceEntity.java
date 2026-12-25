package com.islamyolu.app.zekat.db;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** Bir birimin en son bilinen alış fiyatı (₺). İnternet yokken bununla hesaplanır. */
@Entity(tableName = "zekat_price")
public class ZekatPriceEntity {
    @PrimaryKey
    @NonNull
    public String unit = "";
    @NonNull
    public String price = "0";
    public long updatedAt;
    /** Kullanıcı elle girdi (servis çalışmadığında) */
    public boolean manual;
}
