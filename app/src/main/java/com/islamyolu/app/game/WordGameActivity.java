package com.islamyolu.app.game;

import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.islamyolu.app.Entity.Question;
import com.islamyolu.app.R;
import com.islamyolu.app.Rozet.BadgeType;
import com.islamyolu.app.points.InsufficientPointsDialog;
import com.islamyolu.app.points.PointsFormat;
import com.islamyolu.app.points.PointsRule;
import com.islamyolu.app.sound.AppSound;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Kelime oyunu: yanıtı harf harf yaz; istenirse puanla harf açılır. */
public class WordGameActivity extends BaseGameActivity implements WordBoardView.Listener {

    private static final int SECONDS = 240;
    private static final int QUESTIONS_PER_LEVEL = 5;
    private static final long NEXT_AFTER_CORRECT_MS = 2000;
    /** Jokerle açılan harf yerine oturmadan önce kısa süre karışık harfler döner. */
    private static final long REVEAL_MS = 1000;
    private static final long REVEAL_STEP_MS = 70;

    /** Klavye açıkken bundan az yükseklik kalırsa başlık ve düğmeler kutulara yer açar. */
    private static final int CRAMPED_HEIGHT_DP = 240;
    private static final int KEYBOARD_AUTO_HEIGHT_DP = 480;

    private final Random random = new Random();

    private QuestionCard card;
    private WordBoardView board;
    private TextView wrongMessage;
    private View jokerButton;
    private View confirmButton;

    private List<Question> questions = new ArrayList<>();
    private int questionIndex = 0;
    private Question current;
    /** Kutulara dağıtılan yanıt: büyük harf, boşluksuz. */
    private String answer = "";

    private boolean resolved = true;
    private boolean revealing;
    private int revealedInQuestion;
    private boolean anyJokerUsed;
    private boolean keyboardOffered;

    @Override
    protected int layoutRes() {
        return R.layout.activity_word_game;
    }

    @Override
    protected int initialSeconds() {
        return SECONDS;
    }

    @Override
    protected boolean usesKeyboard() {
        return true;
    }

    @Override
    protected void onGameCreated() {
        card = new QuestionCard(this);
        board = findViewById(R.id.wordBoard);
        board.setListener(this);
        wrongMessage = findViewById(R.id.wrongMessage);
        jokerButton = findViewById(R.id.letterJokerButton);
        confirmButton = findViewById(R.id.confirmButton);
        String price = PointsFormat.format(PointsRule.WORD_JOKER_LETTER.amount());
        ((TextView) findViewById(R.id.letterJokerCost)).setText(price);
        jokerButton.setContentDescription(getString(R.string.game_request_letter_description, price));
        jokerButton.setClipToOutline(true);
        jokerButton.setOnClickListener(v -> revealLetter());
        confirmButton.setOnClickListener(v -> checkAnswer());
        refreshActions();
        watchKeyboard();
        loadQuestions();
    }

