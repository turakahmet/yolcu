package com.islamyolu.app.game;

import android.animation.ValueAnimator;
import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.text.TextUtils;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.LayoutRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;

import com.islamyolu.app.R;
import com.islamyolu.app.points.PointsFormat;

/** Oyun pencerelerinin ortak görünümü: yuvarlak köşeli kart, dar ve geniş pencereye uyan genişlik. */
public final class GameDialogs {

    private static final int MAX_WIDTH_DP = 420;
    private static final int SIDE_MARGIN_DP = 24;
    private static final long COUNT_ANIMATION_MS = 1200;

    private GameDialogs() {
    }

    /** Pencereyi hazırlar; göstermek çağırana aittir. */
    @NonNull
    static Dialog create(@NonNull Context context, @LayoutRes int layout, boolean cancelable) {
        Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(layout);
        dialog.setCancelable(cancelable);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            Configuration config = context.getResources().getConfiguration();
            int widthDp = Math.min(MAX_WIDTH_DP, config.screenWidthDp - 2 * SIDE_MARGIN_DP);
            window.setLayout(Math.round(widthDp * context.getResources().getDisplayMetrics().density),
                    WindowManager.LayoutParams.WRAP_CONTENT);
        }
        return dialog;
    }

    /** Tek düğmeli bilgi penceresi (ipucu, yetersiz puan). */
    @NonNull
    public static Dialog message(@NonNull Context context, @DrawableRes int icon, @StringRes int title,
                                 @Nullable CharSequence message, boolean cancelable, @NonNull Runnable onButton) {
        Dialog dialog = create(context, R.layout.game_message_popup, cancelable);
        setIcon(dialog, icon, R.color.color_surface_variant, R.color.color_secondary);
        ((TextView) dialog.findViewById(R.id.dialogTitle)).setText(title);
        ((TextView) dialog.findViewById(R.id.dialogMessage)).setText(message);
        dialog.findViewById(R.id.dialogButton).setOnClickListener(v -> {
            onButton.run();
            dialog.dismiss();
        });
        return dialog;
    }

    /** İki seçenekli pencere (çıkış onayı, yeniden deneme); geri tuşuyla kapanmaz. */
    @NonNull
    static Dialog confirm(@NonNull Context context, @DrawableRes int icon, @StringRes int title,
                          @StringRes int message, @StringRes int accept, @NonNull Runnable onAccept,
                          @StringRes int reject, @NonNull Runnable onReject) {
        Dialog dialog = message(context, icon, title, context.getString(message), false, onAccept);
        ((TextView) dialog.findViewById(R.id.dialogButton)).setText(accept);
        TextView second = dialog.findViewById(R.id.dialogSecondButton);
        second.setVisibility(View.VISIBLE);
        second.setText(reject);
        second.setOnClickListener(v -> {
            onReject.run();
            dialog.dismiss();
        });
        return dialog;
    }

    /**
     * Oyun sonu penceresi.
     *
     * @param answer gösterilecek doğru yanıt; yoksa null
     * @param hint   yanıtın açıklaması; yoksa null
     */
    @NonNull
    static Dialog end(@NonNull Context context, @NonNull GameEndReason reason, int correctCount, int profit,
                      @Nullable String answer, @Nullable String hint, @NonNull Runnable onClose) {
        Dialog dialog = create(context, R.layout.end_game_popup, false);
        setIcon(dialog, reason.icon, reason.circleColor, reason.iconColor);
        ((TextView) dialog.findViewById(R.id.dialogTitle)).setText(reason.title);

        View answerBox = dialog.findViewById(R.id.endAnswerBox);
        TextView hintView = dialog.findViewById(R.id.endHint);
        answerBox.setVisibility(TextUtils.isEmpty(answer) ? View.GONE : View.VISIBLE);
        ((TextView) dialog.findViewById(R.id.endAnswer))
                .setText(context.getString(R.string.game_answer_was, answer));
        hintView.setText(hint);
        hintView.setVisibility(TextUtils.isEmpty(hint) ? View.GONE : View.VISIBLE);

        TextView countView = dialog.findViewById(R.id.endCorrectCount);
        TextView pointsView = dialog.findViewById(R.id.endPoints);
        ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(COUNT_ANIMATION_MS);
        animator.addUpdateListener(animation -> {
            float part = animation.getAnimatedFraction();
            countView.setText(PointsFormat.format(Math.round(correctCount * part)));
            pointsView.setText(PointsFormat.signedGain(Math.round(profit * part)));
        });
        dialog.setOnDismissListener(d -> animator.cancel());
        animator.start();

        dialog.findViewById(R.id.dialogButton).setOnClickListener(v -> {
            dialog.dismiss();
            onClose.run();
        });
        return dialog;
    }

    private static void setIcon(Dialog dialog, @DrawableRes int icon, @ColorRes int circle, @ColorRes int tint) {
        Context context = dialog.getContext();
        ImageView view = dialog.findViewById(R.id.dialogIcon);
        view.setImageResource(icon);
        view.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(context, tint)));
        view.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(context, circle)));
    }
}
