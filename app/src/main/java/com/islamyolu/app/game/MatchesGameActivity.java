package com.islamyolu.app.game;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AnimationUtils;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.islamyolu.app.Entity.EsmaHusna;
import com.islamyolu.app.R;
import com.islamyolu.app.Rozet.BadgeType;
import com.islamyolu.app.points.PointsFormat;
import com.islamyolu.app.points.PointsRule;
import com.islamyolu.app.sound.AppSound;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Esma eşleştirme: dörderli gruplar halinde isimleri anlamlarıyla eşleştir. */
public class MatchesGameActivity extends BaseGameActivity {

    private static final int SECONDS = 500;
    private static final int PAIRS_PER_ROUND = 4;
    private static final long RESULT_VISIBLE_MS = 1100;
    private static final long NEXT_ROUND_MS = 900;

    private final List<View> rows = new ArrayList<>();
    private final List<MatchCardView> nameCards = new ArrayList<>();
    private final List<MatchCardView> meaningCards = new ArrayList<>();

    /** Oyunun karıştırılmış listesi; gruplar sırayla buradan alınır. */
    private List<EsmaHusna> esmas = new ArrayList<>();
    private int nextEsma = 0;
    private int pairsLeftInRound = 0;
    private boolean anyWrong;

    @Nullable
    private MatchCardView selectedName;
    @Nullable
    private MatchCardView selectedMeaning;

    @Override
    protected int layoutRes() {
        return R.layout.activity_matches_game;
    }

    @Override
    protected int initialSeconds() {
        return SECONDS;
    }

    @Override
    protected void onGameCreated() {
        ((TextView) findViewById(R.id.matchRuleCorrect))
                .setText(PointsFormat.signedGain(PointsRule.MATCH_CORRECT.amount()));
        ((TextView) findViewById(R.id.matchRuleWrong))
                .setText(PointsFormat.signedLoss(PointsRule.MATCH_WRONG.amount()));
        ViewGroup container = findViewById(R.id.matchRows);
        for (int i = 0; i < PAIRS_PER_ROUND; i++) {
            View row = LayoutInflater.from(this).inflate(R.layout.item_match_row, container, false);
            container.addView(row);
            rows.add(row);
            MatchCardView name = row.findViewById(R.id.matchName);
            MatchCardView meaning = row.findViewById(R.id.matchMeaning);
            name.setOnClickListener(v -> selectName(name));
            meaning.setOnClickListener(v -> selectMeaning(meaning));
            nameCards.add(name);
            meaningCards.add(meaning);
        }

        // Listede iki kez geçen isim bir kez sorulur
        Map<String, EsmaHusna> unique = new LinkedHashMap<>();
        for (EsmaHusna esma : new EsmaHusna().getEsmaHusnaListesiniAl()) {
            unique.put(esma.getName(), esma);
        }
        esmas = new ArrayList<>(unique.values());
        Collections.shuffle(esmas);
        showRound();
        startGame();
    }

    private void showRound() {
        if (nextEsma >= esmas.size()) {
            onAllMatched();
            return;
        }
        List<EsmaHusna> round = esmas.subList(nextEsma, Math.min(nextEsma + PAIRS_PER_ROUND, esmas.size()));
        nextEsma += round.size();
        pairsLeftInRound = round.size();
        selectedName = null;
        selectedMeaning = null;
        List<EsmaHusna> names = new ArrayList<>(round);
        List<EsmaHusna> meanings = new ArrayList<>(round);
        Collections.shuffle(names);
        Collections.shuffle(meanings);
        for (int i = 0; i < rows.size(); i++) {
            boolean present = i < round.size(); // Son grup dörtten az olabilir
            rows.get(i).setVisibility(present ? View.VISIBLE : View.GONE);
            if (present) {
                nameCards.get(i).bindName(names.get(i));
                meaningCards.get(i).bindMeaning(meanings.get(i));
            }
        }
        showProgress();
        scrollToTop();
    }

