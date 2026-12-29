package com.islamyolu.app.support;

import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;

import com.islamyolu.app.R;

/**
 * Destek seçenekleri. Kimlikler Play Console'daki tek seferlik ürünlerle aynıdır; fiyat burada
 * yazmaz, Google Play'den gelir.
 */
public enum SupportProduct {
    SHARE("destek_hayra_ortak", R.string.support_share_title, R.string.support_share_text,
            R.drawable.ic_support_heart),
    CONTRIBUTION("destek_gonulden_katki", R.string.support_contribution_title,
            R.string.support_contribution_text, R.drawable.ic_support_hands),
    LOYALTY("destek_vefa", R.string.support_loyalty_title, R.string.support_loyalty_text,
            R.drawable.ic_badge_star);

    public final String id;
    @StringRes public final int title;
    @StringRes public final int text;
    @DrawableRes public final int icon;

    SupportProduct(String id, @StringRes int title, @StringRes int text, @DrawableRes int icon) {
        this.id = id;
        this.title = title;
        this.text = text;
        this.icon = icon;
    }
}
