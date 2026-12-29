package com.islamyolu.app.play;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.concurrent.TimeUnit;

public class PlayPromptPolicyTest {

    private static final long NOW = TimeUnit.DAYS.toMillis(20_000);

    private static long daysAgo(long days) {
        return NOW - TimeUnit.DAYS.toMillis(days);
    }

    @Test
    public void kisaAraliklaAcmakYeniZiyaretSayilmaz() {
        assertTrue(PlayPromptPolicy.isNewVisit(0, NOW));
        assertFalse(PlayPromptPolicy.isNewVisit(NOW - TimeUnit.MINUTES.toMillis(10), NOW));
        assertTrue(PlayPromptPolicy.isNewVisit(NOW - TimeUnit.HOURS.toMillis(1), NOW));
    }

    @Test
    public void puanlamaBirkacZiyaretVeUcGunSonraSorulur() {
        assertTrue(PlayPromptPolicy.shouldAskReview(5, daysAgo(3), 0, NOW));
        assertFalse(PlayPromptPolicy.shouldAskReview(4, daysAgo(3), 0, NOW));
        assertFalse(PlayPromptPolicy.shouldAskReview(5, daysAgo(2), 0, NOW));
    }

    @Test
    public void puanlamaSikSorulmaz() {
        assertFalse(PlayPromptPolicy.shouldAskReview(50, daysAgo(100), daysAgo(59), NOW));
        assertTrue(PlayPromptPolicy.shouldAskReview(50, daysAgo(100), daysAgo(60), NOW));
    }

    @Test
    public void ertelenenGuncellemeBirGunSorulmaz() {
        assertTrue(PlayPromptPolicy.shouldShowUpdate(26, 0, 0, NOW));
        assertFalse(PlayPromptPolicy.shouldShowUpdate(26, 26, NOW - TimeUnit.HOURS.toMillis(23), NOW));
        assertTrue(PlayPromptPolicy.shouldShowUpdate(26, 26, daysAgo(1), NOW));
        assertTrue("Daha yeni sürüm hemen sorulur",
                PlayPromptPolicy.shouldShowUpdate(27, 26, NOW, NOW));
    }

    @Test
    public void saatGeriAlinirsaTakilmaz() {
        assertTrue(PlayPromptPolicy.isNewVisit(NOW + 1, NOW));
        assertTrue(PlayPromptPolicy.shouldShowUpdate(26, 26, NOW + 1, NOW));
    }
}
