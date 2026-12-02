package com.islamyolu.app.account.db;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Upsert;

/**
 * user_account tablosuna erişim. Yalnızca {@link com.islamyolu.app.account.UserAccountRepository}
 * kullanır; sorgular ana thread'de çağrılmaz.
 */
@Dao
public interface UserAccountDao {

    @Nullable
    @Query("SELECT * FROM user_account WHERE id = " + UserAccountEntity.SINGLE_ROW_ID)
    UserAccountEntity get();

    @Upsert
    void upsert(@NonNull UserAccountEntity account);
}
