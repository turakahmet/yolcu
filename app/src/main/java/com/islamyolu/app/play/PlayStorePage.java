package com.islamyolu.app.play;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.islamyolu.app.R;

/** Uygulamanın Google Play sayfası. */
public final class PlayStorePage {

    private static final String TAG = "PlayStorePage";
    private static final String PLAY_STORE = "com.android.vending";

    private PlayStorePage() {
    }

    /**
     * Paket adı bilerek verilir: verilmezse bazı telefonlar (ör. Honor) market:// bağlantısını
     * kendi mağazasında açıyor. Play yoksa web sayfası açılır.
     */
    public static void open(@NonNull Context context) {
        String id = context.getPackageName();
        try {
            context.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + id))
                    .setPackage(PLAY_STORE));
        } catch (ActivityNotFoundException noPlay) {
            try {
                context.startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://play.google.com/store/apps/details?id=" + id)));
            } catch (ActivityNotFoundException noBrowser) {
                Log.w(TAG, "Mağaza sayfası açılamadı", noBrowser);
                Toast.makeText(context, R.string.play_store_unavailable, Toast.LENGTH_LONG).show();
            }
        }
    }
}
