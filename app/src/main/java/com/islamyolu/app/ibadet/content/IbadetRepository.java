package com.islamyolu.app.ibadet.content;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.gson.JsonParseException;
import com.islamyolu.app.Utils.APIUrl;
import com.islamyolu.app.Utils.AppLogger;
import com.islamyolu.app.Utils.GithubClient;
import com.islamyolu.app.preferences.AppPreferences;
import com.islamyolu.app.preferences.ReadingPreferences;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import retrofit2.Response;

/**
 * İbadet yazılarının tek kaynağı. Önce cihazdaki kopya gösterilir (uygulamayla gelen ya da daha
 * önce indirilen), bu yüzden internet gerekmez; günde en çok bir kez GitHub'da yenisi var mı
 * bakılır. Hatalı ya da eksik indirme eldeki kopyayı bozmaz.
 */
public final class IbadetRepository {

    private static final String TAG = "IbadetRepository";
    private static final String ASSET = "ibadet/ibadet.json";
    private static final String CACHE_FILE = "ibadet_v1.json";
    private static final long CHECK_INTERVAL_MS = TimeUnit.DAYS.toMillis(1);

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    /** Ekranlar arasında ortak: liste ve konu sayfası dosyayı yeniden okumaz */
    private static final MutableLiveData<IbadetContent> CONTENT = new MutableLiveData<>();

    private IbadetRepository() {
    }

    /** İçeriği yükler; gerekiyorsa arkadan günceller. Yeni içerik gelirse gözlemciye bildirilir. */
    @NonNull
    public static LiveData<IbadetContent> observe(@NonNull Context context) {
        Context app = context.getApplicationContext();
        EXECUTOR.execute(() -> {
            IbadetContent current = CONTENT.getValue();
            if (current == null) {
                current = loadLocal(app);
                if (current == null) {
                    return;
                }
                CONTENT.postValue(current);
            }
            refreshIfDue(app, current);
        });
        return CONTENT;
    }

    @Nullable
    private static IbadetContent loadLocal(Context context) {
        IbadetContent bundled = null;
        try (InputStream in = context.getAssets().open(ASSET)) {
            bundled = IbadetContent.parse(readText(in));
        } catch (IOException | JsonParseException e) {
            AppLogger.error(TAG, "Uygulamayla gelen içerik okunamadı", e);
        }
        File cache = cacheFile(context);
        if (cache.exists()) {
            try (InputStream in = new FileInputStream(cache)) {
                IbadetContent downloaded = IbadetContent.parse(readText(in));
                if (bundled == null || downloaded.getRevision() > bundled.getRevision()) {
                    return downloaded;
                }
            } catch (IOException | JsonParseException e) {
                AppLogger.error(TAG, "İndirilmiş içerik okunamadı, uygulamayla gelen kullanılacak", e);
            }
        }
        return bundled;
    }

    private static void refreshIfDue(Context context, IbadetContent current) {
        ReadingPreferences prefs = AppPreferences.from(context).reading();
        long now = System.currentTimeMillis();
        long elapsed = now - prefs.getLastContentCheck();
        // elapsed < 0: cihaz saati geri alınmış, yeniden bak
        if (elapsed >= 0 && elapsed < CHECK_INTERVAL_MS) {
            return;
        }
        try {
            Response<String> response = GithubClient.getGitHubService()
                    .getCardTextFile(APIUrl.IBADET_CONTENT_URL).execute();
            String body = response.body();
            if (!response.isSuccessful() || body == null) {
                AppLogger.warn(TAG, "İçerik güncellemesi alınamadı: HTTP " + response.code());
                return;
            }
            IbadetContent remote = IbadetContent.parse(body);
            if (remote.getRevision() > current.getRevision()) {
                save(context, body);
                CONTENT.postValue(remote);
            }
            prefs.setLastContentCheck(now);
        } catch (IOException e) {
            // İnternet yok: eldeki kopyayla devam edilir, sonraki açılışta yeniden denenir
            AppLogger.info(TAG, "İçerik güncellemesine bakılamadı: " + e.getClass().getSimpleName());
        } catch (JsonParseException e) {
            AppLogger.error(TAG, "İndirilen içerik geçersiz, kullanılmadı", e);
        }
    }

    /** Yarım kalan yazma eldeki kopyayı bozmasın diye önce geçici dosyaya yazılır. */
    private static void save(Context context, String json) throws IOException {
        File target = cacheFile(context);
        File temp = new File(target.getPath() + ".tmp");
        try (FileOutputStream out = new FileOutputStream(temp)) {
            out.write(json.getBytes(StandardCharsets.UTF_8));
        }
        if (!temp.renameTo(target)) {
            throw new IOException("İçerik dosyası yerine taşınamadı");
        }
    }

    private static File cacheFile(Context context) {
        return new File(context.getFilesDir(), CACHE_FILE);
    }

    private static String readText(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int read;
        while ((read = in.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }
}
