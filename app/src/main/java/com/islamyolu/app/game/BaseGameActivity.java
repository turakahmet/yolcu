package com.islamyolu.app.game;

import android.app.Dialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.LayoutRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.islamyolu.app.Entity.Question;
import com.islamyolu.app.R;
import com.islamyolu.app.Service.APIService;
import com.islamyolu.app.Service.BadgeService;
import com.islamyolu.app.Utils.APIClient;
import com.islamyolu.app.play.ReviewPrompt;
import com.islamyolu.app.points.PointsRule;
import com.islamyolu.app.points.PointsService;
import com.islamyolu.app.sound.AppSound;
import com.islamyolu.app.sound.SoundManager;
import com.islamyolu.app.theme.SystemBars;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Dört oyunun ortak iskeleti: başlık ve alt bölüm, süre, puan bakiyesi, çıkış onayı, soruların
 * yüklenmesi ve oyun sonu. Oyunlar yalnızca kendi soru/yanıt akışını yazar.
 */
abstract class BaseGameActivity extends AppCompatActivity {

    private static final String TAG = "Oyun";
    private static final long SECOND_MS = 1000;

    private final Handler clock = new Handler(Looper.getMainLooper());
    private final Runnable tick = this::onTick;
    /** Gecikmeli oyun adımları; arka plana geçince kaybolmaz. */
    protected final GameStepScheduler steps = new GameStepScheduler();

    protected GameHeader header;
    protected GameResultPanel resultPanel;
    protected PointsService pointsService;
    protected SoundManager sounds;
    protected BadgeService badgeService;

    protected int timeLeft;
    /** Kullanıcının kendi doğru yanıtları; puanla geçilen sorular sayılmaz. */
    protected int correctCount;
    /** Bu oyunda kazanılan toplam puan (harcamalar düşülmez). */
    protected int profit;

    private final List<Dialog> openDialogs = new ArrayList<>();
    @Nullable
    private Dialog loadingDialog;
    @Nullable
    private Dialog exitDialog;
    @Nullable
    private Call<List<Question>> questionsCall;
    private boolean ready;
    private boolean visible;
    private boolean gameEnded;

    @LayoutRes
    protected abstract int layoutRes();

    /** Oyunun başlangıç süresi (saniye). */
    protected abstract int initialSeconds();

    /** Ekran hazır; oyun kendi görünümlerini bağlar ve sorularını başlatır. */
    protected abstract void onGameCreated();

    /** Süre bitince gösterilecek doğru yanıt; yoksa null. */
    @Nullable
    protected String answerWhenTimeIsUp() {
        return null;
    }

    /** Klavye kullanan oyunda alt bölüm klavyenin üstünde durur. */
    protected boolean usesKeyboard() {
        return false;
    }

    /** Her saniye çağrılır (ör. süre çubuğu). */
    protected void onTimeChanged() {
    }

