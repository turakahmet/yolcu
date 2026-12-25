package com.islamyolu.app.zekat;

import android.content.Context;
import android.net.Uri;

import androidx.annotation.NonNull;

import java.io.ByteArrayOutputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/** Kullanıcının seçtiği dosyaya yazma ve dosyadan okuma. */
final class ZekatFiles {

    private static final int MAX_BYTES = 2 * 1024 * 1024;

    interface Writer {
        void write(@NonNull OutputStream out) throws IOException;
    }

    private ZekatFiles() {
    }

    @NonNull
    static String read(@NonNull Context context, @NonNull Uri uri) throws IOException {
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) {
                throw new FileNotFoundException("Dosya açılamadı");
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
                if (out.size() > MAX_BYTES) {
                    throw new IOException("Dosya çok büyük");
                }
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    static void write(@NonNull Context context, @NonNull Uri uri, @NonNull Writer writer) throws IOException {
        // "wt": üzerine yazılan dosyanın eski içeriği kalmaz
        try (OutputStream out = context.getContentResolver().openOutputStream(uri, "wt")) {
            if (out == null) {
                throw new FileNotFoundException("Dosya açılamadı");
            }
            writer.write(out);
        }
    }
}
