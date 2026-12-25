package com.islamyolu.app.Utils;

import androidx.annotation.NonNull;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** Uygulamayla gelen ve GitHub'dan indirilen metin dosyalarının okunup yazılması. */
public final class ContentFiles {

    private ContentFiles() {
    }

    @NonNull
    public static String read(@NonNull InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int read;
        while ((read = in.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }

    /** Yarım kalan yazma eldeki kopyayı bozmasın diye önce geçici dosyaya yazılır. */
    public static void write(@NonNull File target, @NonNull String text) throws IOException {
        File temp = new File(target.getPath() + ".tmp");
        try (FileOutputStream out = new FileOutputStream(temp)) {
            out.write(text.getBytes(StandardCharsets.UTF_8));
        }
        if (!temp.renameTo(target)) {
            throw new IOException("İçerik dosyası yerine taşınamadı");
        }
    }
}
