package com.islamyolu.app.game;

import android.content.Context;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.Button;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatTextView;
import androidx.core.content.ContextCompat;

import com.islamyolu.app.Entity.EsmaHusna;
import com.islamyolu.app.R;

/** Esma eşleştirmede bir isim veya anlam kartı. */
public final class MatchCardView extends AppCompatTextView {

    enum State {IDLE, SELECTED, CORRECT, MATCHED, WRONG}

    private static final long FLASH_MS = 650;

    private boolean nameCard;
    private EsmaHusna esma;
    private State state = State.IDLE;
    private final Runnable settle = this::settle;

    public MatchCardView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        float density = getResources().getDisplayMetrics().density;
        setGravity(Gravity.CENTER);
        setMinimumHeight(Math.round(74 * density));
        int horizontal = Math.round(10 * density);
        int vertical = Math.round(8 * density);
        setPadding(horizontal, vertical, horizontal, vertical);
        setClickable(true);
        setFocusable(true);
        setClipToOutline(true);
        TypedValue ripple = new TypedValue();
        context.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, ripple, true);
        setForeground(ContextCompat.getDrawable(context, ripple.resourceId));
    }

    void bindName(@NonNull EsmaHusna item) {
        bind(item, item.getName(), true);
    }

    void bindMeaning(@NonNull EsmaHusna item) {
        bind(item, item.getMeaning(), false);
    }

    private void bind(EsmaHusna item, String text, boolean isName) {
        removeCallbacks(settle);
        esma = item;
        nameCard = isName;
        setTypeface(getTypeface(), isName ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        setText(text);
        setState(State.IDLE);
    }

    @NonNull
    EsmaHusna esma() {
        return esma;
    }

    void setState(@NonNull State newState) {
        removeCallbacks(settle);
        state = newState;
        setSelected(newState == State.SELECTED);
        setEnabled(newState != State.CORRECT && newState != State.MATCHED);
        setAlpha(newState == State.MATCHED ? 0.45f : 1f);
        int idleText = nameCard ? R.color.color_secondary : R.color.color_text_primary;
        switch (newState) {
            case SELECTED:
                style(R.drawable.bg_game_box_focused, idleText);
                break;
            case CORRECT:
                style(R.drawable.bg_game_box_correct, R.color.color_game_on_correct);
                postDelayed(settle, FLASH_MS);
                break;
            case WRONG:
                style(R.drawable.bg_game_box_wrong, R.color.color_error);
                postDelayed(settle, FLASH_MS);
                break;
            case MATCHED:
                style(R.drawable.bg_game_box_done, R.color.color_secondary);
                break;
            default:
                style(nameCard ? R.drawable.bg_game_box_name : R.drawable.bg_game_box, idleText);
                break;
        }
    }

    /** Kısa süreli yeşil/kırmızı görünümden kalıcı duruma geçer. */
    private void settle() {
        setState(state == State.CORRECT ? State.MATCHED : State.IDLE);
    }

    private void style(@DrawableRes int background, @ColorRes int textColor) {
        setBackgroundResource(background);
        setTextColor(ContextCompat.getColor(getContext(), textColor));
    }

    @Override
    public CharSequence getAccessibilityClassName() {
        return Button.class.getName();
    }
}
