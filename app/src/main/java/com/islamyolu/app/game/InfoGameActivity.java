package com.islamyolu.app.game;

import androidx.annotation.NonNull;

import com.islamyolu.app.Entity.Question;
import com.islamyolu.app.R;
import com.islamyolu.app.Rozet.BadgeType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Bilgi yarışması: kolaydan zora 15 soru, 150 saniye. */
public class InfoGameActivity extends BaseQuizActivity {

    private static final int SECONDS = 150;
    private static final int QUESTIONS_PER_LEVEL = 5;

    @Override
    protected int initialSeconds() {
        return SECONDS;
    }

    @NonNull
    @Override
    protected List<Question> pickQuestions(@NonNull List<Question> all) {
        return pickByDifficulty(all, QUESTIONS_PER_LEVEL);
    }

    /** Her zorluktan rastgele sorular seçer; sıra kolay, orta, zor. */
    @NonNull
    static List<Question> pickByDifficulty(@NonNull List<Question> all, int perLevel) {
        List<Question> picked = new ArrayList<>();
        for (int difficulty = 1; difficulty <= 3; difficulty++) {
            List<Question> level = new ArrayList<>();
            for (Question question : all) {
                if (question.getZorlukSeviyesi() == difficulty) {
                    level.add(question);
                }
            }
            Collections.shuffle(level);
            picked.addAll(level.subList(0, Math.min(perLevel, level.size())));
        }
        return picked;
    }

    @Override
    protected void onQuestionShown(int index, int total) {
        if (index == 0) {
            header.progress().setStepCount(total);
        }
        header.setTitle(getString(R.string.game_question_progress, index + 1, total), null);
        header.progress().setStep(index, GameProgressView.Step.CURRENT);
    }

    @Override
    protected void onQuestionResolved(int index, boolean correct) {
        header.progress().setStep(index, correct ? GameProgressView.Step.DONE : GameProgressView.Step.MISSED);
        if (correct && correctCount == 3) {
            badgeService.enableBadge(BadgeType.BILGI_YARISMA_1);
        }
        if (correct && correctCount == 10) {
            badgeService.enableBadge(BadgeType.BILGI_YARISMA_2);
        }
    }

    @Override
    protected void onQuizWon() {
        if (timeLeft >= 20) {
            badgeService.enableBadge(BadgeType.BILGI_YARISMA_3);
        }
        badgeService.enableBadge(BadgeType.BILGI_YARISMA_KAZANAN);
        if (!anyJokerUsed) {
            badgeService.enableBadge(BadgeType.BILGI_YARISMA_4);
        }
    }
}
