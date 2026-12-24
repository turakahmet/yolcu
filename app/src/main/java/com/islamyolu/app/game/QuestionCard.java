package com.islamyolu.app.game;

import android.app.Activity;
import android.util.TypedValue;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.islamyolu.app.R;
import com.islamyolu.app.points.PointsFormat;

/** Soru kartı (view_game_question): etiketler, kazanılacak puan ve soru metni. */
final class QuestionCard {

    /** Bu uzunluğun üstündeki sorular daha küçük yazılır. */
    private static final int LONG_QUESTION = 200;

    private final TextView firstChip;
    private final TextView secondChip;
    private final View reward;
    private final TextView rewardText;
    private final TextView question;

    QuestionCard(@NonNull Activity activity) {
        firstChip = activity.findViewById(R.id.gameChipFirst);
        secondChip = activity.findViewById(R.id.gameChipSecond);
        reward = activity.findViewById(R.id.gameReward);
        rewardText = activity.findViewById(R.id.gameRewardText);
        question = activity.findViewById(R.id.gameQuestionText);
    }

    void setQuestion(@NonNull String text) {
        question.setText(text);
        question.setTextSize(TypedValue.COMPLEX_UNIT_SP, text.length() > LONG_QUESTION ? 16 : 19);
    }

    void setChips(@Nullable CharSequence first, @Nullable CharSequence second) {
        setChip(firstChip, first);
        setChip(secondChip, second);
    }

    private static void setChip(TextView chip, @Nullable CharSequence text) {
        chip.setText(text);
        chip.setVisibility(text == null ? View.GONE : View.VISIBLE);
    }

    /** @param amount kazanılacak puan; 0 veya altı gösterilmez */
    void setReward(int amount) {
        reward.setVisibility(amount > 0 ? View.VISIBLE : View.INVISIBLE);
        rewardText.setText(PointsFormat.signedGain(amount));
        rewardText.setContentDescription(rewardText.getContext()
                .getString(R.string.game_reward_description, PointsFormat.format(amount)));
    }

    /** Sorunun zorluk adı (1 kolay, 2 orta, 3 zor). */
    @StringRes
    static int difficultyName(int difficulty) {
        switch (difficulty) {
            case 1:
                return R.string.game_difficulty_easy;
            case 2:
                return R.string.game_difficulty_medium;
            default:
                return R.string.game_difficulty_hard;
        }
    }
}
