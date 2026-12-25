package com.islamyolu.app.islamicDays;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.LayoutRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;

import com.bumptech.glide.Glide;
import com.islamyolu.app.R;
import com.islamyolu.app.Utils.ImageSharer;
import com.islamyolu.app.sound.AppSound;
import com.islamyolu.app.sound.SoundManager;
import com.islamyolu.app.ui.ExpandedSheetFragment;

import java.time.LocalDate;

/** Dini günün ayrıntısı: bayramda bütün günler, kandilde hangi gece olduğu; resim olarak paylaşılır. */
public class ReligiousDaySheet extends ExpandedSheetFragment {

    static final String TAG = "religious_day";

    private static final String ARG_TYPE = "type";
    private static final String ARG_EVE = "eve";
    private static final String ARG_FIRST = "first";
    private static final String ARG_LAST = "last";

    private ReligiousEvent event;
    private ReligiousDayText text;

    @NonNull
    static ReligiousDaySheet newInstance(@NonNull ReligiousEvent event) {
        Bundle args = new Bundle();
        args.putString(ARG_TYPE, event.type.name());
        args.putString(ARG_EVE, event.eve == null ? null : event.eve.toString());
        args.putString(ARG_FIRST, event.first.toString());
        args.putString(ARG_LAST, event.last.toString());
        ReligiousDaySheet sheet = new ReligiousDaySheet();
        sheet.setArguments(args);
        return sheet;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Bundle args = requireArguments();
        String eve = args.getString(ARG_EVE);
        event = new ReligiousEvent(ReligiousDayType.valueOf(args.getString(ARG_TYPE)),
                eve == null ? null : LocalDate.parse(eve),
                LocalDate.parse(args.getString(ARG_FIRST)), LocalDate.parse(args.getString(ARG_LAST)));
        text = new ReligiousDayText(requireContext());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_religious_day, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Glide.with(this).load(event.type.imageRes).centerCrop()
                .into((ImageView) view.findViewById(R.id.religiousImage));
        fill(view, R.layout.item_prayer_day_time);
        ((TextView) view.findViewById(R.id.religiousRemaining))
                .setText(text.remaining(event.daysUntil(LocalDate.now())));
        ViewCompat.setAccessibilityHeading(view.findViewById(R.id.dayTitle), true);
        view.findViewById(R.id.dayShare).setOnClickListener(v -> share());
    }

    private void share() {
        SoundManager.from(requireContext()).play(AppSound.COMMON_BUTTON);
        View image = LayoutInflater.from(requireContext())
                .inflate(R.layout.view_religious_share, new FrameLayout(requireContext()), false);
        // Resim hemen çizilir; Glide beklenmez
        ((ImageView) image.findViewById(R.id.religiousImage)).setImageResource(event.type.imageRes);
        fill(image, R.layout.item_prayer_day_share_time);
        ImageSharer.share(requireActivity(), image);
    }

    private void fill(View view, @LayoutRes int rowLayout) {
        boolean single = event.first.equals(event.last);
        ((TextView) view.findViewById(R.id.dayTitle)).setText(event.type.nameRes);
        ((TextView) view.findViewById(R.id.daySubtitle)).setText(single ? text.full(event.first)
                : text.range(event.first, event.last) + " " + event.last.getYear());

        TextView note = view.findViewById(R.id.religiousNote);
        note.setVisibility(event.type.night ? View.VISIBLE : View.GONE);
        note.setText(getString(R.string.religious_night_note, text.dayMonthWeekday(event.first),
                text.dayMonthWeekday(event.first.plusDays(1))));

        LinearLayout rows = view.findViewById(R.id.dayTimes);
        rows.setVisibility(single ? View.GONE : View.VISIBLE);
        if (single) {
            return;
        }
        if (event.eve != null) {
            addRow(rows, rowLayout, getString(R.string.religious_eve), event.eve);
        }
        int number = 1;
        for (LocalDate date = event.first; !date.isAfter(event.last); date = date.plusDays(1)) {
            addRow(rows, rowLayout, getString(R.string.religious_nth_day, number++), date);
        }
    }

    private void addRow(LinearLayout rows, @LayoutRes int layout, String name, LocalDate date) {
        View row = LayoutInflater.from(rows.getContext()).inflate(layout, rows, false);
        ((TextView) row.findViewById(R.id.slotName)).setText(name);
        ((TextView) row.findViewById(R.id.slotTime)).setText(text.dayMonthWeekday(date));
        rows.addView(row);
    }
}
