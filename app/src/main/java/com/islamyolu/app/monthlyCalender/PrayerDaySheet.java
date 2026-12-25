package com.islamyolu.app.monthlyCalender;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.LayoutRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;

import com.islamyolu.app.R;
import com.islamyolu.app.Utils.ImageSharer;
import com.islamyolu.app.prayertimes.PrayerDisplay;
import com.islamyolu.app.prayertimes.PrayerSlot;
import com.islamyolu.app.sound.AppSound;
import com.islamyolu.app.sound.SoundManager;
import com.islamyolu.app.ui.ExpandedSheetFragment;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Takvimde dokunulan günün vakitleri; resim olarak paylaşılabilir. */
public class PrayerDaySheet extends ExpandedSheetFragment {

    static final String TAG = "prayer_day";

    private static final String ARG_DATE = "date";
    private static final String ARG_HIJRI = "hijri";
    private static final String ARG_CITY = "city";
    private static final String ARG_TIMES = "times";

    @NonNull
    static PrayerDaySheet newInstance(@NonNull PrayerCalendar.Day day, @NonNull String city) {
        String[] times = new String[PrayerSlot.values().length];
        for (PrayerSlot slot : PrayerSlot.values()) {
            times[slot.ordinal()] = PrayerDisplay.time(slot.timeOf(day.times));
        }
        Bundle args = new Bundle();
        args.putString(ARG_DATE, day.date.toString());
        args.putString(ARG_HIJRI, day.times.getHijri());
        args.putString(ARG_CITY, city);
        args.putStringArray(ARG_TIMES, times);
        PrayerDaySheet sheet = new PrayerDaySheet();
        sheet.setArguments(args);
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_prayer_day, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        fill(view, R.layout.item_prayer_day_time);
        ViewCompat.setAccessibilityHeading(view.findViewById(R.id.dayTitle), true);
        view.findViewById(R.id.dayShare).setOnClickListener(v -> share());
    }

    private void share() {
        SoundManager.from(requireContext()).play(AppSound.COMMON_BUTTON);
        View image = LayoutInflater.from(requireContext())
                .inflate(R.layout.view_prayer_day_share, new FrameLayout(requireContext()), false);
        fill(image, R.layout.item_prayer_day_share_time);
        // Resim arka planda yazılır; o sırada pencere kapanmış olabilir
        ImageSharer.share(requireActivity(), image);
    }

    private void fill(View view, @LayoutRes int rowLayout) {
        Bundle args = requireArguments();
        DateTimeFormatter format = DateTimeFormatter.ofPattern("d MMMM yyyy EEEE",
                getResources().getConfiguration().getLocales().get(0));
        ((TextView) view.findViewById(R.id.dayTitle)).setText(
                LocalDate.parse(args.getString(ARG_DATE)).format(format));
        String city = args.getString(ARG_CITY, "");
        String hijri = args.getString(ARG_HIJRI);
        // Hicri tarih yoksa hesaplanan bugünün tarihi yazılmaz: bu başka bir gün
        ((TextView) view.findViewById(R.id.daySubtitle)).setText(hijri == null ? city
                : getString(R.string.calendar_day_subtitle, PrayerDisplay.hijri(requireContext(), hijri), city));
        LinearLayout rows = view.findViewById(R.id.dayTimes);
        String[] times = args.getStringArray(ARG_TIMES);
        for (PrayerSlot slot : PrayerSlot.values()) {
            View row = LayoutInflater.from(rows.getContext()).inflate(rowLayout, rows, false);
            ((TextView) row.findViewById(R.id.slotName)).setText(PrayerDisplay.nameRes(slot));
            ((TextView) row.findViewById(R.id.slotTime)).setText(
                    times != null ? times[slot.ordinal()] : PrayerDisplay.EMPTY_TIME);
            rows.addView(row);
        }
    }
}
