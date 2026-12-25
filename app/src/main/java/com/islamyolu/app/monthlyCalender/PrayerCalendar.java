package com.islamyolu.app.monthlyCalender;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.islamyolu.app.prayertimes.db.PrayerDayEntity;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Room'daki günlerin aylara bölünmüş hâli: bugünden başlar, verinin sonuna kadar gider. Saf Java. */
final class PrayerCalendar {

    static final class Day {
        @NonNull
        final PrayerDayEntity times;
        @NonNull
        final LocalDate date;
        final boolean today;

        Day(@NonNull PrayerDayEntity times, @NonNull LocalDate date, boolean today) {
            this.times = times;
            this.date = date;
            this.today = today;
        }

        boolean isFriday() {
            return date.getDayOfWeek() == DayOfWeek.FRIDAY;
        }
    }

    static final class MonthPage {
        @NonNull
        final YearMonth month;
        /** Ay adının yanında yıl da yazılır mı: yıl değişince ve aynı ay ikinci kez gelince */
        final boolean showYear;
        @NonNull
        final List<Day> days = new ArrayList<>();

        MonthPage(@NonNull YearMonth month, boolean showYear) {
            this.month = month;
            this.showYear = showYear;
        }
    }

    private final List<MonthPage> months;

    private PrayerCalendar(List<MonthPage> months) {
        this.months = months;
    }

    /** @param today şehrin yerel bugünü; veri bittiyse null (takvim boş kalır) */
    @NonNull
    static PrayerCalendar of(@NonNull List<PrayerDayEntity> days, @Nullable LocalDate today) {
        List<MonthPage> months = new ArrayList<>();
        if (today != null) {
            YearMonth first = YearMonth.from(today);
            MonthPage page = null;
            for (PrayerDayEntity times : days) {
                LocalDate date = LocalDate.parse(times.getDate());
                if (date.isBefore(today)) {
                    continue;
                }
                YearMonth month = YearMonth.from(date);
                if (page == null || !page.month.equals(month)) {
                    boolean newYear = month.getYear() != first.getYear()
                            && (month.getMonth() == Month.JANUARY || month.getMonth() == first.getMonth());
                    page = new MonthPage(month, newYear);
                    months.add(page);
                }
                page.days.add(new Day(times, date, date.equals(today)));
            }
        }
        return new PrayerCalendar(Collections.unmodifiableList(months));
    }

    @NonNull
    List<MonthPage> months() {
        return months;
    }

    /** İstenen ay; artık yoksa (ay bitti, veri değişti) ilk ay. Takvim boşsa null. */
    @Nullable
    MonthPage find(@Nullable YearMonth month) {
        for (MonthPage page : months) {
            if (page.month.equals(month)) {
                return page;
            }
        }
        return months.isEmpty() ? null : months.get(0);
    }
}
