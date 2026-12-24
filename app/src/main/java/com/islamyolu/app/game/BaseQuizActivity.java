package com.islamyolu.app.game;

import android.app.Dialog;
import android.os.CountDownTimer;
import android.view.View;
import android.view.animation.AnimationUtils;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.islamyolu.app.Entity.Question;
import com.islamyolu.app.R;
import com.islamyolu.app.points.InsufficientPointsDialog;
import com.islamyolu.app.points.PointsFormat;
import com.islamyolu.app.points.PointsRule;
import com.islamyolu.app.sound.AppSound;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Dört şıklı yarışmaların ortak akışı: soru, şıklar, üç joker, yanlış yanıttan sonra puanla devam.
 * Alt sınıflar soruların seçimini, başlıktaki ilerlemeyi ve rozetleri belirler.
 */
abstract class BaseQuizActivity extends BaseGameActivity {

    private static final String[] LETTERS = {"A", "B", "C", "D"};
    private static final long NEXT_AFTER_CORRECT_MS = 1200;
    private static final long AFTER_WRONG_MS = 2000;
    private static final long NEXT_AFTER_CONTINUE_MS = 500;
    private static final int CONTINUE_SECONDS = 7;

    private QuestionCard card;
    private final List<QuizOptionView> options = new ArrayList<>();
    private JokerButton jokerFifty;
    private JokerButton jokerHint;
    private JokerButton jokerDouble;

    private List<Question> questions = new ArrayList<>();
    private int questionIndex = 0;
    private Question current;
    private int correctOption = -1;
    /** Soru sonuçlandı; ikinci dokunuş puan vermez, soru atlatmaz. */
    private boolean resolved = true;

    private boolean fiftyUsed;
    private boolean hintUsed;
    private boolean doubleUsed;
    /** Jokersiz kazanma rozeti için: bu oyunda hiç joker alındı mı. */
    protected boolean anyJokerUsed;
    /** Bu soruda çift cevap hakkı duruyor. */
    private boolean secondChance;

    /** Puanla devam ücretinin çarpanı; her kullanımda bir artar. */
    private int continueMultiplier = 1;
    @Nullable
    private Dialog continueDialog;
    @Nullable
    private CountDownTimer continueCountdown;

    /** Oyunda sorulacak sorular, sorulma sırasıyla. */
    @NonNull
    protected abstract List<Question> pickQuestions(@NonNull List<Question> all);

    /** Yeni soru ekrana geldi. */
    protected abstract void onQuestionShown(int index, int total);

    /** Soru sonuçlandı; doğruysa {@link #correctCount} artmış durumdadır. */
    protected abstract void onQuestionResolved(int index, boolean correct);

    /** Bütün sorular tamamlandı. */
    protected abstract void onQuizWon();

    @Override
    protected int layoutRes() {
        return R.layout.activity_quiz_game;
    }

    @Override
    protected void onGameCreated() {
        card = new QuestionCard(this);
        int[] ids = {R.id.option_1, R.id.option_2, R.id.option_3, R.id.option_4};
        for (int i = 0; i < ids.length; i++) {
            QuizOptionView option = findViewById(ids[i]);
            int index = i;
            option.setOnClickListener(v -> selectOption(index));
            option.setVisibility(View.INVISIBLE);
            options.add(option);
        }
        jokerFifty = findViewById(R.id.joker_50);
        jokerHint = findViewById(R.id.joker_hint);
        jokerDouble = findViewById(R.id.joker_double);
        jokerFifty.bind(getString(R.string.joker_1), PointsRule.QUIZ_JOKER_FIFTY.amount());
        jokerHint.bind(getString(R.string.game_joker_hint), PointsRule.QUIZ_JOKER_HINT.amount());
        jokerDouble.bind(getString(R.string.game_joker_double), PointsRule.QUIZ_JOKER_DOUBLE.amount());
        jokerFifty.setOnClickListener(v -> useFifty());
        jokerHint.setOnClickListener(v -> useHint());
        jokerDouble.setOnClickListener(v -> useDouble());
        loadQuestions();
    }

    @Override
    protected boolean onQuestionsLoaded(@NonNull List<Question> all) {
        questions = pickQuestions(all);
        if (questions.isEmpty()) {
            return false;
        }
        questionIndex = 0;
        showQuestion();
        return true;
    }

    protected final int questionTotal() {
        return questions.size();
    }

    // --- Soru ---

