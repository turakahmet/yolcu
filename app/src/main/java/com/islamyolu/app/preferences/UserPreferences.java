package com.islamyolu.app.preferences;

import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Objects;

/** Kullanıcı profili ("user_prefs"): kullanıcı adı ve profil resmi. */
public final class UserPreferences {

    private static final String KEY_USERNAME = "username";
    /** Ad bu cihazda düzenlendi ama hesaba henüz gönderilmedi */
    private static final String KEY_USERNAME_PENDING = "username_pending_sync";
    private static final String KEY_AVATAR = "profile_picture_name";

    private final SharedPreferences prefs;

    UserPreferences(@NonNull SharedPreferences prefs) {
        this.prefs = prefs;
    }

    @Nullable
    public String getUsername(@Nullable String defaultValue) {
        return prefs.getString(KEY_USERNAME, defaultValue);
    }

    /** Kullanıcı adını düzenledi: hesaba gönderilmek üzere işaretlenir. */
    public void setUsername(@NonNull String username) {
        // SharedPreferences nesnesi dosya başına tektir; ekran ve eşitleme işi aynı kilidi kullanır
        synchronized (prefs) {
            prefs.edit().putString(KEY_USERNAME, username).putBoolean(KEY_USERNAME_PENDING, true).apply();
        }
    }

    public boolean isUsernamePending() {
        return prefs.getBoolean(KEY_USERNAME_PENDING, false);
    }

    /**
     * Eşitlenmiş adı kaydeder ve bekleme işaretini kaldırır. Ad bu sırada yeniden
     * düzenlendiyse (kayıtlı ad {@code expected} değilse) dokunmaz ve false döner.
     */
    public boolean setSyncedUsername(@Nullable String expected, @Nullable String synced) {
        synchronized (prefs) {
            if (!Objects.equals(prefs.getString(KEY_USERNAME, null), expected)) {
                return false;
            }
            prefs.edit().putString(KEY_USERNAME, synced).remove(KEY_USERNAME_PENDING).apply();
            return true;
        }
    }

    /** Hesaptan çıkışta: ad hesaba aittir, cihazdaki yeni misafire kalmaz. */
    public void clearUsername() {
        synchronized (prefs) {
            prefs.edit().remove(KEY_USERNAME).remove(KEY_USERNAME_PENDING).apply();
        }
    }

    /** Profil resminin Avatar enum adı. */
    @Nullable
    public String getAvatarName(@Nullable String defaultValue) {
        return prefs.getString(KEY_AVATAR, defaultValue);
    }

    public void setAvatarName(@NonNull String avatarName) {
        prefs.edit().putString(KEY_AVATAR, avatarName).apply();
    }
}