    /** Süre şu an akabilir mi; açık bir teklif penceresi varken oyun bekler. */
    protected boolean isWaitingForUser() {
        return exitDialog != null && exitDialog.isShowing();
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SystemBars.enable(this);
        setContentView(layoutRes());
        timeLeft = initialSeconds();
        header = new GameHeader(findViewById(R.id.gameHeader));
        resultPanel = new GameResultPanel(findViewById(R.id.gameBottomPanel));
        SystemBars.padHeader(header.view());
        SystemBars.padSides(findViewById(R.id.gameScroll));
        if (usesKeyboard()) {
            SystemBars.padBottomWithKeyboard(resultPanel.view());
        } else {
            SystemBars.padContent(resultPanel.view());
        }
        header.setTime(timeLeft);

        sounds = SoundManager.from(this);
        badgeService = new BadgeService(this);
        pointsService = PointsService.from(this);
        // Bakiye her değiştiğinde (oyun, buluttan eşitleme) başlık kendiliğinden güncellenir
        pointsService.observeBalance().observe(this, balance -> refreshBalance());
        refreshBalance();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                confirmExit();
            }
        });
        onGameCreated();
    }

    // --- Puan ---

    protected final void refreshBalance() {
        header.setBalance(pointsService.balance());
    }

    /** Puan kazandırır, oyun kazancına ekler ve kazanılan miktarı döndürür. */
    protected final int earn(@NonNull PointsRule rule, int multiplier) {
        int earned = pointsService.earn(rule, multiplier);
        profit += earned;
        refreshBalance();
        return earned;
    }

    // --- Sorular ---

    /** Soruları indirir; başarısız olursa yeniden deneme penceresi açar. */
    protected final void loadQuestions() {
        showLoading();
        questionsCall = APIClient.getClient().create(APIService.class).getAllQuestionList();
        questionsCall.enqueue(new Callback<List<Question>>() {
            @Override
            public void onResponse(@NonNull Call<List<Question>> call, @NonNull Response<List<Question>> response) {
                if (isFinishing() || isDestroyed()) {
                    return; // Yanıt gelmeden ekran kapandı
                }
                hideLoading();
                List<Question> questions = response.body();
                if (response.isSuccessful() && questions != null && onQuestionsLoaded(questions)) {
                    startGame();
                } else {
                    Log.w(TAG, "Sorular kullanılamadı, HTTP " + response.code());
                    offerRetry();
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Question>> call, @NonNull Throwable t) {
                if (isFinishing() || isDestroyed()) {
                    return; // Yanıt gelmeden ekran kapandı
                }
                Log.w(TAG, "Sorular indirilemedi", t);
                hideLoading();
                offerRetry();
            }
        });
    }

    /** @return oyun kurulabildiyse true; uygun soru yoksa false */
    protected boolean onQuestionsLoaded(@NonNull List<Question> questions) {
        return false;
    }

    private void showLoading() {
        loadingDialog = GameDialogs.create(this, R.layout.game_loading_splash, false);
        loadingDialog.show();
    }

    private void hideLoading() {
        if (loadingDialog != null) {
            loadingDialog.dismiss();
            loadingDialog = null;
        }
    }

    private void offerRetry() {
        track(GameDialogs.confirm(this, R.drawable.ic_game_close,
                R.string.game_load_failed_title, R.string.game_load_failed_message,
                R.string.game_retry, this::loadQuestions,
                R.string.game_close, this::finish)).show();
    }

    // --- Süre ---

    /** Oyun oynanabilir durumda; süre bundan sonra akar. */
    protected final void startGame() {
        ready = true;
        resumeGame();
    }

    protected final void resumeGame() {
        pauseGame(); // İki kez başlatılırsa süre çift hızda akmasın
        if (!ready || !visible || gameEnded || isWaitingForUser()) {
            return;
        }
        steps.resume(); // Arka plandayken bekletilen adım kaldığı yerden sürer
        clock.postDelayed(tick, SECOND_MS);
    }

    protected final void pauseGame() {
        clock.removeCallbacks(tick);
        steps.pause(); // Bekleyen oyun adımı silinmez, yalnızca bekletilir
    }

    private void onTick() {
        if (timeLeft > 0) {
            timeLeft--;
            header.setTime(timeLeft);
            onTimeChanged();
        } else if (!steps.hasPending()) {
            // Değerlendirilmiş yanıtın adımı bekliyorsa önce o tamamlanır
            endGame(GameEndReason.TIME_UP, answerWhenTimeIsUp(), null);
            return;
        }
        clock.postDelayed(tick, SECOND_MS);
    }

    @Override
    protected void onStart() {
        super.onStart();
        visible = true;
        resumeGame();
    }

    @Override
    protected void onStop() {
        super.onStop();
        visible = false;
        pauseGame();
    }

    // --- Bitiş ---

    private void confirmExit() {
        if (!ready) {
            finish(); // Oyun başlamadı; sorulacak bir şey yok
            return;
        }
        exitDialog = track(GameDialogs.confirm(this, R.drawable.ic_game_exit,
                R.string.game_exit_title, R.string.game_exit_message,
                R.string.evet, () -> endGame(GameEndReason.LEFT, null, null),
                R.string.hayir, () -> { }));
        exitDialog.setOnDismissListener(dialog -> {
            exitDialog = null;
            resumeGame(); // Oyun bittiyse hiçbir şey yapmaz
        });
        pauseGame();
        exitDialog.show();
    }

    protected final boolean isGameEnded() {
        return gameEnded;
    }

    /**
     * Oyunu bitirir ve sonuç penceresini gösterir; ikinci çağrı yok sayılır.
     *
     * @param answer gösterilecek doğru yanıt; yoksa null
     * @param hint   yanıtın açıklaması; yoksa null
     */
    protected final void endGame(@NonNull GameEndReason reason, @Nullable String answer, @Nullable String hint) {
        if (gameEnded || isFinishing()) {
            return;
        }
        gameEnded = true;
        pauseGame();
        steps.cancel();
        dismissDialogs();
        sounds.play(reason.sound);
        track(GameDialogs.end(this, reason, correctCount, profit, answer, hint, () -> {
            sounds.play(AppSound.COMMON_BUTTON);
            finish();
        })).show();
        ReviewPrompt.showIfDue(this);
    }

    /** Ekran kapanırken açık kalmaması için pencereyi izler. */
    @NonNull
    protected final <T extends Dialog> T track(@NonNull T dialog) {
        openDialogs.add(dialog);
        return dialog;
    }

    private void dismissDialogs() {
        for (Dialog dialog : new ArrayList<>(openDialogs)) {
            dialog.dismiss();
        }
        openDialogs.clear();
    }

    protected final void scrollToTop() {
        View scroll = findViewById(R.id.gameScroll);
        scroll.scrollTo(0, 0);
    }

    @Override
    protected void onDestroy() {
        if (questionsCall != null) {
            questionsCall.cancel();
        }
        gameEnded = true; // Pencereler kapanırken süre yeniden başlamasın
        pauseGame();
        steps.cancel();
        hideLoading();
        dismissDialogs();
        super.onDestroy();
    }
}
