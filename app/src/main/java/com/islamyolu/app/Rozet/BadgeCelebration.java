package com.islamyolu.app.Rozet;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.islamyolu.app.IslamYoluApplication;
import com.islamyolu.app.R;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Kazanılan rozeti, oyunu durdurmadan ekranın üstünde kısa süre gösterir. Oyun açılırken veya
 * biterken kazanılan rozetler kuyrukta bekler; öndeki ekranda, üstü bir pencereyle kapalı değilken
 * sırayla gösterilir. Bütün çağrılar ana iş parçacığındandır.
 */
public final class BadgeCelebration implements Application.ActivityLifecycleCallbacks {

    private static final long VISIBLE_MS = 3200;
    /** Bundan kısa görünen kart görülmemiş sayılır ve yeniden gösterilir */
    private static final long SEEN_MS = 1500;
    private static final long ANIMATION_MS = 250;

    private final Deque<BadgeType> queue = new ArrayDeque<>();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ViewTreeObserver.OnWindowFocusChangeListener focusListener = this::onFocusChanged;
    private final Runnable timeout = this::finishShown;

    @Nullable
    private Activity activity;
    @Nullable
    private View card;
    @Nullable
    private BadgeType shown;
    private long shownAt;

    public BadgeCelebration(@NonNull Application application) {
        application.registerActivityLifecycleCallbacks(this);
    }

    @NonNull
    public static BadgeCelebration from(@NonNull android.content.Context context) {
        return IslamYoluApplication.from(context).getBadgeCelebration();
    }

    public void show(@NonNull BadgeType badge) {
        queue.add(badge);
        showNext();
    }

    private void onFocusChanged(boolean focused) {
        if (focused) {
            showNext();
        } else {
            interrupt();
        }
    }

    private void showNext() {
        if (activity == null || shown != null || queue.isEmpty()
                || !activity.getWindow().getDecorView().hasWindowFocus()) {
            return;
        }
        BadgeType badge = queue.removeFirst();
        ViewGroup content = activity.findViewById(android.R.id.content);
        View view = LayoutInflater.from(activity).inflate(R.layout.view_badge_earned, content, false);
        ((ImageView) view.findViewById(R.id.badgeImage)).setImageDrawable(new BadgeDrawable(activity, badge, true));
        place(view, content);
        content.addView(view);
        ((TextView) view.findViewById(R.id.badgeName)).setText(badge.fullName(activity));
        view.setOnClickListener(v -> finishShown());
        view.setAlpha(0);
        view.setTranslationY(-view.getResources().getDimension(R.dimen.badge_banner_slide));
        view.animate().alpha(1).translationY(0).setDuration(ANIMATION_MS);
        card = view;
        shown = badge;
        shownAt = SystemClock.elapsedRealtime();
        handler.postDelayed(timeout, VISIBLE_MS);
    }

    /** Durum çubuğunun ve kamera kesiğinin altına, geniş ekranda ortaya yerleştirir. */
    private static void place(View view, ViewGroup content) {
        WindowInsetsCompat all = ViewCompat.getRootWindowInsets(content);
        Insets insets = all == null ? Insets.NONE : all.getInsets(
                WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
        int[] location = new int[2];
        content.getLocationInWindow(location);
        int side = view.getResources().getDimensionPixelSize(R.dimen.badge_banner_margin);
        int max = view.getResources().getDimensionPixelSize(R.dimen.badge_banner_max_width);
        int room = content.getWidth() - insets.left - insets.right - 2 * side;
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(Math.min(room, max),
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        params.topMargin = Math.max(0, insets.top - location[1]) + side;
        view.setLayoutParams(params);
    }

    private void finishShown() {
        View leaving = card;
        clearShown();
        if (leaving != null) {
            leaving.setOnClickListener(null);
            leaving.animate().alpha(0).setDuration(ANIMATION_MS).withEndAction(() -> {
                remove(leaving);
                showNext();
            });
        }
    }

    /** Kart görülemeden üstü kapandıysa rozet kuyruğun başına döner. */
    private void interrupt() {
        if (shown != null && SystemClock.elapsedRealtime() - shownAt < SEEN_MS) {
            queue.addFirst(shown);
        }
        View leaving = card;
        clearShown();
        if (leaving != null) {
            leaving.animate().cancel();
            remove(leaving);
        }
    }

    private void clearShown() {
        handler.removeCallbacks(timeout);
        card = null;
        shown = null;
    }

    private static void remove(View view) {
        if (view.getParent() instanceof ViewGroup) {
            ((ViewGroup) view.getParent()).removeView(view);
        }
    }

    @Override
    public void onActivityResumed(@NonNull Activity resumed) {
        activity = resumed;
        resumed.getWindow().getDecorView().getViewTreeObserver().addOnWindowFocusChangeListener(focusListener);
        showNext();
    }

    @Override
    public void onActivityPaused(@NonNull Activity paused) {
        paused.getWindow().getDecorView().getViewTreeObserver().removeOnWindowFocusChangeListener(focusListener);
        if (activity == paused) {
            interrupt();
            activity = null;
        }
    }

    @Override
    public void onActivityCreated(@NonNull Activity created, @Nullable Bundle state) {
        // Gerekmiyor
    }

    @Override
    public void onActivityStarted(@NonNull Activity started) {
        // Gerekmiyor
    }

    @Override
    public void onActivityStopped(@NonNull Activity stopped) {
        // Gerekmiyor
    }

    @Override
    public void onActivitySaveInstanceState(@NonNull Activity saved, @NonNull Bundle state) {
        // Gerekmiyor
    }

    @Override
    public void onActivityDestroyed(@NonNull Activity destroyed) {
        // Gerekmiyor
    }
}
