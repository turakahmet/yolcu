package com.islamyolu.app.home;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

public class ContestMenuTest {

    @Test
    public void joinsLeftNeverGoesBelowZero() {
        assertEquals(10, ContestGame.joinsLeft(0));
        assertEquals(1, ContestGame.joinsLeft(9));
        assertEquals(0, ContestGame.joinsLeft(10));
        assertEquals(0, ContestGame.joinsLeft(25));
    }

    /** Anahtarlar eski sürümle aynı kalmalı; yoksa kullanıcıların katılımları sıfırlanır. */
    @Test
    public void countKeysStayTheSame() {
        Set<String> keys = new HashSet<>();
        for (ContestGame game : ContestGame.values()) {
            keys.add(game.countKey);
        }
        Set<String> expected = new HashSet<>(java.util.Arrays.asList("infoGameCount", "wordGameCount",
                "matchesGameCount", "kuranGameCount", "siyerGameCount", "peygamberlerGameCount",
                "islamTarihiGameCount"));
        assertEquals(expected, keys);
    }

    @Test
    public void cardsFillTheRow() {
        assertEquals(1, ContestAdapter.gameSpan(1, 4));
        assertEquals(1, ContestAdapter.gameSpan(2, 4));
        assertEquals(1, ContestAdapter.gameSpan(2, 2));
        assertEquals(2, ContestAdapter.gameSpan(4, 2));
        assertEquals(1, ContestAdapter.gameSpan(4, 4));
    }
}
