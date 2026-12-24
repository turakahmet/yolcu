package com.islamyolu.app.main;

import android.app.Activity;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.Drawable;
import android.text.TextPaint;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.appcompat.widget.ActionMenuView;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;

import com.google.android.material.appbar.AppBarLayout;
import com.islamyolu.app.R;

/**
 * MainActivity'nin ortak üst bölümünü ekrana göre düzenler (app_bar_main).
 * <ul>
 *   <li>Ana Sayfa: cami fotoğrafı üstünde şehir, büyük geri sayım, ilerleme çubuğu ve tarih; altında
 *       fotoğrafın üstüne binen vakit kartı. İçerik kaydırılınca toolbar ve sayaç yukarı çekilir,
 *       vakit kartı yeşil başlık görünümüyle üstte sabit kalır.</li>
 *   <li>Diğer ekranlar: ince çubuk — ekran adı ve küçük geri sayım; kaydırma yok.</li>
 * </ul>
 * Vakit hesapları ve vurgular PrayerTimesPanel'dedir; bu sınıf yalnızca görünümü değiştirir.
 */
final class HomeHeader {

    /** Vakit şeridi yeşil başlığa sabitlendiğinde/ayrıldığında haber verilir (yazı renkleri değişir). */
    interface PinListener {
        void onStripPinned(boolean pinned);
    }

    private static final String TAG = "HomeHeader";

    /**
     * Ana Sayfa: toolbar ve sayaç içerikle yukarı kayar; vakit şeridi (bayraksız) üstte sabit kalır.
     * enterAlways yok: aşağı inerken önce içerik gelir, en üste varınca başlık açılır.
     */
    private static final int EXPANDED_FLAGS = AppBarLayout.LayoutParams.SCROLL_FLAG_SCROLL
            | AppBarLayout.LayoutParams.SCROLL_FLAG_SNAP;

    /** Görselde ortada tutulacak dikey konum: cami ve ağaç çizgisi */
    private static final float PHOTO_FOCUS_Y = 0.5f;
    /** Başlığın pencere genişliğine oranı: geniş pencerede de cami fotoğrafı yeterince görünür */
    private static final float HOME_HEADER_WIDTH_RATIO = 0.42f;
    /** ... ama pencere yüksekliğinin bu oranını geçmez: yatay tablette içerik de görünür */
    private static final float HOME_HEADER_MAX_HEIGHT_RATIO = 0.4f;
    /** Bu yüksekliğin altındaki pencerede (yatay telefon) tarih sayacın yanına geçer */
    private static final int COMPACT_HEIGHT_DP = 480;
    /** Sayaç yazısı panel genişliğinin en çok bu oranında: çok büyük yazı boyutunda taşmaz */
    private static final float COUNTDOWN_MAX_WIDTH_RATIO = 0.17f;
    /** Kaydırmanın bu oranından sonra vakit kartı yeşil başlığa dönüşmeye başlar */
    private static final float PIN_START = 0.55f;
    /** Vakit hücresinde yazının kaplayabileceği en büyük oran ve ölçüm için en geniş saat */
    private static final float STRIP_TEXT_FILL = 0.92f;
    private static final String TIME_SAMPLE = "00:00";

    private final AppBarLayout appBar;
    private final Toolbar toolbar;
    private final View[] scrollingChildren;
    /** Geri sayım alanı (sayaç + tarih) */
    private final LinearLayout panel;
    private final LinearLayout countdownColumn;
    private final View[] homeOnly;
    private final TextView label;
    /** Vakit etiketinin üstündeki kerahat uyarısı (etiketten küçük) */
    private final TextView kerahatLabel;
    /** Ana Sayfa'nın büyük sayacı */
    private final TextView largeCountdown;
    /** Diğer ekranlardaki tek satır sayaç */
    private final TextView countdown;

    private final int homeTopPadding;
    private final int compactPadding;
    private final int toolbarStart;
    private final int toolbarEnd;
    /** Ana Sayfa yazı boyutları (px) */
    private final float labelSize;
    private final float kerahatSize;
    private final float countdownSize;

