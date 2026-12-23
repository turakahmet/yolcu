package com.islamyolu.app.account.db;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * user_account: cihazdaki etkin kullanıcı (misafir veya Google hesabı). Tabloda her zaman tek
 * satır bulunur ({@link #SINGLE_ROW_ID}). Misafir Google ile giriş yaptığında aynı satıra
 * {@code firebaseUid} yazılır; çıkışta satır yeni bir misafirle değiştirilir.
 * <p>
 * Yalnızca hesapla ilgili ve buluta gidecek alanlar burada tutulur; avatar, ayarlar gibi cihaz
 * verileri SharedPreferences'ta kalır. Yeni alan gerektiğinde sürüm artırılır ve Migration yazılır.
 */
@Entity(tableName = "user_account")
public class UserAccountEntity {

    public static final int SINGLE_ROW_ID = 1;

    @PrimaryKey
    private final int id;
    /** Firebase kullanıcı kimliği; misafirde null */
    @Nullable private final String firebaseUid;
    /** Puan (oyunlardaki altın); hiçbir zaman negatif değildir */
    private final int points;
    /** Puanın son değiştiği an (epoch milisaniye); eşitlemede "en son güncellenen kazanır" için */
    private final long pointsUpdatedAt;
    /** Buluta henüz gönderilmemiş değişiklik var mı */
    private final boolean pendingSync;
    /** Satırın (misafirin) oluşturulduğu an (epoch milisaniye) */
    private final long createdAt;

    public UserAccountEntity(int id, @Nullable String firebaseUid, int points,
                             long pointsUpdatedAt, boolean pendingSync, long createdAt) {
        this.id = id;
        this.firebaseUid = firebaseUid;
        this.points = points;
        this.pointsUpdatedAt = pointsUpdatedAt;
        this.pendingSync = pendingSync;
        this.createdAt = createdAt;
    }

    /** Yeni misafir kullanıcı; buluta gönderilecek bir şeyi yoktur. */
    @NonNull
    public static UserAccountEntity newGuest(int points, long now) {
        return new UserAccountEntity(SINGLE_ROW_ID, null, points, now, false, now);
    }

    /**
     * Google ile giriş yapmış kullanıcı. Puan ve zamanı buluttaki kayıttan gelir; buluta
     * gönderilecek bir şeyi yoktur.
     */
    @NonNull
    public static UserAccountEntity signedIn(@NonNull String firebaseUid, int points,
                                             long pointsUpdatedAt, long now) {
        return new UserAccountEntity(SINGLE_ROW_ID, firebaseUid, points, pointsUpdatedAt, false, now);
    }

    /** Buluta başarıyla gönderilmiş kopya. */
    @NonNull
    public UserAccountEntity withSynced() {
        return new UserAccountEntity(id, firebaseUid, points, pointsUpdatedAt, false, createdAt);
    }

    /** Buluttaki daha yeni puanla güncellenmiş kopya (başka cihazda yapılan değişiklik). */
    @NonNull
    public UserAccountEntity withRemotePoints(int remotePoints, long remoteUpdatedAt) {
        return new UserAccountEntity(id, firebaseUid, remotePoints, remoteUpdatedAt, false, createdAt);
    }

    /** İki kopya aynı durumu mu gösteriyor (eşitleme sırasında araya değişiklik girmiş mi). */
    public boolean sameStateAs(@Nullable UserAccountEntity other) {
        return other != null
                && points == other.points
                && pointsUpdatedAt == other.pointsUpdatedAt
                && pendingSync == other.pendingSync
                && java.util.Objects.equals(firebaseUid, other.firebaseUid);
    }

    /** Puanı değişmiş kopya; hesaplı kullanıcıda eşitleme bekler olarak işaretlenir. */
    @NonNull
    public UserAccountEntity withPoints(int newPoints, long now) {
        return new UserAccountEntity(id, firebaseUid, newPoints, now, firebaseUid != null, createdAt);
    }

    public int getId() {
        return id;
    }

    @Nullable
    public String getFirebaseUid() {
        return firebaseUid;
    }

    public int getPoints() {
        return points;
    }

    public long getPointsUpdatedAt() {
        return pointsUpdatedAt;
    }

    public boolean isPendingSync() {
        return pendingSync;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public boolean isGuest() {
        return firebaseUid == null;
    }
}
