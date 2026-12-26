package com.islamyolu.app.Utils;

import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.FileProvider;

import com.islamyolu.app.R;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Ekranda gösterilmeyen bir görünümü resme çizip paylaşım penceresini açar. */
public final class ImageSharer {

    private static final String TAG = "ImageSharer";
    /** Resmin genişliği; cihazın ekranından bağımsız, her cihazda aynı düzen */
    private static final int WIDTH_DP = 380;

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    private ImageSharer() {
    }

    public static void share(@NonNull Context context, @NonNull View content) {
        int width = Math.round(WIDTH_DP * context.getResources().getDisplayMetrics().density);
        content.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        content.layout(0, 0, content.getMeasuredWidth(), content.getMeasuredHeight());
        Bitmap bitmap = Bitmap.createBitmap(content.getMeasuredWidth(), content.getMeasuredHeight(),
                Bitmap.Config.ARGB_8888);
        content.draw(new Canvas(bitmap));

        File file = new File(context.getCacheDir(), "islamyolu.png");
        Handler main = new Handler(Looper.getMainLooper());
        EXECUTOR.execute(() -> {
            try (FileOutputStream out = new FileOutputStream(file)) {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
            } catch (IOException e) {
                AppLogger.error(TAG, "Paylaşım resmi yazılamadı", e);
                main.post(() -> Toast.makeText(context, R.string.ibadet_share_failed, Toast.LENGTH_SHORT).show());
                return;
            }
            main.post(() -> openChooser(context, file));
        });
    }

    private static void openChooser(Context context, File file) {
        Uri uri = FileProvider.getUriForFile(context, context.getPackageName() + ".fileprovider", file);
        Intent send = new Intent(Intent.ACTION_SEND)
                .setType("image/png")
                .putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        // Okuma izni ancak ClipData ile paylaşım penceresine de geçer; yoksa önizleme çıkmıyor
        send.setClipData(ClipData.newRawUri(null, uri));
        context.startActivity(Intent.createChooser(send, context.getString(R.string.ibadet_share)));
    }
}
