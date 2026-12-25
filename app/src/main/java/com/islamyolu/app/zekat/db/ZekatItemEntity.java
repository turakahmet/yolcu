package com.islamyolu.app.zekat.db;

import static androidx.room.ForeignKey.CASCADE;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Kayıttaki bir varlık ya da borç. Lira karşılığı saklanmaz; güncel fiyatla her seferinde hesaplanır.
 * Tutarlar yuvarlama hatası olmasın diye ondalıklı metindir (ör. "45.5").
 */
@Entity(tableName = "zekat_item",
        foreignKeys = @ForeignKey(entity = ZekatRecordEntity.class, parentColumns = "id",
                childColumns = "recordId", onDelete = CASCADE),
        indices = @Index("recordId"))
public class ZekatItemEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public long recordId;
    public boolean debt;
    /** ZekatCategory adı */
    @NonNull
    public String category = "";
    /** ZekatUnit adı */
    @NonNull
    public String unit = "";
    @NonNull
    public String quantity = "0";
    /** Kullanıcının elle yazdığı birim fiyat; yoksa servisin fiyatı kullanılır */
    @Nullable
    public String manualPrice;
    @Nullable
    public String note;
    /** Yalnızca toprak mahsulünde: masraflı sulama (%5); değilse %10 */
    public boolean irrigated;
}
