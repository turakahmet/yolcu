package com.islamyolu.app.ibadet;

import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.activity.ComponentActivity;
import androidx.annotation.NonNull;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.islamyolu.app.R;
import com.islamyolu.app.theme.SystemBars;

/**
 * Okuma ekranlarının sabit başlığı (activity_ibadet_reading). Fotoğraflı sayfada başta saydamdır,
 * fotoğraf kaydıkça yeşile döner; fotoğrafsız sayfada hep yeşildir ve içerik altından başlar.
 */
final class IbadetTopBar {

    private final View bar;
    private final TextView title;
    private final RecyclerView list;
    private final Drawable background;
    private boolean overPhoto;

    IbadetTopBar(@NonNull ComponentActivity activity) {
        bar = activity.findViewById(R.id.readingTopBar);
        title = activity.findViewById(R.id.readingTitle);
        list = activity.findViewById(R.id.readingList);
        background = bar.getBackground().mutate();
        ViewCompat.setAccessibilityHeading(title, true);
        activity.findViewById(R.id.readingBack)
                .setOnClickListener(v -> activity.getOnBackPressedDispatcher().onBackPressed());
        SystemBars.padHeader(bar);
        SystemBars.padContent(list);
        bar.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (b - t != ob - ot) {
                v.post(this::placeList);
            }
        });
        list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView view, int dx, int dy) {
                // Yerleşim değişince de (dy = 0) çağrılır
                updateFade();
            }
        });
    }

    void setTitle(@NonNull CharSequence text) {
        title.setText(text);
    }

    void setOverPhoto(boolean overPhoto) {
        this.overPhoto = overPhoto;
        placeList();
        updateFade();
    }

    int getHeight() {
        return bar.getHeight();
    }

    /** Kaydırılan bölüm başlığının duracağı üst sınır. */
    int coveredHeight() {
        return overPhoto ? bar.getHeight() : 0;
    }

    private void placeList() {
        ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) list.getLayoutParams();
        int top = overPhoto ? 0 : bar.getHeight();
        if (params.topMargin != top) {
            params.topMargin = top;
            list.setLayoutParams(params);
        }
    }

    private void updateFade() {
        float shown = 1f;
        if (overPhoto && list.getLayoutManager() instanceof LinearLayoutManager) {
            LinearLayoutManager manager = (LinearLayoutManager) list.getLayoutManager();
            View photo = manager.findViewByPosition(0);
            if (photo != null) {
                float distance = Math.max(1, photo.getHeight() - bar.getHeight());
                shown = Math.min(1f, Math.max(0f, -photo.getTop() / distance));
            } else if (manager.getItemCount() == 0) {
                shown = 0f;
            }
        }
        background.setAlpha(Math.round(255 * shown));
        // Başlık fotoğrafın üstünde yazılı; çubukta ancak o kaybolurken belirir
        title.setAlpha(Math.max(0f, (shown - 0.7f) / 0.3f));
        title.setImportantForAccessibility(shown > 0.7f
                ? View.IMPORTANT_FOR_ACCESSIBILITY_YES : View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
}
