package com.islamyolu.app.account.cloud;

import androidx.annotation.StringRes;

import com.islamyolu.app.R;

/** Hesap işlemlerinde kullanıcıya gösterilecek hata türleri. */
public enum AccountError {
    /** Kullanıcı pencereyi kapattı; mesaj gösterilmez. */
    CANCELLED(0),
    NO_NETWORK(R.string.account_error_network),
    NO_GOOGLE_ACCOUNT(R.string.account_error_no_google_account),
    NOT_SUPPORTED(R.string.account_unavailable),
    /** Hesap silinirken oturumdakinden farklı bir Google hesabı seçildi. */
    WRONG_ACCOUNT(R.string.account_error_wrong_account),
    /** Hesap silinirken seçilen Google hesabına bağlı kayıt yok (silinmiş ya da başka hesap). */
    ACCOUNT_NOT_FOUND(R.string.account_error_not_found),
    GENERIC(R.string.account_error_generic);

    /** Mesaj metni; 0 ise gösterilmez. */
    @StringRes
    public final int messageRes;

    AccountError(@StringRes int messageRes) {
        this.messageRes = messageRes;
    }
}
