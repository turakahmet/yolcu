package com.islamyolu.app.game;

import android.content.Context;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.islamyolu.app.R;
import com.islamyolu.app.points.PointsFormat;

/** Joker düğmesi: adı ve puan ücreti aynı düğmede; kullanılınca ücretin yerine "Kullanıldı" yazar. */
public final class JokerButton extends LinearLayout {

    enum State {
        AVAILABLE,
        /** Bu soruda kullanılamaz, sonraki soruda yeniden açılır. */
        BLOCKED,
        USED
    }

    private final TextView title;
    private final TextView cost;
    private final android.view.View coin;
    private String name = "";
    private String price = "";

    public JokerButton(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        inflate(context, R.layout.view_game_joker, this);
        title = findViewById(R.id.jokerTitle);
        cost = findViewById(R.id.jokerCost);
        coin = findViewById(R.id.jokerCoin);
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER);
        setMinimumHeight(Math.round(60 * getResources().getDisplayMetrics().density));
        int padding = Math.round(6 * getResources().getDisplayMetrics().density);
        setPadding(padding, padding, padding, padding);
        setClickable(true);
        setFocusable(true);
        setClipToOutline(true);
        TypedValue ripple = new TypedValue();
        context.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, ripple, true);
        setForeground(ContextCompat.getDrawable(context, ripple.resourceId));
    }

    void bind(@NonNull String jokerName, int amount) {
        name = jokerName;
        price = PointsFormat.format(amount);
        title.setText(jokerName);
        setState(State.AVAILABLE);
    }

    void setState(@NonNull State state) {
        boolean used = state == State.USED;
        boolean available = state == State.AVAILABLE;
        setEnabled(available);
        setAlpha(available ? 1f : 0.6f);
        setBackgroundResource(available ? R.drawable.bg_game_action : R.drawable.bg_game_action_off);
        int color = ContextCompat.getColor(getContext(),
                available ? R.color.color_secondary : R.color.color_text_secondary);
        title.setTextColor(color);
        cost.setTextColor(color);
        coin.setVisibility(used ? GONE : VISIBLE);
        cost.setText(used ? getContext().getString(R.string.game_joker_used) : price);
        cost.setTextSize(TypedValue.COMPLEX_UNIT_SP, used ? 12 : 15);
        setContentDescription(used
                ? getContext().getString(R.string.game_joker_used_description, name)
                : getContext().getString(R.string.game_joker_description, name, price));
    }

    @Override
    public CharSequence getAccessibilityClassName() {
        return Button.class.getName();
    }
}
