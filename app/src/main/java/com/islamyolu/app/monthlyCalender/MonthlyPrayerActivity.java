package com.islamyolu.app.monthlyCalender;

import android.content.Intent;
import android.graphics.Outline;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.divider.MaterialDividerItemDecoration;
import com.islamyolu.app.R;
import com.islamyolu.app.prayertimes.ui.CitySelectionActivity;
import com.islamyolu.app.prayertimes.PrayerDisplay;
import com.islamyolu.app.prayertimes.db.PrayerDayEntity;
import com.islamyolu.app.prayertimes.ui.PrayerTimesViewModel;
import com.islamyolu.app.sound.AppSound;
import com.islamyolu.app.sound.SoundManager;
import com.islamyolu.app.theme.SystemBars;
import com.islamyolu.app.ui.MessageSheetFragment;

import java.time.Instant;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.Locale;

/**
 * Namaz takvimi: bugünün vakitleri ve Room'daki bütün aylar (§5). Vakitler şehrin yerel saatiyle,
 * geri sayım şehrin gmt farkıyla hesaplanır; internet gerekmez.
 */
public class MonthlyPrayerActivity extends AppCompatActivity {

    /** Room'da tutulan yaklaşık bir yıllık verinin tamamı */
    private static final int DAYS_AHEAD = 370;
    private static final String KEY_NO_CITY = "calendar_no_city";
    private static final String STATE_MONTH = "month";

    private TextView cityText;
    private TextView hijriText;
    private HorizontalScrollView monthScroll;
    private LinearLayout monthChips;
    private View tableHeader;
    private RecyclerView list;