    private void showQuestion() {
        if (questionIndex >= questions.size()) {
            onQuizWon();
            endGame(GameEndReason.WIN, null, null);
            return;
        }
        current = questions.get(questionIndex);
        resolved = false;
        secondChance = false;

        card.setQuestion(current.getSoruMetni());
        card.setChips(getString(QuestionCard.difficultyName(current.getZorlukSeviyesi())), null);
        PointsRule reward = PointsRule.quizCorrect(current.getZorlukSeviyesi());
        card.setReward(reward == null ? 0 : reward.amount());

        List<String> answers = new ArrayList<>(Arrays.asList(current.getSiklar()));
        Collections.shuffle(answers);
        correctOption = answers.indexOf(current.getDogruCevap());
        for (int i = 0; i < options.size(); i++) {
            QuizOptionView option = options.get(i);
            boolean present = i < answers.size();
            option.setVisibility(present ? View.VISIBLE : View.INVISIBLE);
            if (present) {
                option.bind(LETTERS[i], answers.get(i));
            } else {
                option.setEnabled(false);
            }
        }
        refreshJokers();
        resultPanel.hide();
        scrollToTop();
        onQuestionShown(questionIndex, questions.size());
    }

    private void nextQuestion() {
        questionIndex++;
        showQuestion();
    }

    private void selectOption(int index) {
        if (resolved || isGameEnded()) {
            return;
        }
        QuizOptionView selected = options.get(index);
        selected.startAnimation(AnimationUtils.loadAnimation(this, R.anim.button_click_anim));
        boolean correct = index == correctOption;
        if (!correct && secondChance) {
            // Çift cevap: ilk hak yanlış, ikinci hak kalır
            secondChance = false;
            selected.setState(QuizOptionView.State.FIRST_TRY);
            return;
        }
        resolved = true;
        for (QuizOptionView option : options) {
            option.lock();
        }
        if (correct) {
            onCorrect(selected);
        } else {
            onWrong(selected);
        }
    }

    private void onCorrect(QuizOptionView selected) {
        sounds.play(AppSound.SUCCESS);
        selected.setState(QuizOptionView.State.CORRECT);
        correctCount++;
        PointsRule reward = PointsRule.quizCorrect(current.getZorlukSeviyesi());
        int earned = reward == null ? 0 : earn(reward, 1);
        resultPanel.show(true, R.string.game_result_correct,
                getString(questionIndex + 1 < questions.size() ? R.string.game_next_question : R.string.game_end_win),
                earned > 0 ? PointsFormat.signedGain(earned) : null);
        onQuestionResolved(questionIndex, true);
        steps.schedule(this::nextQuestion, NEXT_AFTER_CORRECT_MS);
    }

    private void onWrong(QuizOptionView selected) {
        sounds.play(AppSound.FAILURE);
        selected.setState(QuizOptionView.State.WRONG);
        if (correctOption >= 0) {
            options.get(correctOption).setState(QuizOptionView.State.CORRECT);
            options.get(correctOption).setEnabled(false);
        }
        resultPanel.show(false, R.string.game_result_wrong, getString(R.string.game_correct_is_green), null);
        onQuestionResolved(questionIndex, false);
        // Kolay soruda yanlış yanıt oyunu bitirir; orta ve zorda puanla devam teklif edilir
        boolean canContinue = current.getZorlukSeviyesi() >= 2;
        steps.schedule(canContinue ? this::offerContinue : this::endAfterWrong, AFTER_WRONG_MS);
    }

    private void endAfterWrong() {
        endGame(GameEndReason.WRONG_ANSWER, current.getDogruCevap(), current.getIpucu());
    }

    // --- Puanla devam ---

    @Override
    protected boolean isWaitingForUser() {
        return super.isWaitingForUser() || (continueDialog != null && continueDialog.isShowing());
    }

