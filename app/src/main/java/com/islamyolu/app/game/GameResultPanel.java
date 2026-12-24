package com.islamyolu.app.game;

import android.content.res.ColorStateList;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;

import com.islamyolu.app.R;

/**
 * Ekranın alt bölümü: normalde işlemler (joker, Onayla) durur, yanıttan sonra yerini kısa süre
 * doğru/yanlış satırına bırakır. İki görünüm aynı alanı kullandığından ekran zıplamaz.
 */
final class GameResultPanel {

    private static final long FADE_MS = 160;

    private final View panel;
    private final View actions;
    private final View result;
    private final ImageView icon;
    private final TextView title;
    private final TextView text;
    private final TextView points;
    private final Runnable hide = this::hide;
    private boolean showingResult;
    private boolean collapsed;

    GameResultPanel(@NonNull View panel) {
        this.panel = panel;
        actions = panel.findViewById(R.id.gameActions);
        result = panel.findViewById(R.id.gameResult);
        icon = result.findViewById(R.id.gameResultIcon);
        title = result.findViewById(R.id.gameResultTitle);
        text = result.findViewById(R.id.gameResultText);
        points = result.findViewById(R.id.gameResultPoints);
    }

    @NonNull
    View view() {
        return panel;
    }

    void show(boolean correct, @StringRes int titleRes, @NonNull CharSequence detail, @Nullable String pointsText) {
        panel.removeCallbacks(hide);
        int accent = ContextCompat.getColor(panel.getContext(), correct ? R.color.color_secondary : R.color.color_error);
        int circle = ContextCompat.getColor(panel.getContext(), correct ? R.color.color_game_correct : R.color.color_error);
        icon.setImageResource(correct ? R.drawable.ic_game_check : R.drawable.ic_game_close);
        icon.setBackgroundTintList(ColorStateList.valueOf(circle));
        title.setText(titleRes);
        title.setTextColor(accent);
        text.setText(detail);
        points.setText(pointsText);
        points.setTextColor(accent);
        points.setVisibility(pointsText == null ? View.GONE : View.VISIBLE);
        panel.setBackgroundColor(ContextCompat.getColor(panel.getContext(),
                correct ? R.color.color_surface_variant : R.color.color_game_wrong_container));
        showingResult = true;
        applyVisibility();
        result.setAlpha(0f);
        result.animate().alpha(1f).setDuration(FADE_MS).start();
    }

    /** Sonucu gösterir ve verilen süre sonunda işlemlere kendiliğinden döner. */
    void showFor(long millis, boolean correct, @StringRes int titleRes, @NonNull CharSequence detail,
                 @Nullable String pointsText) {
        show(correct, titleRes, detail, pointsText);
        panel.postDelayed(hide, millis);
    }

    void hide() {
        panel.removeCallbacks(hide);
        panel.setBackgroundColor(ContextCompat.getColor(panel.getContext(), R.color.color_surface));
        showingResult = false;
        applyVisibility();
    }

    /** Yer çok darsa (yatayda açık klavye) bölüm gizlenir; onay klavyeden verilir. */
    void setCollapsed(boolean collapsed) {
        this.collapsed = collapsed;
        applyVisibility();
    }

    private void applyVisibility() {
        // Gizli olan da yer kaplar; ikisi yer değiştirirken bölümün yüksekliği değişmez
        actions.setVisibility(collapsed ? View.GONE : showingResult ? View.INVISIBLE : View.VISIBLE);
        result.setVisibility(collapsed ? View.GONE : showingResult ? View.VISIBLE : View.INVISIBLE);
    }
}