    private PrayerTimesViewModel viewModel;
    private TodayPanel todayPanel;
    private MonthlyPrayerAdapter adapter;
    private PrayerCalendar calendar = PrayerCalendar.of(Collections.emptyList(), null);
    @Nullable
    private YearMonth selectedMonth;
    private Locale locale;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SystemBars.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_monthly_prayer);
        locale = getResources().getConfiguration().getLocales().get(0);
        if (savedInstanceState != null && savedInstanceState.getString(STATE_MONTH) != null) {
            selectedMonth = YearMonth.parse(savedInstanceState.getString(STATE_MONTH));
        }
        viewModel = new ViewModelProvider(this).get(PrayerTimesViewModel.class);
        bindHeader();
        bindTable();
        todayPanel = new TodayPanel(findViewById(R.id.calendarContent), viewModel::retrySync, this::refresh);
        getSupportFragmentManager().setFragmentResultListener(KEY_NO_CITY, this, (key, result) -> {
            if (result.getBoolean(MessageSheetFragment.RESULT_ACCEPTED)) {
                openCitySelection();
            } else {
                finish();
            }
        });
        viewModel.getState().observe(this, this::render);
    }

    private void bindHeader() {
        cityText = findViewById(R.id.calendarCity);
        hijriText = findViewById(R.id.calendarHijri);
        ViewCompat.setAccessibilityHeading(findViewById(R.id.calendarTitle), true);
        findViewById(R.id.calendarBack).setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        cityText.setOnClickListener(v -> {
            SoundManager.from(this).play(AppSound.COMMON_BUTTON);
            openCitySelection();
        });
        SystemBars.padHeader(findViewById(R.id.calendarHeader));
        SystemBars.padContent(findViewById(R.id.calendarContent));
    }

    private void bindTable() {
        monthScroll = findViewById(R.id.calendarMonthScroll);
        monthChips = findViewById(R.id.calendarMonths);
        tableHeader = findViewById(R.id.calendarTableHeader);
        tableHeader.setClipToOutline(true);
        tableHeader.setOutlineProvider(new TopCorners());
        list = findViewById(R.id.calendarList);
        list.setLayoutManager(new LinearLayoutManager(this));
        MaterialDividerItemDecoration divider =
                new MaterialDividerItemDecoration(this, LinearLayoutManager.VERTICAL);
        divider.setDividerColor(getColor(R.color.color_border));
        divider.setLastItemDecorated(false);
        // Çizgi, listenin yan boşluğuna taşmaz
        divider.setDividerInsetStart(list.getPaddingStart());
        divider.setDividerInsetEnd(list.getPaddingEnd());
        list.addItemDecoration(divider);
        adapter = new MonthlyPrayerAdapter(locale, day -> show(
                PrayerDaySheet.newInstance(day, cityText.getText().toString()), PrayerDaySheet.TAG));
        adapter.setStateRestorationPolicy(RecyclerView.Adapter.StateRestorationPolicy.PREVENT_WHEN_EMPTY);
        // Sütun ölçüsü pencere genişliğine bağlı (bölünmüş ekran, döndürme)
        tableHeader.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (r - l != or - ol && r > l) {
                v.post(() -> applyColumns(r - l));
            }
        });
    }

    private void applyColumns(int width) {
        CalendarColumns columns = new CalendarColumns(this, width);
        findViewById(R.id.calendarDayLabel).setVisibility(columns.stacked ? View.GONE : View.VISIBLE);
        columns.addLabels(findViewById(R.id.calendarLabels));
        adapter.setColumns(list, columns);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
        todayPanel.resume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        todayPanel.pause();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (selectedMonth != null) {
            outState.putString(STATE_MONTH, selectedMonth.toString());
        }
    }

    private void refresh() {
        viewModel.refresh(DAYS_AHEAD);
    }

    private void render(PrayerTimesViewModel.State state) {
        if (state.status == PrayerTimesViewModel.Status.NO_CITY) {
            showNoCity();
            return;
        }
        Instant now = Instant.now();
        PrayerDayEntity today = state.timeline.today(now);
        cityText.setText(state.selection != null ? state.selection.getCityName() : "");
        hijriText.setText(PrayerDisplay.hijri(this, today != null ? today.getHijri() : null));
        todayPanel.show(state);

        calendar = PrayerCalendar.of(state.timeline.days(), state.timeline.cityToday(now));
        boolean empty = calendar.months().isEmpty();
        monthScroll.setVisibility(empty ? View.GONE : View.VISIBLE);
        // INVISIBLE: genişliği ölçülmeye devam eder
        tableHeader.setVisibility(empty ? View.INVISIBLE : View.VISIBLE);
        showMonths();
        showMonth(selectedMonth);
    }

    private void showMonths() {
        monthChips.removeAllViews();
        for (PrayerCalendar.MonthPage page : calendar.months()) {
            TextView chip = (TextView) LayoutInflater.from(this)
                    .inflate(R.layout.item_calendar_month, monthChips, false);
            chip.setText(monthName(page));
            chip.setTag(page.month);
            chip.setOnClickListener(v -> {
                SoundManager.from(this).play(AppSound.COMMON_BUTTON);
                showMonth(page.month);
                list.scrollToPosition(0);
            });
            monthChips.addView(chip);
        }
    }

    private String monthName(PrayerCalendar.MonthPage page) {
        String name = page.month.format(DateTimeFormatter.ofPattern(page.showYear ? "LLLL yyyy" : "LLLL", locale));
        return name.substring(0, 1).toUpperCase(locale) + name.substring(1);
    }

    private void showMonth(@Nullable YearMonth month) {
        PrayerCalendar.MonthPage page = calendar.find(month);
        // İlk ay seçili sayılmaz: ay dönünce takvim kendiliğinden yeni aya geçer
        selectedMonth = page == null || page == calendar.months().get(0) ? null : page.month;
        adapter.setDays(page == null ? Collections.emptyList() : page.days);
        for (int i = 0; i < monthChips.getChildCount(); i++) {
            View chip = monthChips.getChildAt(i);
            boolean selected = page != null && page.month.equals(chip.getTag());
            chip.setSelected(selected);
            if (selected) {
                monthScroll.post(() -> monthScroll.smoothScrollTo(
                        chip.getLeft() - (monthScroll.getWidth() - chip.getWidth()) / 2, 0));
            }
        }
    }

    private void showNoCity() {
        MessageSheetFragment sheet = MessageSheetFragment.newInstance(MessageSheetFragment.args(KEY_NO_CITY,
                R.drawable.baseline_location_on_24, R.string.calendar_no_city_title,
                getString(R.string.prayer_monthly_needs_city),
                R.string.prayer_choose_city, R.string.location_off_decline));
        show(sheet, KEY_NO_CITY);
    }

    private void openCitySelection() {
        startActivity(new Intent(this, CitySelectionActivity.class));
    }

    private void show(DialogFragment sheet, String tag) {
        FragmentManager manager = getSupportFragmentManager();
        if (!manager.isStateSaved() && manager.findFragmentByTag(tag) == null) {
            sheet.show(manager, tag);
        }
    }

    /** Tablo başlığının üst köşeleri */
    private static final class TopCorners extends ViewOutlineProvider {
        @Override
        public void getOutline(View view, Outline outline) {
            int radius = view.getResources().getDimensionPixelSize(R.dimen.calendar_corner);
            outline.setRoundRect(0, 0, view.getWidth(), view.getHeight() + radius, radius);
        }
    }
}