    /** Yatay ekranda klavye açılınca kalan yer kutulara ayrılır; klavye kapanınca eski düzen döner. */
    private void watchKeyboard() {
        View root = (View) header.view().getParent();
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            int free = v.getHeight() - insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
                    - insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
            boolean cramped = v.getHeight() > 0 && insets.isVisible(WindowInsetsCompat.Type.ime())
                    && free < CRAMPED_HEIGHT_DP * getResources().getDisplayMetrics().density;
            header.setCollapsed(cramped);
            resultPanel.setCollapsed(cramped);
            board.bringCursorIntoView();
            return insets;
        });
    }

    /** Soruyu gösteren pencere öne gelince klavye bir kez kendiliğinden açılır; yatayda soruyu örtmesin. */
    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && !keyboardOffered && current != null
                && getResources().getConfiguration().screenHeightDp >= KEYBOARD_AUTO_HEIGHT_DP) {
            keyboardOffered = true;
            board.post(board::showKeyboard);
        }
    }

    @Override
    protected boolean onQuestionsLoaded(@NonNull List<Question> all) {
        List<Question> suitable = new ArrayList<>();
        for (Question question : all) {
            if (question.isDogruCevapWordGame()) {
                suitable.add(question);
            }
        }
        questions = InfoGameActivity.pickByDifficulty(suitable, QUESTIONS_PER_LEVEL);
        if (questions.isEmpty()) {
            return false;
        }
        questionIndex = 0;
        header.progress().setStepCount(questions.size());
        showQuestion();
        return true;
    }

    @Nullable
    @Override
    protected String answerWhenTimeIsUp() {
        return current == null ? null : current.getDogruCevap();
    }

    // --- Soru ---

    private void showQuestion() {
        current = questions.get(questionIndex);
        String[] words = WordAnswer.words(current.getDogruCevap());
        answer = TextUtils.join("", words);
        resolved = false;
        revealing = false;
        revealedInQuestion = 0;

        header.setTitle(getString(R.string.game_question_progress, questionIndex + 1, questions.size()), null);
        header.progress().setStep(questionIndex, GameProgressView.Step.CURRENT);
        card.setQuestion(current.getSoruMetni());
        String length = getResources().getQuantityString(
                current.isNumeric() ? R.plurals.game_digit_count : R.plurals.game_letter_count,
                answer.length(), answer.length());
        if (words.length > 1) {
            card.setChips(getResources().getQuantityString(R.plurals.game_word_count, words.length, words.length), length);
        } else {
            card.setChips(length, null);
        }
        refreshReward();
        board.showWords(words, current.isNumeric());
        wrongMessage.setVisibility(View.INVISIBLE);
        resultPanel.hide();
        refreshActions();
        scrollToTop();
        board.bringCursorIntoView();
    }

    @Override
    public void onLettersEdited() {
        clearWrongMarks();
        refreshActions();
    }

    private void clearWrongMarks() {
        if (wrongMessage.getVisibility() == View.VISIBLE) {
            wrongMessage.setVisibility(View.INVISIBLE);
            board.clearWrong();
        }
    }

    private void refreshActions() {
        confirmButton.setEnabled(!resolved && !revealing && board.isComplete());
        boolean jokerEnabled = !resolved && !revealing && !board.openTiles().isEmpty();
        jokerButton.setEnabled(jokerEnabled);
        jokerButton.setAlpha(jokerEnabled ? 1f : 0.5f);
    }

    private int remainingLetters() {
        return Math.max(0, answer.length() - revealedInQuestion);
    }

    private void refreshReward() {
        card.setReward(PointsRule.WORD_CORRECT_PER_LETTER.amount(remainingLetters()));
    }

    // --- Yanıt ---

    @Override
    public void onSubmit() {
        checkAnswer();
    }

    private void checkAnswer() {
        if (resolved || revealing || isGameEnded() || !board.isComplete()) {
            return; // Sonuçlanan soruya klavyedeki onay tuşu ikinci kez puan vermez
        }
        if (WordAnswer.matches(board.text(), answer)) {
            onCorrect();
        } else {
            onWrong();
        }
    }

    private void onCorrect() {
        resolved = true;
        sounds.play(AppSound.SUCCESS);
        board.showCorrect(answer); // S yerine Ş gibi doğru yazılışı da gösterir
        correctCount++;
        int earned = earn(PointsRule.WORD_CORRECT_PER_LETTER, remainingLetters());
        header.progress().setStep(questionIndex, GameProgressView.Step.DONE);
        boolean last = questionIndex + 1 >= questions.size();
        resultPanel.show(true, R.string.game_result_correct,
                getString(last ? R.string.game_end_win : R.string.game_next_question),
                earned > 0 ? PointsFormat.signedGain(earned) : null);
        refreshActions();
        if (revealedInQuestion == 0) {
            badgeService.enableBadge(BadgeType.KELIME_YARISMA_1);
        }
        if (correctCount == 10) {
            badgeService.enableBadge(BadgeType.KELIME_YARISMA_2);
        }
        steps.schedule(() -> {
            if (last) {
                win();
            } else {
                questionIndex++;
                showQuestion();
            }
        }, NEXT_AFTER_CORRECT_MS);
    }

    private void onWrong() {
        sounds.play(AppSound.FAILURE);
        board.showWrong();
        wrongMessage.setVisibility(View.VISIBLE);
    }

    private void win() {
        if (timeLeft >= 20) {
            badgeService.enableBadge(BadgeType.KELIME_YARISMA_3);
        }
        badgeService.enableBadge(BadgeType.KELIME_YARISMA_KAZANAN);
        if (!anyJokerUsed) {
            badgeService.enableBadge(BadgeType.KELIME_YARISMA_4);
        }
        endGame(GameEndReason.WIN, null, null);
    }

    // --- Harf jokeri ---

    private void revealLetter() {
        if (resolved || revealing || isGameEnded()) {
            return;
        }
        List<Integer> closed = board.openTiles();
        if (closed.isEmpty()) {
            return; // Açılacak harf yokken ücret alınmaz
        }
        if (!pointsService.trySpend(PointsRule.WORD_JOKER_LETTER)) {
            sounds.play(AppSound.NO_JOKER);
            track(InsufficientPointsDialog.show(this));
            return;
        }
        sounds.play(AppSound.HINT_JOKER);
        refreshBalance();
        header.showSpent(PointsRule.WORD_JOKER_LETTER.amount());
        anyJokerUsed = true;
        revealing = true;
        revealedInQuestion++;
        refreshReward();
        clearWrongMarks();

        int index = closed.get(random.nextInt(closed.size()));
        board.reserveForJoker(index);
        refreshActions();
        spinLetter(index, System.currentTimeMillis() + REVEAL_MS);
    }

    private void spinLetter(int index, long endTime) {
        if (System.currentTimeMillis() < endTime) {
            char first = current.isNumeric() ? '0' : 'A';
            int count = current.isNumeric() ? 10 : 26;
            board.setRevealedLetter(index, (char) (first + random.nextInt(count)));
            board.postDelayed(() -> spinLetter(index, endTime), REVEAL_STEP_MS);
        } else {
            board.setRevealedLetter(index, answer.charAt(index));
            revealing = false;
            refreshActions();
        }
    }
}
