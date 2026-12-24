package com.islamyolu.app.game;

import android.content.res.ColorStateList;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.islamyolu.app.R;
import com.islamyolu.app.points.PointsFormat;

/** Oyunların ortak yeşil başlığı (view_game_header): puan, başlık, kalan süre ve ilerleme. */
final class GameHeader {

    /** Son saniyelerde süre uyarı renginde yazılır. */
    private static final int LOW_TIME_SECONDS = 10;
    private static final long SPENT_VISIBLE_MS = 900;

    private final View root;
    private final TextView points;
    private final TextView title;
    private final TextView subtitle;
    private final TextView timer;
    private final ImageView timerIcon;
    private final GameProgressView progress;

    private final Runnable restorePoints = this::renderBalance;
    private int balance;
    private boolean showingSpent;

    GameHeader(@NonNull View root) {
        this.root = root;
        points = root.findViewById(R.id.gamePoints);
        title = root.findViewById(R.id.gameTitle);
        subtitle = root.findViewById(R.id.gameSubtitle);
        timer = root.findViewById(R.id.gameTimer);
        timerIcon = root.findViewById(R.id.gameTimerIcon);
        progress = root.findViewById(R.id.gameProgress);
    }

    @NonNull
    View view() {
        return root;
    }

    @NonNull
    GameProgressView progress() {
        return progress;
    }

    /** Yer çok darsa (yatayda açık klavye) satırlar gizlenir; durum çubuğunun payı kalır. */
    void setCollapsed(boolean collapsed) {
        ViewGroup group = (ViewGroup) root;
        for (int i = 0; i < group.getChildCount(); i++) {
            group.getChildAt(i).setVisibility(collapsed ? View.GONE : View.VISIBLE);
        }
    }

    void setBalance(int balance) {
        this.balance = balance;
        if (!showingSpent) {
            renderBalance();
        }
    }

    /** Harcanan puanı kısa süre bakiyenin yerinde gösterir (ör. -120), sonra bakiyeye döner. */
    void showSpent(int amount) {
        showingSpent = true;
        points.setText(PointsFormat.signedLoss(amount));
        points.setTextColor(ContextCompat.getColor(root.getContext(), R.color.color_countdown_urgent));
        points.removeCallbacks(restorePoints);
        points.postDelayed(restorePoints, SPENT_VISIBLE_MS);
    }

    private void renderBalance() {
        showingSpent = false;
        String text = PointsFormat.format(balance);
        points.setText(text);
        points.setTextColor(ContextCompat.getColor(root.getContext(), R.color.color_on_header));
        points.setContentDescription(root.getContext().getString(R.string.game_points_description, text));
    }

    void setTitle(@NonNull CharSequence titleText, @Nullable CharSequence subtitleText) {
        title.setText(titleText);
        subtitle.setText(subtitleText);
        subtitle.setVisibility(subtitleText == null ? View.GONE : View.VISIBLE);
    }

    void setTime(int seconds) {
        String text = GameClock.format(seconds);
        timer.setText(text);
        timer.setContentDescription(root.getContext().getString(R.string.game_time_description, text));
        int color = ContextCompat.getColor(root.getContext(),
                seconds <= LOW_TIME_SECONDS ? R.color.color_countdown_urgent : R.color.color_on_header);
        timer.setTextColor(color);
        timerIcon.setImageTintList(ColorStateList.valueOf(color));
    }
}
