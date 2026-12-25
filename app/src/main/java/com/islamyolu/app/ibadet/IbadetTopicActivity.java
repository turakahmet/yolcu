package com.islamyolu.app.ibadet;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.LinearSmoothScroller;
import androidx.recyclerview.widget.RecyclerView;

import com.islamyolu.app.Entity.Ibadet;
import com.islamyolu.app.R;
import com.islamyolu.app.Utils.AppLogger;
import com.islamyolu.app.Utils.ImageSharer;
import com.islamyolu.app.ibadet.content.IbadetContent;
import com.islamyolu.app.ibadet.content.IbadetRepository;
import com.islamyolu.app.ibadet.content.KirkHadis;
import com.islamyolu.app.preferences.AppPreferences;
import com.islamyolu.app.preferences.ReadingPreferences;
import com.islamyolu.app.sound.AppSound;
import com.islamyolu.app.sound.SoundManager;
import com.islamyolu.app.theme.SystemBars;

import java.util.List;

/** Okuma sayfası: ibadet konusu, Kur'an'dan dualar ya da 40 Hadis'ten bir hadis. */
public class IbadetTopicActivity extends AppCompatActivity implements TopicAdapter.Listener {

    private static final String TAG = "IbadetTopicActivity";
    private static final String EXTRA_TOPIC = "topicId";
    private static final String EXTRA_HADITH = "hadithIndex";
    private static final int[] TEXT_PERCENTS = {85, 100, 115, 130, 150};

    private RecyclerView list;
    private IbadetTopBar topBar;
    private TopicAdapter adapter;
    private ReadingPreferences prefs;
    private View smaller;
    private View larger;

    @NonNull
    public static Intent topicIntent(@NonNull Context context, @NonNull String topicId) {
        return new Intent(context, IbadetTopicActivity.class).putExtra(EXTRA_TOPIC, topicId);
    }

    @NonNull
    public static Intent hadithIntent(@NonNull Context context, int index) {
        return new Intent(context, IbadetTopicActivity.class).putExtra(EXTRA_HADITH, index);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SystemBars.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ibadet_reading);

