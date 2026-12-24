package com.islamyolu.app.game;

import android.content.Context;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.Gravity;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.appcompat.widget.AppCompatTextView;
import androidx.core.content.ContextCompat;

import com.islamyolu.app.R;

/** Kelime oyununda tek harflik kutu; yalnızca gösterir, yazmayı {@link WordBoardView} yönetir. */
final class LetterTileView extends AppCompatTextView {

    enum Mark {
        NONE,
        /** Jokerle açıldı; değiştirilemez. */
        REVEALED,
        CORRECT,
        WRONG
    }

    private Mark mark = Mark.NONE;
    private boolean active;

    LetterTileView(@NonNull Context context, int heightPx) {
        super(context);
        setGravity(Gravity.CENTER);
        setIncludeFontPadding(false);
        setSingleLine(true);
        setTypeface(Typeface.DEFAULT_BOLD);
        // Büyük yazı ayarında harf kutunun dışına taşmasın
        float density = getResources().getDisplayMetrics().density;
        float wanted = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 24, getResources().getDisplayMetrics());
        setTextSize(TypedValue.COMPLEX_UNIT_PX, Math.min(wanted, heightPx - 20 * density));
        refresh();
    }

    boolean isFilled() {
        return length() > 0;
    }

    /** Kullanıcı bu kutuya yazabilir mi. */
    boolean isOpen() {
        return mark != Mark.REVEALED;
    }

    void setLetter(@NonNull String letter) {
        setText(letter);
        refresh();
    }

    @NonNull
    Mark mark() {
        return mark;
    }

    void setMark(@NonNull Mark mark) {
        this.mark = mark;
        refresh();
    }

    /** Sıradaki harfin yazılacağı kutu. */
    void setActive(boolean active) {
        this.active = active;
        refresh();
    }

    private void refresh() {
        switch (mark) {
            case REVEALED:
                style(R.drawable.bg_game_box_gold, R.color.color_game_on_gold);
                break;
            case CORRECT:
                style(R.drawable.bg_game_box_correct, R.color.color_game_on_correct);
                break;
            case WRONG:
                style(R.drawable.bg_game_box_wrong, R.color.color_error);
                break;
            default:
                style(active ? R.drawable.bg_game_box_focused
                        : isFilled() ? R.drawable.bg_game_box_filled : R.drawable.bg_game_box,
                        R.color.color_text_primary);
                break;
        }
    }

    private void style(@DrawableRes int background, @ColorRes int textColor) {
        setBackgroundResource(background);
        setPadding(0, 0, 0, 0); // Arka plan kendi iç boşluğunu getirmesin
        setTextColor(ContextCompat.getColor(getContext(), textColor));
    }
}
