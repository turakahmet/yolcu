package com.islamyolu.app.islamicDays;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.FragmentManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.islamyolu.app.R;
import com.islamyolu.app.prayertimes.PrayerDisplay;
import com.islamyolu.app.sound.AppSound;
import com.islamyolu.app.sound.SoundManager;
import com.islamyolu.app.theme.SystemBars;

import java.time.LocalDate;

/** Dini günler: sıradaki gün, önümüzdeki bir yıl ve yıllara göre liste. İnternet gerekmez. */
public class IslamicDayActivity extends AppCompatActivity {

    private static final String STATE_YEAR = "year";
    /** Yıl yerine "Yaklaşan" seçili */
    private static final int UPCOMING = 0;

    private View hero;
    private HorizontalScrollView yearScroll;
    private LinearLayout yearChips;
    private RecyclerView list;
    private IslamicDayAdapter adapter;
    private ReligiousDayText text;
    @Nullable
    private ReligiousCalendar calendar;
    private int selectedYear = UPCOMING;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        SystemBars.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_islamic_days);
        if (savedInstanceState != null) {
            selectedYear = savedInstanceState.getInt(STATE_YEAR, UPCOMING);
        }
        text = new ReligiousDayText(this);
        hero = findViewById(R.id.religiousHero);
        yearScroll = findViewById(R.id.religiousYearScroll);
        yearChips = findViewById(R.id.religiousYears);
        list = findViewById(R.id.religiousList);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new IslamicDayAdapter(text, this::openDay);
        adapter.setStateRestorationPolicy(RecyclerView.Adapter.StateRestorationPolicy.PREVENT_WHEN_EMPTY);
        list.setAdapter(adapter);

        ViewCompat.setAccessibilityHeading(findViewById(R.id.religiousTitle), true);
        findViewById(R.id.religiousBack).setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        SystemBars.padHeader(findViewById(R.id.religiousHeader));
        SystemBars.padContent(findViewById(R.id.religiousContent));
        ReligiousDaysRepository.observe(this).observe(this, value -> {
            calendar = value;
            render();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Ekran arka plandayken gün değişmiş olabilir
        render();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_YEAR, selectedYear);
    }

    private void render() {
        ((TextView) findViewById(R.id.religiousHijri)).setText(PrayerDisplay.hijriTodayCalculated(this));
        if (calendar == null) {
            return;
        }
        LocalDate today = LocalDate.now();
        showHero(calendar.next(today), today);
        yearChips.removeAllViews();
        addChip(UPCOMING);
        for (int year = today.getYear(); year <= calendar.lastYear(); year++) {
            addChip(year);
        }
        showYear(selectedYear, today);
    }

    private void showHero(@Nullable ReligiousEvent next, LocalDate today) {
        hero.setVisibility(next == null ? View.GONE : View.VISIBLE);
        if (next == null) {
            return;
        }
        long days = next.daysUntil(today);
        Glide.with(this).load(next.type.imageRes).centerCrop()
                .into((ImageView) findViewById(R.id.religiousHeroImage));
        ((TextView) findViewById(R.id.religiousHeroName)).setText(next.type.nameRes);
        ((TextView) findViewById(R.id.religiousHeroDate)).setText(text.full(next.first));
        TextView number = findViewById(R.id.religiousHeroNumber);
        number.setVisibility(days == 0 ? View.GONE : View.VISIBLE);
        number.setText(String.valueOf(days));
        ((TextView) findViewById(R.id.religiousHeroUnit)).setText(days == 0 ? getString(R.string.calendar_today)
                : getResources().getQuantityString(R.plurals.religious_days_unit, (int) days));
        hero.setOnClickListener(v -> openDay(next));
    }

    private void addChip(int year) {
        TextView chip = (TextView) LayoutInflater.from(this).inflate(R.layout.item_calendar_month, yearChips, false);
        chip.setText(year == UPCOMING ? getString(R.string.religious_upcoming) : String.valueOf(year));
        chip.setTag(year);
        chip.setOnClickListener(v -> {
            SoundManager.from(this).play(AppSound.COMMON_BUTTON);
            showYear(year, LocalDate.now());
            list.scrollToPosition(0);
        });
        yearChips.addView(chip);
    }

    private void showYear(int year, LocalDate today) {
        if (calendar == null) {
            return;
        }
        // Yıl bittiyse "Yaklaşan"a dönülür
        selectedYear = yearChips.findViewWithTag(year) == null ? UPCOMING : year;
        adapter.show(selectedYear == UPCOMING ? calendar.upcoming(today) : calendar.inYear(selectedYear),
                calendar.next(today), today);
        for (int i = 0; i < yearChips.getChildCount(); i++) {
            View chip = yearChips.getChildAt(i);
            boolean selected = chip.getTag().equals(selectedYear);
            chip.setSelected(selected);
            if (selected) {
                yearScroll.post(() -> yearScroll.smoothScrollTo(
                        chip.getLeft() - (yearScroll.getWidth() - chip.getWidth()) / 2, 0));
            }
        }
    }

    private void openDay(ReligiousEvent event) {
        FragmentManager manager = getSupportFragmentManager();
        if (!manager.isStateSaved() && manager.findFragmentByTag(ReligiousDaySheet.TAG) == null) {
            SoundManager.from(this).play(AppSound.COMMON_BUTTON);
            ReligiousDaySheet.newInstance(event).show(manager, ReligiousDaySheet.TAG);
        }
    }
}
