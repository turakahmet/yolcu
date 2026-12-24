package com.islamyolu.app.game;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.islamyolu.app.Entity.Question;
import com.islamyolu.app.Entity.SoruTip;
import com.islamyolu.app.R;
import com.islamyolu.app.Rozet.BadgeType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Kategori yarışmaları (Kur'an, Siyer, Peygamberler Tarihi, İslam Tarihi): seçilen süre içinde
 * olabildiğince çok doğru yanıt. Başlıktaki çubuk kalan süreyi gösterir.
 */
public class GenericGameActivity extends BaseQuizActivity {

    private static final int DEFAULT_SECONDS = 60;
    /** Zor seviye; diğer değerler Normal kabul edilir. */
    private static final int LEVEL_HARD = 1;
    private static final int BADGE_CORRECT_COUNT = 10;

    private SoruTip category;
    private int totalSeconds = DEFAULT_SECONDS;
    private boolean hard;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        category = SoruTip.fromValue(getIntent().getStringExtra("gameType"));
        totalSeconds = Math.max(1, getIntent().getIntExtra("sure", DEFAULT_SECONDS));
        hard = getIntent().getIntExtra("seviye", 0) == LEVEL_HARD;
        super.onCreate(savedInstanceState);
        if (category == null) {
            finish(); // Kategori belirtilmeden açılamaz
        }
    }

    @Override
    protected int initialSeconds() {
        return totalSeconds;
    }

    @NonNull
    @Override
    protected List<Question> pickQuestions(@NonNull List<Question> all) {
        // Normal: kolay ve orta; Zor: orta ve zor sorular
        int from = hard ? 2 : 1;
        List<Question> picked = new ArrayList<>();
        for (Question question : all) {
            int difficulty = question.getZorlukSeviyesi();
            if (question.getSoruTipleri() != null && question.getSoruTipleri().contains(category)
                    && difficulty >= from && difficulty <= from + 1) {
                picked.add(question);
            }
        }
        Collections.shuffle(picked);
        return picked;
    }

    @Override
    protected void onQuestionShown(int index, int total) {
        showScore();
        onTimeChanged();
    }

    private void showScore() {
        header.setTitle(getString(categoryName()), getString(R.string.game_correct_count, correctCount));
    }

    @Override
    protected void onTimeChanged() {
        header.progress().setFraction((float) timeLeft / totalSeconds, R.color.color_highlight);
    }

    @Override
    protected void onQuestionResolved(int index, boolean correct) {
        showScore();
        if (correct && correctCount == BADGE_CORRECT_COUNT) {
            badgeService.enableBadge(scoreBadge());
        }
    }

    @Override
    protected void onQuizWon() {
        // Kategori yarışmalarında bütün soruları bitirmeye bağlı rozet yok
    }

    @StringRes
    private int categoryName() {
        switch (category) {
            case KURAN:
                return R.string.yarisma_kuran;
            case SIYER:
                return R.string.siyeri_nebi;
            case PEYGAMBERLER_TARIHI:
                return R.string.peygamberler_tarihi;
            default:
                return R.string.islam_tarihi;
        }
    }

    /** Seçilen kategori ve seviyede 10 doğru yanıtın rozeti. */
    @NonNull
    private BadgeType scoreBadge() {
        switch (category) {
            case KURAN:
                return hard ? BadgeType.KURAN_YARISMA_2 : BadgeType.KURAN_YARISMA_1;
            case SIYER:
                return hard ? BadgeType.SIYER_YARISMA_2 : BadgeType.SIYER_YARISMA_1;
            case PEYGAMBERLER_TARIHI:
                return hard ? BadgeType.PEYGAMBERLER_YARISMA_2 : BadgeType.PEYGAMBERLER_YARISMA_1;
            default:
                return hard ? BadgeType.ISLAMTARIHI_YARISMA_2 : BadgeType.ISLAMTARIHI_YARISMA_1;
        }
    }
}
