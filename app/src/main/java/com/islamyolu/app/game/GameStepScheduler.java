package com.islamyolu.app.game;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.MainThread;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Oyunun bir sonraki adımını (sonraki soru, devam teklifi, oyun sonu) gecikmeli çalıştırır.
 * <p>
 * Ekran arka plana geçince veya çıkış onayı açılınca adım kaybolmaz: {@link #pause()} bekletir,
 * {@link #resume()} yeniden zamanlar. Aynı anda en çok bir adım bekler.
 */
@MainThread
final class GameStepScheduler {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable runPending = this::runPending;

    @Nullable
    private Runnable pending;
    private long delayMillis;
    private boolean paused;

    /** Adımı zamanlar; bekletme sürüyorsa adım {@link #resume()} ile başlar. */
    void schedule(@NonNull Runnable step, long delayMillis) {
        cancel();
        this.pending = step;
        this.delayMillis = delayMillis;
        if (!paused) {
            handler.postDelayed(runPending, delayMillis);
        }
    }

    void pause() {
        paused = true;
        handler.removeCallbacks(runPending);
    }

    void resume() {
        paused = false;
        handler.removeCallbacks(runPending);
        if (pending != null) {
            handler.postDelayed(runPending, delayMillis);
        }
    }

    /** Bekleyen adımı tamamen iptal eder (oyun bitti veya ekran kapandı). */
    void cancel() {
        pending = null;
        handler.removeCallbacks(runPending);
    }

    /** Yanıtı değerlendirilmiş ama henüz işlenmemiş bir adım var mı. */
    boolean hasPending() {
        return pending != null;
    }

    private void runPending() {
        Runnable step = pending;
        pending = null; // Adım yeni bir adım zamanlayabilir; önce boşaltılır
        if (step != null) {
            step.run();
        }
    }
}