    private void offerContinue() {
        if (timeLeft <= 0) {
            endAfterWrong(); // Süre bitti; devam için puan istemek anlamsız
            return;
        }
        pauseGame();
        int price = PointsRule.QUIZ_CONTINUE_AFTER_WRONG.amount(continueMultiplier);
        Dialog dialog = track(GameDialogs.create(this, R.layout.hatali_yanit_pop_up, false));
        continueDialog = dialog;
        ((TextView) dialog.findViewById(R.id.dialogMessage))
                .setText(getString(R.string.game_continue_message, PointsFormat.format(price)));
        ((TextView) dialog.findViewById(R.id.continueBalance))
                .setText(PointsFormat.format(pointsService.balance()));
        TextView countdownText = dialog.findViewById(R.id.continueCountdown);
        CircularProgressIndicator countdownBar = dialog.findViewById(R.id.continueCountdownBar);
        countdownBar.setMax(CONTINUE_SECONDS * 1000);

        continueCountdown = new CountDownTimer(CONTINUE_SECONDS * 1000L, 100) {
            @Override
            public void onTick(long millisLeft) {
                countdownText.setText(PointsFormat.format((int) ((millisLeft + 999) / 1000)));
                countdownBar.setProgressCompat((int) millisLeft, false);
            }

            @Override
            public void onFinish() {
                if (dialog.isShowing()) {
                    endAfterWrong();
                }
            }
        };
        dialog.setOnDismissListener(d -> stopContinueCountdown());
        dialog.findViewById(R.id.continueAccept).setOnClickListener(v -> acceptContinue(dialog, price));
        dialog.findViewById(R.id.continueReject).setOnClickListener(v -> endAfterWrong());
        dialog.show();
        continueCountdown.start();
    }

    private void acceptContinue(Dialog dialog, int price) {
        if (!dialog.isShowing()) {
            return; // Hızlı çift dokunuşta ücret iki kez alınmasın
        }
        if (!pointsService.trySpend(PointsRule.QUIZ_CONTINUE_AFTER_WRONG, continueMultiplier)) {
            Toast.makeText(this, R.string.game_insufficient_title, Toast.LENGTH_SHORT).show();
            return;
        }
        continueMultiplier++;
        dialog.dismiss();
        refreshBalance();
        header.showSpent(price);
        steps.schedule(this::nextQuestion, NEXT_AFTER_CONTINUE_MS);
        resumeGame();
    }

    private void stopContinueCountdown() {
        if (continueCountdown != null) {
            continueCountdown.cancel();
            continueCountdown = null;
        }
    }

    // --- Jokerler ---

    private void refreshJokers() {
        jokerFifty.setState(fiftyUsed ? JokerButton.State.USED
                : doubleActive() ? JokerButton.State.BLOCKED : JokerButton.State.AVAILABLE);
        jokerHint.setState(hintUsed ? JokerButton.State.USED : JokerButton.State.AVAILABLE);
        jokerDouble.setState(doubleUsed ? JokerButton.State.USED : JokerButton.State.AVAILABLE);
    }

    private int doubleQuestionIndex = -1;

    /** Çift cevap bu soruda alındıysa %50 aynı soruda kullanılamaz. */
    private boolean doubleActive() {
        return doubleQuestionIndex == questionIndex;
    }

    /**
     * Jokeri satın alır; puan yetmezse uyarı gösterir. Kontrol ve düşme tek adımda yapılır.
     */
    private boolean buyJoker(boolean alreadyUsed, PointsRule rule) {
        if (alreadyUsed || resolved || isGameEnded()) {
            return false;
        }
        if (!pointsService.trySpend(rule)) {
            sounds.play(AppSound.NO_JOKER);
            track(InsufficientPointsDialog.show(this));
            return false;
        }
        sounds.play(AppSound.JOKER);
        anyJokerUsed = true;
        refreshBalance();
        header.showSpent(rule.amount());
        return true;
    }

    private void useFifty() {
        if (!buyJoker(fiftyUsed, PointsRule.QUIZ_JOKER_FIFTY)) {
            return;
        }
        fiftyUsed = true;
        List<QuizOptionView> wrong = new ArrayList<>();
        for (int i = 0; i < options.size(); i++) {
            if (i != correctOption && options.get(i).isEnabled()) {
                wrong.add(options.get(i));
            }
        }
        Collections.shuffle(wrong);
        for (int i = 0; i < 2 && i < wrong.size(); i++) {
            wrong.get(i).setState(QuizOptionView.State.ELIMINATED);
        }
        refreshJokers();
    }

    private void useHint() {
        if (!buyJoker(hintUsed, PointsRule.QUIZ_JOKER_HINT)) {
            return;
        }
        hintUsed = true;
        refreshJokers();
        track(GameDialogs.message(this, R.drawable.ic_game_hint, R.string.game_joker_hint, current.getIpucu(),
                true, () -> sounds.play(AppSound.COMMON_BUTTON))).show();
    }

    private void useDouble() {
        if (!buyJoker(doubleUsed, PointsRule.QUIZ_JOKER_DOUBLE)) {
            return;
        }
        doubleUsed = true;
        doubleQuestionIndex = questionIndex;
        secondChance = true;
        refreshJokers();
    }

    @Override
    protected void onDestroy() {
        stopContinueCountdown();
        super.onDestroy();
    }
}
