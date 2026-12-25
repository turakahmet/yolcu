package com.islamyolu.app.islamicDays;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.gson.JsonParseException;
import com.islamyolu.app.Utils.APIUrl;
import com.islamyolu.app.Utils.AppLogger;
import com.islamyolu.app.Utils.ContentFiles;
import com.islamyolu.app.Utils.GithubClient;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import retrofit2.Response;

/**
 * Dini günlerin tek kaynağı. Önce cihazdaki liste gösterilir (uygulamayla gelen ya da indirilen),
 * internet gerekmez; günde en çok bir kez GitHub'dan tazelenir. Hatalı indirme kullanılmaz.
 */
final class ReligiousDaysRepository {

    private static final String TAG = "ReligiousDays";
    private static final String ASSET = "days/importantDays.json";
    private static final String CACHE_FILE = "important_days.json";
    private static final long CHECK_INTERVAL_MS = TimeUnit.DAYS.toMillis(1);

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final MutableLiveData<ReligiousCalendar> CALENDAR = new MutableLiveData<>();

    private ReligiousDaysRepository() {
    }

    @NonNull
    static LiveData<ReligiousCalendar> observe(@NonNull Context context) {
        Context app = context.getApplicationContext();
        EXECUTOR.execute(() -> {
            if (CALENDAR.getValue() == null) {
                ReligiousCalendar local = loadLocal(app);
                if (local != null) {
                    CALENDAR.postValue(local);
                }
            }
            refreshIfDue(new File(app.getFilesDir(), CACHE_FILE));
        });
        return CALENDAR;
    }

    @Nullable
    private static ReligiousCalendar loadLocal(Context context) {
        File cache = new File(context.getFilesDir(), CACHE_FILE);
        if (cache.exists()) {
            try (InputStream in = new FileInputStream(cache)) {
                return ReligiousCalendar.parse(ContentFiles.read(in));
            } catch (IOException | JsonParseException e) {
                AppLogger.error(TAG, "İndirilmiş liste okunamadı, uygulamayla gelen kullanılacak", e);
            }
        }
        try (InputStream in = context.getAssets().open(ASSET)) {
            return ReligiousCalendar.parse(ContentFiles.read(in));
        } catch (IOException | JsonParseException e) {
            AppLogger.error(TAG, "Uygulamayla gelen liste okunamadı", e);
            return null;
        }
    }

    /** Son başarılı indirme zamanı, dosyanın değişme zamanıdır. */
    private static void refreshIfDue(File cache) {
        long elapsed = System.currentTimeMillis() - cache.lastModified();
        // elapsed < 0: cihaz saati geri alınmış, yeniden bak
        if (elapsed >= 0 && elapsed < CHECK_INTERVAL_MS) {
            return;
        }
        try {
            Response<String> response = GithubClient.getGitHubService()
                    .getCardTextFile(APIUrl.RELIGIOUS_DAYS_URL).execute();
            String body = response.body();
            if (!response.isSuccessful() || body == null) {
                AppLogger.warn(TAG, "Dini günler güncellenemedi: HTTP " + response.code());
                return;
            }
            ReligiousCalendar remote = ReligiousCalendar.parse(body);
            ContentFiles.write(cache, body);
            CALENDAR.postValue(remote);
        } catch (IOException e) {
            // İnternet yok: eldeki listeyle devam edilir, sonraki açılışta yeniden denenir
            AppLogger.info(TAG, "Dini günlere bakılamadı: " + e.getClass().getSimpleName());
        } catch (JsonParseException e) {
            AppLogger.error(TAG, "İndirilen liste geçersiz, kullanılmadı", e);
        }
    }
}