    private void showProgress() {
        header.setTitle(getString(R.string.game_count_progress, correctCount, esmas.size()),
                getString(R.string.game_match_title));
        header.progress().setFraction((float) correctCount / esmas.size(), R.color.color_game_track_done);
    }

    // --- Seçim ---

    private void selectName(MatchCardView card) {
        if (isGameEnded()) {
            return;
        }
        if (selectedName != null && selectedName != card) {
            selectedName.setState(MatchCardView.State.IDLE);
        }
        selectedName = card;
        markSelected(card);
    }

    private void selectMeaning(MatchCardView card) {
        if (isGameEnded()) {
            return;
        }
        if (selectedMeaning != null && selectedMeaning != card) {
            selectedMeaning.setState(MatchCardView.State.IDLE);
        }
        selectedMeaning = card;
        markSelected(card);
    }

    private void markSelected(MatchCardView card) {
        card.setState(MatchCardView.State.SELECTED);
        card.startAnimation(AnimationUtils.loadAnimation(this, R.anim.button_click_anim));
        if (selectedName != null && selectedMeaning != null) {
            MatchCardView name = selectedName;
            MatchCardView meaning = selectedMeaning;
            selectedName = null;
            selectedMeaning = null;
            // Aynı anlama gelen iki isim aynı grupta olabilir; bu yüzden anlam metni karşılaştırılır
            if (name.esma().getMeaning().equals(meaning.esma().getMeaning())) {
                onMatched(name, meaning);
            } else {
                onMismatch(name, meaning);
            }
        }
    }

    private void onMatched(@NonNull MatchCardView name, @NonNull MatchCardView meaning) {
        sounds.play(AppSound.MATCH_SUCCESS);
        name.setState(MatchCardView.State.CORRECT);
        meaning.setState(MatchCardView.State.CORRECT);
        correctCount++;
        pairsLeftInRound--;
        int earned = earn(PointsRule.MATCH_CORRECT, 1);
        resultPanel.showFor(RESULT_VISIBLE_MS, true, R.string.game_match_correct, name.esma().getName(),
                earned > 0 ? PointsFormat.signedGain(earned) : null);
        showProgress();
        checkCountBadges();
        if (pairsLeftInRound == 0) {
            steps.schedule(this::showRound, NEXT_ROUND_MS);
        }
    }

    private void onMismatch(@NonNull MatchCardView name, @NonNull MatchCardView meaning) {
        sounds.play(AppSound.MATCH_FAIL);
        name.setState(MatchCardView.State.WRONG);
        meaning.setState(MatchCardView.State.WRONG);
        anyWrong = true;
        // Ceza yalnızca bakiye yetiyorsa düşülür; ekranda gerçekten düşülen miktar gösterilir
        boolean penalized = pointsService.trySpend(PointsRule.MATCH_WRONG);
        refreshBalance();
        resultPanel.showFor(RESULT_VISIBLE_MS, false, R.string.game_match_wrong, getString(R.string.game_match_retry),
                penalized ? PointsFormat.signedLoss(PointsRule.MATCH_WRONG.amount()) : null);
    }

    // --- Rozetler ---

    private void checkCountBadges() {
        if (correctCount == 50 && !anyWrong) {
            badgeService.enableBadge(BadgeType.ESMA_YARISMA_4);
        }
        if (correctCount == 33) {
            badgeService.enableBadge(BadgeType.ESMA_YARISMA_1);
        }
        if (correctCount == 66) {
            badgeService.enableBadge(BadgeType.ESMA_YARISMA_2);
        }
        if (correctCount == 99) {
            badgeService.enableBadge(BadgeType.ESMA_YARISMA_3);
        }
    }

    private void onAllMatched() {
        badgeService.enableBadge(BadgeType.ESMA_YARISMA_KAZANAN);
        if (!anyWrong) {
            badgeService.enableBadge(BadgeType.ESMA_YARISMA_5);
        }
        endGame(GameEndReason.WIN, null, null);
    }
}
