package com.islamyolu.app.account.cloud;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Firestore'daki users/{uid} belgesi. Yalnızca uygulama içi kullanıcı adı ve puan tutulur;
 * Google adı, e-posta gibi kişisel veriler buluta kopyalanmaz.
 */
public final class CloudUser {

    // Belge alan adları; firebase/firestore.rules ile aynı olmalıdır.

    /** Firebase Authentication kullanıcı kimliği; belge kimliğiyle aynıdır (kural zorunlu kılar). */
    static final String FIELD_UID = "uid";
    static final String FIELD_USERNAME = "username";
    static final String FIELD_POINTS = "points";
    static final String FIELD_POINTS_UPDATED_AT = "pointsUpdatedAt";
    static final String FIELD_CREATED_AT = "createdAt";
    static final String FIELD_UPDATED_AT = "updatedAt";

    @Nullable private final String username;
    private final int points;
    private final long pointsUpdatedAt;
    /** Belgede uid alanı var mı (alan eklenmeden önce açılmış belgelerde yoktur). */
    private final boolean hasUid;

    public CloudUser(@Nullable String username, int points, long pointsUpdatedAt, boolean hasUid) {
        this.username = username;
        this.points = points;
        this.pointsUpdatedAt = pointsUpdatedAt;
        this.hasUid = hasUid;
    }

    public boolean hasUid() {
        return hasUid;
    }

    @Nullable
    public String getUsername() {
        return username;
    }

    public int getPoints() {
        return points;
    }

    public long getPointsUpdatedAt() {
        return pointsUpdatedAt;
    }

    @NonNull
    @Override
    public String toString() {
        return "CloudUser{points=" + points + ", pointsUpdatedAt=" + pointsUpdatedAt + '}';
    }
}
