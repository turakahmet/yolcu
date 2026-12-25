package com.islamyolu.app.muze;

import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.StyleSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.widget.NestedScrollView;
import androidx.viewpager2.widget.ViewPager2;

import com.bumptech.glide.Glide;
import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.imageview.ShapeableImageView;
import com.islamyolu.app.R;
import com.islamyolu.app.sound.AppSound;
import com.islamyolu.app.sound.SoundManager;
import com.islamyolu.app.theme.SystemBars;

import java.util.List;

/**
 * Eser sayfası: görseller ve bölümlere ayrılmış yazı. Dar pencerede görsel yazıyla birlikte kayar,
 * geniş yatay pencerede (layout-w600dp-land) yan yana dururlar.
 */
public class MuzeDetailActivity extends AppCompatActivity {

    private static final String EXTRA_EXHIBIT = "exhibit";
    /** "Malzemesi: …" gibi maddelerde kalın yazılan etiketin en uzun hali */
    private static final int MAX_LABEL = 45;
    /** Başlık zemini, görselin bu kadarı kaydıktan sonra belirmeye başlar */
    private static final float FADE_START = 0.6f;

    private MuseumExhibit exhibit;
    private ViewPager2 pager;
    private LinearLayout thumbs;
    private TextView counter;

    private final ActivityResultLauncher<Intent> viewer = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getData() != null) {
                    pager.setCurrentItem(result.getData().getIntExtra(MuseumViewerActivity.EXTRA_PAGE, 0), false);
                }
            });

    @NonNull
    static Intent intent(@NonNull Context context, @NonNull MuseumExhibit exhibit) {
        return new Intent(context, MuzeDetailActivity.class).putExtra(EXTRA_EXHIBIT, exhibit.name());
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        SystemBars.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_museum_detail);
        pager = findViewById(R.id.museumPager);
        thumbs = findViewById(R.id.museumThumbs);
        counter = findViewById(R.id.museumCounter);

        SystemBars.padContent(findViewById(R.id.museumContent));
        setUpHeader();
        findViewById(R.id.museumBack).setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        findViewById(R.id.museumShare).setOnClickListener(v -> share());
        findViewById(R.id.museumPrevious).setOnClickListener(v -> move(-1));
        findViewById(R.id.museumNext).setOnClickListener(v -> move(1));
        pager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                showPage(position);
            }
        });
        show(MuseumExhibit.of(getIntent().getStringExtra(EXTRA_EXHIBIT)));
    }

    private void setUpHeader() {
        View bar = findViewById(R.id.museumBar);
        AppBarLayout appBar = findViewById(R.id.museumAppBar);
        if (appBar != null) {
            View collapsing = findViewById(R.id.museumCollapsing);
            // Bileşen boşlukları kendisi tüketmesin; üst çubuk aşağıda kendi boşluğunu alır
            ViewCompat.setOnApplyWindowInsetsListener(collapsing, (v, insets) -> insets);
            bar.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
                if (collapsing.getMinimumHeight() != b - t) {
                    v.post(() -> collapsing.setMinimumHeight(b - t));
                }
            });
            Drawable background = bar.getBackground().mutate();
            View title = findViewById(R.id.museumBarTitle);
            View gallery = findViewById(R.id.museumGallery);
            appBar.addOnOffsetChangedListener((layout, offset) -> {
                int range = Math.max(1, layout.getTotalScrollRange());
                float shown = Math.max(0, (-offset / (float) range - FADE_START) / (1 - FADE_START));
                background.setAlpha(Math.round(255 * shown));
                title.setAlpha(shown);
                gallery.setAlpha(1 - shown);
            });
        }
        SystemBars.padHeader(bar);
    }

    private void move(int step) {
        SoundManager.from(this).play(AppSound.COMMON_BUTTON);
        MuseumExhibit next = exhibit.neighbour(step);
        // Ekran dönünce de bu eser açık kalır
        getIntent().putExtra(EXTRA_EXHIBIT, next.name());
        show(next);
        NestedScrollView scroll = findViewById(R.id.museumScroll);
        scroll.scrollTo(0, 0);
        AppBarLayout appBar = findViewById(R.id.museumAppBar);
        if (appBar != null) {
            appBar.setExpanded(true, false);
        }
    }

    private void show(MuseumExhibit shown) {
        exhibit = shown;
        TextView title = findViewById(R.id.museumTitle);
        title.setText(shown.title);
        ViewCompat.setAccessibilityHeading(title, true);
        ((TextView) findViewById(R.id.museumBarTitle)).setText(shown.title);
        ((TextView) findViewById(R.id.museumPreviousName)).setText(shown.neighbour(-1).title);
        ((TextView) findViewById(R.id.museumNextName)).setText(shown.neighbour(1).title);
        buildThumbs();
        pager.setAdapter(new MuseumImageAdapter(shown, R.layout.item_museum_image,
                page -> viewer.launch(MuseumViewerActivity.intent(this, exhibit, page))));
        showPage(0);
        showText(MuseumText.parse(getString(shown.text)));
    }

    private void buildThumbs() {
        thumbs.removeAllViews();
        for (int i = 0; i < exhibit.images.length; i++) {
            ShapeableImageView thumb = (ShapeableImageView)
                    getLayoutInflater().inflate(R.layout.item_museum_thumb, thumbs, false);
            int page = i;
            thumb.setContentDescription(getString(R.string.museum_image_description,
                    getString(exhibit.title), i + 1, exhibit.images.length));
            thumb.setOnClickListener(v -> pager.setCurrentItem(page));
            Glide.with(this).load(exhibit.images[i]).centerCrop().into(thumb);
            thumbs.addView(thumb);
        }
    }

    private void showPage(int page) {
        counter.setText(getString(R.string.museum_counter, page + 1, exhibit.images.length));
        float stroke = getResources().getDimension(R.dimen.museum_thumb_stroke);
        for (int i = 0; i < thumbs.getChildCount(); i++) {
            ShapeableImageView thumb = (ShapeableImageView) thumbs.getChildAt(i);
            thumb.setStrokeWidth(i == page ? stroke : 0);
            thumb.setAlpha(i == page ? 1f : 0.65f);
            thumb.setSelected(i == page);
        }
    }

    private void showText(MuseumText text) {
        LinearLayout body = findViewById(R.id.museumText);
        body.removeAllViews();
        addLines(body, text.intro);
        for (MuseumText.Section section : text.sections) {
            LinearLayout card = (LinearLayout)
                    getLayoutInflater().inflate(R.layout.item_museum_section, body, false);
            TextView title = card.findViewById(R.id.museumSectionTitle);
            title.setText(section.title);
            ViewCompat.setAccessibilityHeading(title, true);
            addLines(card, section.lines);
            body.addView(card);
        }
    }

    private void addLines(ViewGroup parent, List<MuseumText.Line> lines) {
        LayoutInflater inflater = getLayoutInflater();
        for (MuseumText.Line line : lines) {
            if (line.kind == MuseumText.Kind.BULLET) {
                View row = inflater.inflate(R.layout.item_museum_bullet, parent, false);
                ((TextView) row.findViewById(R.id.museumBulletText)).setText(labelled(line.text));
                parent.addView(row);
            } else {
                TextView view = (TextView) inflater.inflate(line.kind == MuseumText.Kind.SUBTITLE
                        ? R.layout.item_museum_subtitle : R.layout.item_museum_paragraph, parent, false);
                view.setText(line.text);
                parent.addView(view);
            }
        }
    }

    /** "Malzemesi: siyah ipek…" maddesinde iki noktaya kadarki bölüm kalın yazılır. */
    private static CharSequence labelled(String text) {
        int colon = text.indexOf(": ");
        if (colon <= 0 || colon > MAX_LABEL) {
            return text;
        }
        SpannableString result = new SpannableString(text);
        result.setSpan(new StyleSpan(Typeface.BOLD), 0, colon + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return result;
    }

    /** Eserin adı ve tanıtımı yazı olarak paylaşılır. */
    private void share() {
        StringBuilder text = new StringBuilder(getString(exhibit.title)).append("\n\n");
        for (MuseumText.Line line : MuseumText.parse(getString(exhibit.text)).intro) {
            text.append(line.text).append("\n\n");
        }
        text.append(getString(R.string.app_name));
        startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, text.toString()), getString(R.string.museum_share)));
    }
}
