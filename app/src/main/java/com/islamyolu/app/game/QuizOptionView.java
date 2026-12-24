package com.islamyolu.app.game;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.islamyolu.app.R;

/** Bilgi yarışması şıkkı: harf (A-D), yanıt metni ve sonuca göre renk/simge. */
public final class QuizOptionView extends LinearLayout {

    enum State {
        /** Seçilebilir. */
        IDLE,
        CORRECT,
        WRONG,
        /** Çift cevap jokerinde yanlış çıkan ilk hak. */
        FIRST_TRY,
        /** %50 jokerinin elediği şık. */
        ELIMINATED
    }

    private final TextView letter;
    private final TextView text;
    private final TextView note;
    private final ImageView icon;

    public QuizOptionView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        inflate(context, R.layout.view_quiz_option, this);
        letter = findViewById(R.id.optionLetter);
        text = findViewById(R.id.optionText);
        note = findViewById(R.id.optionNote);
        icon = findViewById(R.id.optionIcon);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setMinimumHeight(dp(58));
        setPadding(dp(14), dp(8), dp(14), dp(8));
        setClickable(true);
        setFocusable(true);
        setClipToOutline(true);
        TypedValue ripple = new TypedValue();
        context.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, ripple, true);
        setForeground(ContextCompat.getDrawable(context, ripple.resourceId));
        setState(State.IDLE);
    }

    void bind(@NonNull String optionLetter, @NonNull String answer) {
        letter.setText(optionLetter);
        text.setText(answer);
        setContentDescription(getContext().getString(R.string.game_option_description, optionLetter, answer));
        setState(State.IDLE);
    }

    /** Soru sonuçlandı: dokunulamaz ve kalan hak yazısı anlamını yitirir. */
    void lock() {
        setEnabled(false);
        note.setVisibility(GONE);
    }

    void setState(@NonNull State state) {
        setEnabled(state == State.IDLE);
        setAlpha(state == State.ELIMINATED ? 0.4f : 1f);
        text.setPaintFlags(state == State.ELIMINATED
                ? text.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG
                : text.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
        note.setVisibility(state == State.FIRST_TRY ? VISIBLE : GONE);
        icon.setVisibility(state == State.CORRECT || state == State.WRONG ? VISIBLE : GONE);
        switch (state) {
            case CORRECT:
                style(R.drawable.bg_game_box_correct, R.color.color_game_on_correct,
                        R.color.color_header_glass_stroke, R.color.color_game_on_correct);
                icon.setImageResource(R.drawable.ic_game_check);
                icon.setImageTintList(tint(R.color.color_game_on_correct));
                announce(R.string.game_result_correct);
                break;
            case WRONG:
                style(R.drawable.bg_game_box_wrong, R.color.color_error, R.color.color_error, R.color.color_surface);
                icon.setImageResource(R.drawable.ic_game_close);
                icon.setImageTintList(tint(R.color.color_error));
                announce(R.string.game_result_wrong);
                break;
            case FIRST_TRY:
                style(R.drawable.bg_game_box_gold, R.color.color_game_on_gold,
                        R.color.color_game_gold_stroke, R.color.color_on_prayer_active);
                note.setText(R.string.game_one_try_left);
                note.setTextColor(ContextCompat.getColor(getContext(), R.color.color_game_on_gold));
                announce(R.string.game_result_wrong);
                break;
            default:
                style(R.drawable.bg_game_box, R.color.color_text_primary,
                        R.color.color_surface_variant, R.color.color_secondary);
                break;
        }
    }

    private void announce(int resultRes) {
        // Renkle verilen sonuç ekran okuyucuda da duyulsun
        setContentDescription(text.getText() + ", " + getContext().getString(resultRes));
    }

    private void style(@DrawableRes int background, @ColorRes int textColor, @ColorRes int letterBackground,
                       @ColorRes int letterColor) {
        setBackgroundResource(background);
        text.setTextColor(ContextCompat.getColor(getContext(), textColor));
        letter.setTextColor(ContextCompat.getColor(getContext(), letterColor));
        letter.setBackgroundTintList(tint(letterBackground));
    }

    private ColorStateList tint(@ColorRes int color) {
        return ColorStateList.valueOf(ContextCompat.getColor(getContext(), color));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    public CharSequence getAccessibilityClassName() {
        return Button.class.getName();
    }
}
