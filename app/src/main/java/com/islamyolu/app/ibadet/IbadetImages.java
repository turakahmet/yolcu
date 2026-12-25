package com.islamyolu.app.ibadet;

import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;

/** Konu görselleri: uygulamayla gelen kopya, yoksa (yeni eklenen konu) internetteki adres. */
final class IbadetImages {

    private static final String BUNDLED = "file:///android_asset/ibadet/img/";
    static final String HERO = "card1.jpg";

    private IbadetImages() {
    }

    static void load(@NonNull ImageView view, @Nullable String url) {
        if (url == null || url.isEmpty()) {
            Glide.with(view).clear(view);
            return;
        }
        String name = url.substring(url.lastIndexOf('/') + 1);
        Glide.with(view).load(BUNDLED + name).error(Glide.with(view).load(url)).into(view);
    }
}
