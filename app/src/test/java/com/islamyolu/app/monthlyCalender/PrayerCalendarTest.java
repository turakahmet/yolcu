package com.islamyolu.app.monthlyCalender;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.islamyolu.app.prayertimes.db.PrayerDayEntity;

import org.junit.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/** Takvimin aylara bölünmesi: bugünden başlar, yıl dönümünü ve veri bitişini doğru işler. */
public class PrayerCalendarTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 25);

    private static List<PrayerDayEntity> days(LocalDate from, int count) {
        List<PrayerDayEntity> days = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            days.add(new PrayerDayEntity(1, from.plusDays(i).toString(), "06:09", "07:56", "12:19",
                    "14:11", "16:31", "18:06", null, null, 60));
        }
        return days;
    }

    @Test
    public void startsTodayAndCoversWholeYear() {
        PrayerCalendar calendar = PrayerCalendar.of(days(TODAY.minusDays(2), 368), TODAY);
        assertEquals(13, calendar.months().size());
        PrayerCalendar.MonthPage first = calendar.months().get(0);
        assertEquals(7, first.days.size());
        assertTrue(first.days.get(0).today);
        assertTrue("25 Aralık 2026 cuma", first.days.get(0).isFriday());
        assertFalse(first.days.get(1).today);
        assertEquals(31, calendar.months().get(1).days.size());
    }

    @Test
    public void yearIsShownOnlyWhereNeeded() {
        List<PrayerCalendar.MonthPage> months = PrayerCalendar.of(days(TODAY, 366), TODAY).months();
        assertFalse(months.get(0).showYear);
        assertTrue("Ocak 2027", months.get(1).showYear);
        assertFalse(months.get(2).showYear);
        assertTrue("İkinci aralık karışmasın", months.get(12).showYear);
    }

    @Test
    public void missingMonthFallsBackToFirst() {
        PrayerCalendar calendar = PrayerCalendar.of(days(TODAY, 40), TODAY);
        assertEquals(YearMonth.of(2027, 1), calendar.find(YearMonth.of(2027, 1)).month);
        assertEquals(YearMonth.of(2026, 12), calendar.find(YearMonth.of(2026, 11)).month);
        assertEquals(YearMonth.of(2026, 12), calendar.find(null).month);
    }

    @Test
    public void emptyWhenDataEnded() {
        PrayerCalendar calendar = PrayerCalendar.of(days(TODAY.minusDays(9), 5), null);
        assertTrue(calendar.months().isEmpty());
        assertNull(calendar.find(null));
    }
}
