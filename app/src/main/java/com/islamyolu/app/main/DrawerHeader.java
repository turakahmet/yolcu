package com.islamyolu.app.main;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.navigation.NavigationView;
import com.islamyolu.app.R;
import com.islamyolu.app.preferences.UserPreferences;
import com.islamyolu.app.profile.Avatar;

/**
 * Yan panelin başlığı (nav_header_main): profil resmi, kullanıcı adı, puan ve rozet sayısı.
 * Yalnızca gösterir; düzenleme pencerelerini {@link Listener} üzerinden MainActivity açar.
 */
final class DrawerHeader {

    interface Listener {
        void onEditAvatar();

        void onEditName();
    }

    private static final String TAG = "DrawerHeader";
    /** Başlık küçük olduğundan cami fotoğrafı yarı çözünürlükte açılır (bellek) */
    private static final int PHOTO_SAMPLE_SIZE = 2;

    private final Context context;
    private final NavigationView drawer;
    private final UserPreferences user;
    private final View root;
    private final ImageView avatar;
    private final TextView name;
    private final TextView points;
    private final TextView badges;

    DrawerHeader(@NonNull NavigationView drawer, @NonNull UserPreferences user, @NonNull Listener listener) {
        this.drawer = drawer;
        this.user = user;
        context = drawer.getContext();
        root = drawer.getHeaderView(0);
        avatar = root.findViewById(R.id.user_avatar);
        name = root.findViewById(R.id.username);
        points = root.findViewById(R.id.total_user_gold);
        badges = root.findViewById(R.id.total_rozet);
        root.findViewById(R.id.user_avatar_button).setOnClickListener(v -> listener.onEditAvatar());
        root.findViewById(R.id.username_button).setOnClickListener(v -> listener.onEditName());
        loadPhoto();
        applyInsets();
        refreshProfile();
    }

    private void loadPhoto() {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = PHOTO_SAMPLE_SIZE;
        Bitmap photo = BitmapFactory.decodeResource(context.getResources(), R.drawable.bg_home_header_mosque, options);
        if (photo == null) {
            Log.e(TAG, "Başlık görseli açılamadı; yalnızca yeşil geçiş gösterilecek");
            return;
        }
        ((ImageView) root.findViewById(R.id.nav_header_photo)).setImageBitmap(photo);
    }

    /** Başlık durum çubuğunun arkasına uzanır; içerik ve menü çentiğe (yatay ekran) girmez. */
    private void applyInsets() {
        View content = root.findViewById(R.id.nav_header_content);
        int top = content.getPaddingTop();
        int left = content.getPaddingLeft();
        int textInset = context.getResources().getDimensionPixelSize(R.dimen.nav_text_inset);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets safe = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            content.setPadding(left + safe.left, top + safe.top, content.getPaddingRight(), content.getPaddingBottom());
            drawer.setItemHorizontalPadding(textInset + safe.left);
            drawer.setSubheaderInsetStart(textInset + safe.left);
            drawer.setDividerInsetStart(textInset + safe.left);
            return insets;
        });
    }

    /** Ad ve resim başka ekranda (hesap, eşitleme) değişmiş olabilir; panel açılırken yeniden okunur. */
    void refreshProfile() {
        String saved = user.getUsername(null);
        boolean empty = saved == null || saved.equals(context.getString(R.string.defaultUserName));
        name.setText(empty ? context.getString(R.string.nav_name_empty) : saved);
        avatar.setImageResource(Avatar.fromName(user.getAvatarName(null)).getResId());
    }

    void setPoints(@NonNull String formatted) {
        points.setText(formatted);
    }

    void setBadges(int earned, int total) {
        badges.setText(context.getString(R.string.nav_badge_count, earned, total));
    }
}
