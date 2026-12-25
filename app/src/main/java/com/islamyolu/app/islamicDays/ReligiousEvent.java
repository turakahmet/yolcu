package com.islamyolu.app.islamicDays;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Bir kandil, dini gün ya da arefesiyle birlikte bütün bir bayram. */
final class ReligiousEvent {

    @NonNull
    final ReligiousDayType type;
    /** Bayramda arefe; diğerlerinde null */
    @Nullable
    final LocalDate eve;
    /** Asıl gün; bayramda birinci gün */
    @NonNull
    final LocalDate first;
    @NonNull
    final LocalDate last;

    ReligiousEvent(@NonNull ReligiousDayType type, @Nullable LocalDate eve,
                   @NonNull LocalDate first, @NonNull LocalDate last) {
        this.type = type;
        this.eve = eve;
        this.first = first;
        this.last = last;
    }

    boolean isPast(@NonNull LocalDate today) {
        return last.isBefore(today);
    }

    /** Asıl güne kalan gün; 0: bugün (bayram sürerken de), negatif: geçti. */
    long daysUntil(@NonNull LocalDate today) {
        return !first.isAfter(today) && !isPast(today) ? 0 : ChronoUnit.DAYS.between(today, first);
    }
}
