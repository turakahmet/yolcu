package com.islamyolu.app.islamicDays;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Diyanet'in dini günler listesi (importantDays.json), tarih sırasıyla; bayramlar tek kayıttır. */
final class ReligiousCalendar {

    private static final Locale TURKISH = Locale.forLanguageTag("tr");
    private static final List<String> MONTHS = Arrays.asList("ocak", "şubat", "mart", "nisan", "mayıs",
            "haziran", "temmuz", "ağustos", "eylül", "ekim", "kasım", "aralık");
    private static final String EVE_SUFFIX = "Arefesi";

    private static final class Entry {
        final ReligiousDayType type;
        final LocalDate date;
        final boolean eve;

        Entry(ReligiousDayType type, LocalDate date, boolean eve) {
            this.type = type;
            this.date = date;
            this.eve = eve;
        }
    }

    private final List<ReligiousEvent> events;

    private ReligiousCalendar(List<ReligiousEvent> events) {
        this.events = events;
    }

    /** @throws JsonParseException dosya bozuk ya da boşsa; tanınmayan dini gün adı atlanır */
    @NonNull
    static ReligiousCalendar parse(@NonNull String json) {
        IslamicDayResponse[] days = new Gson().fromJson(json, IslamicDayResponse[].class);
        if (days == null || days.length == 0) {
            throw new JsonParseException("Dini gün listesi boş");
        }
        List<Entry> entries = new ArrayList<>();
        for (IslamicDayResponse day : days) {
            if (day == null || day.getDiniGun() == null) {
                throw new JsonParseException("Eksik dini gün kaydı");
            }
            ReligiousDayType type = ReligiousDayType.of(day.getDiniGun());
            if (type != null) {
                entries.add(new Entry(type, date(day), day.getDiniGun().endsWith(EVE_SUFFIX)));
            }
        }
        if (entries.isEmpty()) {
            throw new JsonParseException("Tanınan dini gün yok");
        }
        entries.sort(Comparator.comparing(entry -> entry.date));
        return new ReligiousCalendar(Collections.unmodifiableList(group(entries)));
    }

    private static LocalDate date(IslamicDayResponse day) {
        try {
            int month = MONTHS.indexOf(evening(day.getAy()).toLowerCase(TURKISH)) + 1;
            return LocalDate.of(day.getYil(), month, Integer.parseInt(evening(day.getGun())));
        } catch (DateTimeException | NumberFormatException | NullPointerException e) {
            throw new JsonParseException("Geçersiz tarih: " + day, e);
        }
    }

    /** Kandiller "11/12" diye de yazılır (iki günü bağlayan gece); ilki kandil akşamıdır. */
    private static String evening(String value) {
        return value.split("/")[0].trim();
    }

    /** Aynı bayramın art arda gelen günlerini birleştirir. */
    private static List<ReligiousEvent> group(List<Entry> entries) {
        List<ReligiousEvent> events = new ArrayList<>();
        int i = 0;
        while (i < entries.size()) {
            Entry start = entries.get(i);
            Entry end = start;
            int next = i + 1;
            while (start.type.isEid() && next < entries.size() && entries.get(next).type == start.type
                    && entries.get(next).date.equals(end.date.plusDays(1))) {
                end = entries.get(next++);
            }
            boolean hasEve = start.eve && next > i + 1;
            events.add(new ReligiousEvent(start.type, hasEve ? start.date : null,
                    hasEve ? entries.get(i + 1).date : start.date, end.date));
            i = next;
        }
        return events;
    }

    /** Sürmekte olan ya da sıradaki; liste bittiyse null. */
    @Nullable
    ReligiousEvent next(@NonNull LocalDate today) {
        for (ReligiousEvent event : events) {
            if (!event.isPast(today)) {
                return event;
            }
        }
        return null;
    }

    /** Bugünden başlayarak bir yıl; yıl dönümünde liste boşalmaz. */
    @NonNull
    List<ReligiousEvent> upcoming(@NonNull LocalDate today) {
        LocalDate end = today.plusYears(1);
        List<ReligiousEvent> result = new ArrayList<>();
        for (ReligiousEvent event : events) {
            if (!event.isPast(today) && event.first.isBefore(end)) {
                result.add(event);
            }
        }
        return result;
    }

    @NonNull
    List<ReligiousEvent> inYear(int year) {
        List<ReligiousEvent> result = new ArrayList<>();
        for (ReligiousEvent event : events) {
            if (event.first.getYear() == year) {
                result.add(event);
            }
        }
        return result;
    }

    /** Listenin son yılı */
    int lastYear() {
        return events.get(events.size() - 1).first.getYear();
    }
}
