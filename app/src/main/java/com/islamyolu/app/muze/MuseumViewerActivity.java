package com.islamyolu.app.muze;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.viewpager2.widget.ViewPager2;

import com.islamyolu.app.R;
import com.islamyolu.app.theme.SystemBars;

/** Eser görselleri tam ekranda; iki parmakla yakınlaştırılır. */
public class MuseumViewerActivity extends AppCompatActivity {

    static final String EXTRA_PAGE = "page";
    private static final String EXTRA_EXHIBIT = "exhibit";

    @NonNull
    static Intent intent(@NonNull Context context, @NonNull MuseumExhibit exhibit, int page) {
        return new Intent(context, MuseumViewerActivity.class)
                .putExtra(EXTRA_EXHIBIT, exhibit.name()).putExtra(EXTRA_PAGE, page);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        SystemBars.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_museum_viewer);
        // Zemin iki temada da siyah
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightNavigationBars(false);
        SystemBars.padHeader(findViewById(R.id.museumBar));
        SystemBars.padContent(findViewById(R.id.museumCaption));

        MuseumExhibit exhibit = MuseumExhibit.of(getIntent().getStringExtra(EXTRA_EXHIBIT));
        ((TextView) findViewById(R.id.museumTitle)).setText(exhibit.title);
        findViewById(R.id.museumBack).setOnClickListener(v -> finish());
        TextView counter = findViewById(R.id.museumCounter);
        ViewPager2 pager = findViewById(R.id.museumPager);
        pager.setAdapter(new MuseumImageAdapter(exhibit, R.layout.item_museum_zoom, null));
        if (savedInstanceState == null) {
            pager.setCurrentItem(getIntent().getIntExtra(EXTRA_PAGE, 0), false);
        }
        pager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                // İlk seçim yerleşim sırasında gelir; o anda değişen yazı yeniden ölçülmez
                counter.post(() -> counter.setText(
                        getString(R.string.museum_counter, position + 1, exhibit.images.length)));
                // Geri dönünce eser sayfası aynı görselde kalsın
                setResult(RESULT_OK, new Intent().putExtra(EXTRA_PAGE, position));
            }
        });
    }
}