    /** Diğer ekranlardaki ince çubuğun degrade zemini */
    private final Drawable compactBackground;
    /** Ana Sayfa'nın cami fotoğraflı zemini; görsel açılamazsa degrade kullanılır */
    @Nullable
    private final HeaderPhotoDrawable homeBackground;
    /** Sayaç paneli: Ana Sayfa'da başlık kapandıkça solar */
    private final View countdownPanels;
    private final LinearLayout strip;
    /** Vakit şeridindeki ad ve saat yazılarının olağan boyutu (px); sırası hücre sırasıyla aynı */
    private final float[] stripTextSizes;
    private final float windowHeight;
    private final float stripElevation;
    /** Sayaç ile vakit şeridi arasındaki cami boşluğu */
    private final View stripSpacer;
    private final int stripSpacerMin;
    private final PinListener pinListener;
    private boolean home;
    private boolean pinned;

    HomeHeader(@NonNull Activity activity, @NonNull Toolbar toolbar, @NonNull PinListener pinListener) {
        this.toolbar = toolbar;
        this.pinListener = pinListener;
        appBar = activity.findViewById(R.id.app_bar);
        countdownPanels = activity.findViewById(R.id.home_header_panels);
        scrollingChildren = new View[]{toolbar, countdownPanels};
        panel = activity.findViewById(R.id.remain_time_layout);
        countdownColumn = activity.findViewById(R.id.home_countdown_column);
        strip = activity.findViewById(R.id.prayer_strip);
        largeCountdown = activity.findViewById(R.id.home_countdown_large);
        stripSpacer = activity.findViewById(R.id.home_strip_spacer);
        homeOnly = new View[]{
                activity.findViewById(R.id.home_city),
                largeCountdown,
                activity.findViewById(R.id.home_countdown_progress_holder),
                activity.findViewById(R.id.home_dates),
                stripSpacer,
                strip
        };
        label = activity.findViewById(R.id.toolbarKalanSureLabel);
        kerahatLabel = activity.findViewById(R.id.home_countdown_kerahat);
        countdown = activity.findViewById(R.id.toolbarKalanSure);

        Resources res = activity.getResources();
        homeTopPadding = res.getDimensionPixelSize(R.dimen.home_countdown_top_padding);
        compactPadding = res.getDimensionPixelSize(R.dimen.home_header_compact_padding);
        toolbarStart = res.getDimensionPixelSize(R.dimen.home_toolbar_start);
        toolbarEnd = res.getDimensionPixelSize(R.dimen.home_toolbar_end);
        labelSize = res.getDimension(R.dimen.home_countdown_label_text);
        kerahatSize = res.getDimension(R.dimen.home_countdown_kerahat_text);
        countdownSize = res.getDimension(R.dimen.home_countdown_large_text);
        stripSpacerMin = res.getDimensionPixelSize(R.dimen.home_strip_spacer_min);
        stripElevation = res.getDimension(R.dimen.home_strip_elevation);
        windowHeight = res.getConfiguration().screenHeightDp * res.getDisplayMetrics().density;
        stripTextSizes = new float[]{stripText(0, 1).getTextSize(), stripText(0, 2).getTextSize()};

        if (res.getConfiguration().screenHeightDp < COMPACT_HEIGHT_DP) {
            placeDatesBeside(activity.findViewById(R.id.home_dates));
        }

        compactBackground = AppCompatResources.getDrawable(activity, R.drawable.bg_app_header);
        homeBackground = createHomeBackground(activity);

        appBar.addOnOffsetChangedListener((bar, verticalOffset) -> applyOffset(verticalOffset));
        // Pencere genişliği (döndürme, bölünmüş ekran) veya sayaç yüksekliği (kerahat satırı
        // açılıp kapanınca) değişince ölçüler yeniden hesaplanır
        panel.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (r - l != or - ol || b - t != ob - ot) {
                panel.post(this::updateSizes);
            }
        });
        strip.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            updatePhotoInset();
            if (r - l != or - ol) {
                strip.post(this::fitStripText);
            }
        });
    }

    /** Vakit hücresindeki yazı: 1 = vakit adı, 2 = saat */
    private TextView stripText(int cell, int child) {
        return (TextView) ((ViewGroup) strip.getChildAt(cell)).getChildAt(child);
    }

    /**
     * Altı vakit tek satırda durur ve saatler satır kaydıramaz. Dar pencere + büyük yazıda en uzun ad
     * ve saat hücreye sığana kadar altı hücrede aynı oranda küçülür; yer varsa olağan boyuttadır.
     */
    private void fitStripText() {
        int cells = strip.getChildCount();
        for (int child = 1; child <= 2; child++) {
            float base = stripTextSizes[child - 1];
            float scale = 1f;
            for (int i = 0; i < cells; i++) {
                TextView text = stripText(i, child);
                TextPaint paint = new TextPaint(text.getPaint());
                paint.setTextSize(base);
                String value = child == 1 ? text.getText().toString() : TIME_SAMPLE;
                float needed = paint.measureText(value);
                if (needed > 0) {
                    scale = Math.min(scale, strip.getChildAt(i).getWidth() * STRIP_TEXT_FILL / needed);
                }
            }
            for (int i = 0; i < cells; i++) {
                stripText(i, child).setTextSize(TypedValue.COMPLEX_UNIT_PX, base * scale);
            }
        }
    }

    /** Yüksekliği az pencere: tarih sayacın altında değil sağında durur, başlık kısalır. */
    private void placeDatesBeside(@NonNull LinearLayout dates) {
        panel.setOrientation(LinearLayout.HORIZONTAL);
        panel.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams column = (LinearLayout.LayoutParams) countdownColumn.getLayoutParams();
        column.width = 0;
        column.weight = 1f;
        countdownColumn.setLayoutParams(column);
        LinearLayout.LayoutParams side = (LinearLayout.LayoutParams) dates.getLayoutParams();
        side.width = 0;
        side.weight = 1f;
        side.topMargin = 0;
        dates.setLayoutParams(side);
        dates.setGravity(Gravity.END);
    }

    private void updateSizes() {
        if (!home) {
            return;
        }
        applyCountdownSize();
        updateStripSpacer();
    }

    private void applyCountdownSize() {
        int width = appBar.getWidth();
        float size = width > 0 ? Math.min(countdownSize, width * COUNTDOWN_MAX_WIDTH_RATIO) : countdownSize;
        if (Math.abs(largeCountdown.getTextSize() - size) > 0.5f) {
            largeCountdown.setTextSize(TypedValue.COMPLEX_UNIT_PX, size);
        }
    }

    /**
     * Başlık yüksekliği en az pencere genişliği × {@link #HOME_HEADER_WIDTH_RATIO} (geniş pencerede
     * cami görünsün); telefonda sayaç zaten daha uzun olduğundan {@code stripSpacerMin} kalır.
     */
    private void updateStripSpacer() {
        int width = appBar.getWidth();
        if (width == 0) {
            return;
        }
        boolean shortWindow = panel.getOrientation() == LinearLayout.HORIZONTAL;
        int target = shortWindow ? 0 : Math.round(Math.min(width * HOME_HEADER_WIDTH_RATIO,
                windowHeight * HOME_HEADER_MAX_HEIGHT_RATIO));
        int used = toolbar.getHeight() + panel.getHeight();
        int height = Math.max(stripSpacerMin, target - used);
        ViewGroup.LayoutParams params = stripSpacer.getLayoutParams();
        if (params.height != height) {
            params.height = height;
            stripSpacer.setLayoutParams(params);
        }
    }

    /** Fotoğraf vakit kartının ortasında biter; kartın alt yarısı sayfa zemininde kalır. */
    private void updatePhotoInset() {
        if (homeBackground != null && strip.getHeight() > 0) {
            homeBackground.setBottomInset(appBar.getHeight() - strip.getTop() - strip.getHeight() / 2);
        }
    }

    /**
     * Ana Sayfa'da başlık kapandıkça sayaç solar, zemin yeşil başlığa ve vakit kartı saydam şeride
     * dönüşür. Diğer ekranlarda panel kaymaz, hep tam görünür.
     */
    private void applyOffset(int verticalOffset) {
        int range = appBar.getTotalScrollRange();
        float collapsed = home && range > 0 ? Math.min(1f, -verticalOffset / (float) range) : 0f;
        countdownPanels.setAlpha(1f - collapsed);
        toolbar.setAlpha(1f - collapsed);

        float pin = Math.max(0f, (collapsed - PIN_START) / (1f - PIN_START));
        if (homeBackground != null) {
            homeBackground.setPinned(pin);
        }
        Drawable card = strip.getBackground();
        if (card != null) {
            card.setAlpha(Math.round(255 * (1f - pin)));
        }
        strip.setElevation(stripElevation * (1f - pin));
        boolean nowPinned = pin > 0.5f;
        if (nowPinned != pinned) {
            pinned = nowPinned;
            pinListener.onStripPinned(nowPinned);
        }
    }

    @Nullable
    private static HeaderPhotoDrawable createHomeBackground(@NonNull Activity activity) {
        Resources res = activity.getResources();
        // drawable-nodpi: görsel ölçeklenmeden bir kez açılır (~120 KB WebP)
        Bitmap photo = BitmapFactory.decodeResource(res, R.drawable.bg_home_header_mosque);
        if (photo == null) {
            Log.e(TAG, "Başlık görseli açılamadı; degrade zemin kullanılacak");
            return null;
        }
        return new HeaderPhotoDrawable(photo, res.getDimension(R.dimen.app_header_corner_radius), PHOTO_FOCUS_Y,
                new int[]{
                        ContextCompat.getColor(activity, R.color.color_home_photo_scrim_top),
                        ContextCompat.getColor(activity, R.color.color_home_photo_scrim_mid),
                        ContextCompat.getColor(activity, R.color.color_home_photo_scrim_bottom)
                },
                ContextCompat.getColor(activity, R.color.color_header_start),
                ContextCompat.getColor(activity, R.color.color_header_end));
    }

    /**
     * Ana Sayfa'da menü ve zil düğmeleri fotoğraf üstünde seçilsin diye yuvarlak zemin alır; diğer
     * ekranlarda olağan dokunma efektine döner. Üst çubuk menüsü oluşunca da çağrılır.
     */
    void styleToolbarButtons() {
        toolbar.post(() -> {
            for (int i = 0; i < toolbar.getChildCount(); i++) {
                View child = toolbar.getChildAt(i);
                if (child instanceof ImageButton) {
                    styleButton(child);
                } else if (child instanceof ActionMenuView) {
                    ActionMenuView menu = (ActionMenuView) child;
                    for (int j = 0; j < menu.getChildCount(); j++) {
                        styleButton(menu.getChildAt(j));
                    }
                }
            }
        });
    }

    private void styleButton(@NonNull View button) {
        if (home) {
            button.setBackgroundResource(R.drawable.bg_home_toolbar_button);
            return;
        }
        TypedValue ripple = new TypedValue();
        button.getContext().getTheme().resolveAttribute(
                androidx.appcompat.R.attr.selectableItemBackgroundBorderless, ripple, true);
        button.setBackgroundResource(ripple.resourceId);
    }

    /** @param home Ana Sayfa mı (büyük başlık) yoksa diğer ekran mı (ince çubuk) */
    void setExpanded(boolean home) {
        this.home = home;
        for (View view : homeOnly) {
            view.setVisibility(home ? View.VISIBLE : View.GONE);
        }
        countdown.setVisibility(home ? View.GONE : View.VISIBLE);
        appBar.setBackground(home && homeBackground != null ? homeBackground : compactBackground);
        countdownColumn.setGravity(home ? Gravity.START : Gravity.CENTER_HORIZONTAL);
        if (home) {
            panel.setPaddingRelative(0, homeTopPadding, 0, 0);
            label.setTextSize(TypedValue.COMPLEX_UNIT_PX, labelSize);
            kerahatLabel.setTextSize(TypedValue.COMPLEX_UNIT_PX, kerahatSize);
            applyCountdownSize();
            panel.post(this::updateSizes);
            // Manzara öne çıksın: Ana Sayfa'da başlık yerine şehir düğmesi var
            toolbar.setTitle(null);
        } else {
            panel.setPaddingRelative(0, 0, 0, compactPadding);
            label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            kerahatLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
            countdown.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        }
        toolbar.setPaddingRelative(home ? toolbarStart : 0, toolbar.getPaddingTop(),
                home ? toolbarEnd : 0, toolbar.getPaddingBottom());
        styleToolbarButtons();

        for (View child : scrollingChildren) {
            AppBarLayout.LayoutParams params = (AppBarLayout.LayoutParams) child.getLayoutParams();
            params.setScrollFlags(home ? EXPANDED_FLAGS : AppBarLayout.LayoutParams.SCROLL_FLAG_NO_SCROLL);
            child.setLayoutParams(params);
        }
        // Ekran değişince başlık tam açık başlar (önceki ekranda yukarı çekilmiş olabilir)
        appBar.setExpanded(true, false);
        applyOffset(0);
    }
}
