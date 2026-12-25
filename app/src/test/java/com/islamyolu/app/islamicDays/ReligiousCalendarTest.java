package com.islamyolu.app.islamicDays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.google.gson.JsonParseException;

import org.junit.BeforeClass;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.List;

/** Uygulamayla gelen gerçek liste üzerinde: sıradaki gün, yıl dönümü ve bayramların birleşmesi. */
public class ReligiousCalendarTest {

    private static ReligiousCalendar calendar;

    @BeforeClass
    public static void load() throws IOException {
        calendar = ReligiousCalendar.parse(new String(
                Files.readAllBytes(Paths.get("src/main/assets/days/importantDays.json")), StandardCharsets.UTF_8));
    }

    @Test
    public void nextCrossesYearEnd() {
        LocalDate today = LocalDate.of(2026, 12, 25);
        ReligiousEvent next = calendar.next(today);
        assertNotNull(next);
        assertEquals(ReligiousDayType.MIRAC, next.type);
        assertEquals(LocalDate.of(2027, 1, 4), next.first);
        assertEquals(10, next.daysUntil(today));
        assertEquals(next, calendar.upcoming(today).get(0));
    }

    @Test
    public void eidIsOneEventWithEve() {
        List<ReligiousEvent> year = calendar.inYear(2027);
        ReligiousEvent fitr = null;
        int adha = 0;
        for (ReligiousEvent event : year) {
            if (event.type == ReligiousDayType.EID_AL_FITR) {
                fitr = event;
            } else if (event.type == ReligiousDayType.EID_AL_ADHA) {
                adha++;
                assertEquals(LocalDate.of(2027, 5, 19), event.last);
            }
        }
        assertEquals(1, adha);
        assertNotNull(fitr);
        assertEquals(LocalDate.of(2027, 3, 8), fitr.eve);
        assertEquals(LocalDate.of(2027, 3, 9), fitr.first);
        assertEquals(LocalDate.of(2027, 3, 11), fitr.last);
        // Arefede bayrama bir gün var, bayram boyunca "bugün"
        assertEquals(1, fitr.daysUntil(fitr.eve));
        assertEquals(0, fitr.daysUntil(fitr.last));
        assertTrue(fitr.isPast(fitr.last.plusDays(1)));
    }

    @Test
    public void everyEidInTheListHasEveAndAllDays() {
        for (int year = 2025; year <= calendar.lastYear(); year++) {
            for (ReligiousEvent event : calendar.inYear(year)) {
                if (event.type.isEid()) {
                    int days = event.type == ReligiousDayType.EID_AL_FITR ? 2 : 3;
                    assertNotNull("Arefe eksik: " + event.first, event.eve);
                    assertEquals("Bayram günleri: " + event.first, event.first.plusDays(days), event.last);
                }
            }
        }
    }

    @Test
    public void nightWrittenWithTwoDatesIsItsEvening() {
        // "31/01 EKİM/KASIM 2030": 31 Ekim akşamı
        ReligiousEvent next = calendar.next(LocalDate.of(2030, 10, 30));
        assertNotNull(next);
        assertEquals(LocalDate.of(2030, 10, 31), next.first);
    }

    @Test
    public void endOfListAndBrokenData() {
        assertNull(calendar.next(LocalDate.of(2040, 1, 1)));
        assertThrows(JsonParseException.class, () -> ReligiousCalendar.parse("[]"));
        assertThrows(JsonParseException.class, () -> ReligiousCalendar.parse(
                "[{\"gun\":\"31\",\"ay\":\"ŞUBAT\",\"yil\":2027,\"dini_gun\":\"Aşure Günü\"}]"));
    }
}
