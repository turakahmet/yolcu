package com.islamyolu.app.play;

import java.util.concurrent.TimeUnit;

/** Puanlama ve güncelleme pencerelerinin ne zaman gösterileceği (Android'e bağlı değildir). */
final class PlayPromptPolicy {

    static final int REVIEW_MIN_VISITS = 5;
    static final long REVIEW_MIN_AGE = TimeUnit.DAYS.toMillis(3);
    static final long REVIEW_INTERVAL = TimeUnit.DAYS.toMillis(60);
    static final long VISIT_GAP = TimeUnit.HOURS.toMillis(1);
    static final long UPDATE_SNOOZE = TimeUnit.DAYS.toMillis(1);

    private PlayPromptPolicy() {
    }

    /** Kısa aralıkla yeniden açmak yeni ziyaret sayılmaz. */
    static boolean isNewVisit(long lastVisit, long now) {
        return passed(lastVisit, VISIT_GAP, now);
    }

    static boolean shouldAskReview(int visits, long installedAt, long lastReview, long now) {
        return visits >= REVIEW_MIN_VISITS
                && now - installedAt >= REVIEW_MIN_AGE
                && passed(lastReview, REVIEW_INTERVAL, now);
    }

    /** "Daha sonra" denen sürüm bir gün sorulmaz; daha yeni bir sürüm hemen sorulur. */
    static boolean shouldShowUpdate(int availableVersion, int snoozedVersion, long snoozedAt, long now) {
        return availableVersion != snoozedVersion || passed(snoozedAt, UPDATE_SNOOZE, now);
    }

    /** Kayıt yoksa (0) veya telefonun saati geri alınmışsa süre dolmuş sayılır. */
    private static boolean passed(long since, long duration, long now) {
        return since <= 0 || now < since || now - since >= duration;
    }
}