        prefs = AppPreferences.from(this).reading();
        adapter = new TopicAdapter(this);
        adapter.setStateRestorationPolicy(RecyclerView.Adapter.StateRestorationPolicy.PREVENT_WHEN_EMPTY);
        list = findViewById(R.id.readingList);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);
        list.addItemDecoration(new ReadingWidth());
        list.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (r - l != or - ol) {
                v.post(list::invalidateItemDecorations);
            }
        });
        topBar = new IbadetTopBar(this);
        View bar = findViewById(R.id.readingTopBar);
        bar.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (b - t != ob - ot) {
                v.post(() -> adapter.setHeaderTopInset(topBar.getHeight()));
            }
        });

        smaller = findViewById(R.id.readingSmaller);
        larger = findViewById(R.id.readingLarger);
        smaller.setOnClickListener(v -> stepText(-1));
        larger.setOnClickListener(v -> stepText(1));
        applyTextSize();

        int hadith = getIntent().getIntExtra(EXTRA_HADITH, -1);
        if (hadith >= 0) {
            showHadith(hadith);
        } else {
            String id = getIntent().getStringExtra(EXTRA_TOPIC);
            IbadetRepository.observe(this).observe(this, content -> showTopic(content, id));
        }
    }

    private void showHadith(int index) {
        List<Ibadet> hadiths = KirkHadis.list(this);
        if (index >= hadiths.size()) {
            finish();
            return;
        }
        Ibadet hadith = hadiths.get(index);
        topBar.setTitle(hadith.getBaslik());
        topBar.setOverPhoto(true);
        adapter.setTopic(KirkHadis.toTopic(this, hadith, index + 1), hadith.getResimKaynak(), true, null);
    }

    private void showTopic(IbadetContent content, String id) {
        IbadetContent.Topic topic = content.findTopic(id);
        if (topic == null) {
            AppLogger.warn(TAG, "Konu bulunamadı: " + id);
            finish();
            return;
        }
        // Dua listesi fotoğrafsızdır: ilk dua doğrudan görünsün
        boolean photo = topic.image != null && !hasDua(topic);
        topBar.setTitle(topic.title);
        topBar.setOverPhoto(photo);
        adapter.setTopic(topic, 0, photo, content.getArabicSource());
    }

    private static boolean hasDua(IbadetContent.Topic topic) {
        for (IbadetContent.Section section : topic.sections) {
            for (IbadetContent.Block block : section.blocks) {
                if (IbadetContent.Block.DUA.equals(block.type)) {
                    return true;
                }
            }
        }
        return false;
    }

    private int textStep() {
        int percent = prefs.getTextPercent();
        int step = 0;
        while (step < TEXT_PERCENTS.length - 1 && TEXT_PERCENTS[step] < percent) {
            step++;
        }
        return step;
    }

    private void stepText(int direction) {
        int step = Math.max(0, Math.min(TEXT_PERCENTS.length - 1, textStep() + direction));
        prefs.setTextPercent(TEXT_PERCENTS[step]);
        applyTextSize();
    }

    private void applyTextSize() {
        int step = textStep();
        adapter.setTextPercent(TEXT_PERCENTS[step]);
        setEnabled(smaller, step > 0);
        setEnabled(larger, step < TEXT_PERCENTS.length - 1);
    }

    private static void setEnabled(View button, boolean enabled) {
        button.setEnabled(enabled);
        button.setAlpha(enabled ? 1f : 0.45f);
    }

    @Override
    public void onSectionClick(int rowPosition) {
        LinearSmoothScroller scroller = new LinearSmoothScroller(this) {
            @Override
            protected int getVerticalSnapPreference() {
                return SNAP_TO_START;
            }

            @Override
            public int calculateDyToMakeVisible(View view, int snapPreference) {
                return super.calculateDyToMakeVisible(view, snapPreference) + topBar.coveredHeight();
            }
        };
        scroller.setTargetPosition(rowPosition);
        RecyclerView.LayoutManager manager = list.getLayoutManager();
        if (manager != null) {
            manager.startSmoothScroll(scroller);
        }
    }

    @Override
    public void onShareClick(@NonNull IbadetContent.Block block) {
        SoundManager.from(this).play(AppSound.COMMON_BUTTON);
        View view = LayoutInflater.from(this).inflate(R.layout.view_ibadet_share, new FrameLayout(this), false);
        ((TextView) view.findViewById(R.id.shareTitle)).setText(block.title);
        ArabicText.setArabic(view.findViewById(R.id.shareArabic), block.ar);
        ((TextView) view.findViewById(R.id.shareReading)).setText(block.read);
        ((TextView) view.findViewById(R.id.shareMeaning)).setText(block.text);
        ImageSharer.share(this, view);
    }

    @Override
    public void onSourceClick() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(getString(R.string.ibadet_source_url))));
        } catch (ActivityNotFoundException e) {
            AppLogger.warn(TAG, "Kaynak sayfasını açacak tarayıcı yok");
        }
    }

    /** Fotoğraf tam genişlikte, okuma satırları geniş ekranda ortada en çok 680dp. */
    private final class ReadingWidth extends RecyclerView.ItemDecoration {
        @Override
        public void getItemOffsets(@NonNull Rect out, @NonNull View view, @NonNull RecyclerView parent,
                                   @NonNull RecyclerView.State state) {
            int position = parent.getChildAdapterPosition(view);
            if (adapter.isHeader(position)) {
                return;
            }
            int width = parent.getWidth() - parent.getPaddingLeft() - parent.getPaddingRight();
            int side = Math.max(getResources().getDimensionPixelSize(R.dimen.ibadet_side),
                    (width - getResources().getDimensionPixelSize(R.dimen.ibadet_reading_max_width)) / 2);
            boolean last = position == adapter.getItemCount() - 1;
            out.set(side, 0, side, last ? getResources().getDimensionPixelSize(R.dimen.ibadet_side) : 0);
        }
    }
}
