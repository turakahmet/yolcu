package com.islamyolu.app.Rozet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.islamyolu.app.home.ContestGame;

import org.junit.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public class BadgeShelfTest {

    private final Set<BadgeType> earned = EnumSet.of(BadgeType.BILGI_YARISMA_1, BadgeType.KURAN_YARISMA_1);

    @Test
    public void allBadgesAreGroupedByContest() {
        List<BadgeShelf.Section> sections = BadgeShelf.sections(earned::contains, BadgeShelf.Filter.ALL);
        assertEquals(BadgeGroup.values().length, sections.size());
        int total = 0;
        for (BadgeShelf.Section section : sections) {
            assertEquals(section.total, section.badges.size());
            total += section.total;
        }
        assertEquals(30, total);
        assertEquals(1, sections.get(0).earned);
    }

    @Test
    public void filterHidesEmptyContestsButKeepsTheirProgress() {
        List<BadgeShelf.Section> sections = BadgeShelf.sections(earned::contains, BadgeShelf.Filter.EARNED);
        assertEquals(2, sections.size());
        assertEquals(1, sections.get(0).badges.size());
        assertEquals(6, sections.get(0).total);
        assertEquals(5, BadgeShelf.sections(earned::contains, BadgeShelf.Filter.REMAINING).get(0).badges.size());
        assertTrue(BadgeShelf.sections(b -> false, BadgeShelf.Filter.EARNED).isEmpty());
    }

    @Test
    public void nearestIsTheMostPlayedContest() {
        assertEquals(BadgeType.SIYER_YARISMA_3, BadgeShelf.nearest(earned::contains,
                group -> group == BadgeGroup.SIYER ? 7 : group == BadgeGroup.WORD ? 3 : 0));
    }

    @Test
    public void nearestFallsBackToTheFirstMissingBadge() {
        assertEquals(BadgeType.BILGI_YARISMA_2, BadgeShelf.nearest(earned::contains, group -> 0));
        assertNull(BadgeShelf.nearest(badge -> true, group -> 5));
    }

    /** Kazanılan rozetler enum adıyla saklanır; ad değişirse kullanıcının rozeti kaybolur. */
    @Test
    public void namesStayTheSame() {
        StringBuilder names = new StringBuilder();
        for (BadgeType badge : BadgeType.values()) {
            names.append(badge.name()).append(' ');
        }
        assertEquals("BILGI_YARISMA_1 BILGI_YARISMA_2 BILGI_YARISMA_3 BILGI_YARISMA_4 BILGI_YARISMA_5 "
                + "BILGI_YARISMA_KAZANAN KELIME_YARISMA_1 KELIME_YARISMA_2 KELIME_YARISMA_3 KELIME_YARISMA_4 "
                + "KELIME_YARISMA_5 KELIME_YARISMA_KAZANAN ESMA_YARISMA_1 ESMA_YARISMA_2 ESMA_YARISMA_3 "
                + "ESMA_YARISMA_4 ESMA_YARISMA_5 ESMA_YARISMA_KAZANAN KURAN_YARISMA_1 KURAN_YARISMA_2 "
                + "KURAN_YARISMA_3 SIYER_YARISMA_1 SIYER_YARISMA_2 SIYER_YARISMA_3 PEYGAMBERLER_YARISMA_1 "
                + "PEYGAMBERLER_YARISMA_2 PEYGAMBERLER_YARISMA_3 ISLAMTARIHI_YARISMA_1 ISLAMTARIHI_YARISMA_2 "
                + "ISLAMTARIHI_YARISMA_3 ", names.toString());
    }

    @Test
    public void everyGroupHasItsContest() {
        for (BadgeGroup group : BadgeGroup.values()) {
            assertEquals(group.name(), ContestGame.of(group).name());
        }
        for (ContestGame game : ContestGame.values()) {
            if (game.badge != null) {
                assertTrue(game.badge.countsJoins());
                assertEquals(game.name(), game.badge.group.name());
            }
        }
    }
}
