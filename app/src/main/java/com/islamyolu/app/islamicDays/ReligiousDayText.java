package com.islamyolu.app.islamicDays;

import android.content.Context;
import android.text.format.DateFormat;

import androidx.annotation.NonNull;

import com.islamyolu.app.R;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Dini gün tarihlerinin uygulama dilinde yazılışı. */
final class ReligiousDayText {

    private final Context context;
    private final Locale locale;

    ReligiousDayText(@NonNull Context context) {
        this.context = context;
        locale = context.getResources().getConfiguration().getLocales().get(0);
    }

    /** "4 Ocak 2027 Pazartesi" */
    @NonNull
    String full(@NonNull LocalDate date) {
        return format(date, "d MMMM yyyy EEEE");
    }

    /** "4 Ocak Pazartesi" */
    @NonNull
    String dayMonthWeekday(@NonNull LocalDate date) {
        return format(date, "d MMMM EEEE");
    }

    @NonNull
    String shortMonth(@NonNull LocalDate date) {
        return date.format(DateTimeFormatter.ofPattern("LLL", locale)).toUpperCase(locale);
    }

    @NonNull
    String monthYear(@NonNull LocalDate date) {
        String text = date.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale));
        return text.substring(0, 1).toUpperCase(locale) + text.substring(1);
    }

    /** Listede adın altındaki satır: gün adı ya da "9–11 Mart · Arefe 8 Mart" */
    @NonNull
    String detail(@NonNull ReligiousEvent event) {
        if (event.first.equals(event.last)) {
            return event.first.format(DateTimeFormatter.ofPattern("EEEE", locale));
        }
        String range = range(event.first, event.last);
        return event.eve == null ? range
                : context.getString(R.string.religious_range_with_eve, range, format(event.eve, "d MMMM"));
    }

    @NonNull
    String range(@NonNull LocalDate from, @NonNull LocalDate to) {
        String start = from.getMonth() == to.getMonth()
                ? String.valueOf(from.getDayOfMonth()) : format(from, "d MMMM") + " ";
        return start + (from.getMonth() == to.getMonth() ? "–" : "– ")
                + to.format(DateTimeFormatter.ofPattern("d MMMM", locale));
    }

    @NonNull
    String remaining(long days) {
        return days == 0 ? context.getString(R.string.calendar_today)
                : days < 0 ? context.getString(R.string.religious_passed)
                : context.getResources().getQuantityString(R.plurals.religious_days_left, (int) days, (int) days);
    }

    private String format(LocalDate date, String skeleton) {
        return date.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale));
    }
}
