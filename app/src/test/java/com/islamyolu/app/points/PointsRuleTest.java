package com.islamyolu.app.points;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class PointsRuleTest {

    @Test
    public void miktarlarOncekiSurumleAyni() {
        // Oyunlardaki eski sabitlerle aynı olmalı (davranış değişmesin)
        assertEquals(80, PointsRule.QUIZ_CORRECT_EASY.amount());
        assertEquals(100, PointsRule.QUIZ_CORRECT_MEDIUM.amount());
        assertEquals(150, PointsRule.QUIZ_CORRECT_HARD.amount());
        assertEquals(120, PointsRule.QUIZ_JOKER_FIFTY.amount());
        assertEquals(180, PointsRule.QUIZ_JOKER_HINT.amount());
        assertEquals(200, PointsRule.QUIZ_JOKER_DOUBLE.amount());
        assertEquals(1000, PointsRule.QUIZ_CONTINUE_AFTER_WRONG.amount());
        assertEquals(50, PointsRule.MATCH_CORRECT.amount());
        assertEquals(20, PointsRule.MATCH_WRONG.amount());
        assertEquals(30, PointsRule.WORD_CORRECT_PER_LETTER.amount());
        assertEquals(100, PointsRule.WORD_JOKER_LETTER.amount());
    }

    @Test
    public void carpanliMiktar() {
        assertEquals(3000, PointsRule.QUIZ_CONTINUE_AFTER_WRONG.amount(3));
        assertEquals(0, PointsRule.WORD_CORRECT_PER_LETTER.amount(0));
    }

    @Test
    public void carpanTasmazSinirlanir() {
        assertEquals(Integer.MAX_VALUE, PointsRule.QUIZ_CONTINUE_AFTER_WRONG.amount(Integer.MAX_VALUE));
    }

    @Test(expected = IllegalArgumentException.class)
    public void negatifCarpanReddedilir() {
        PointsRule.WORD_CORRECT_PER_LETTER.amount(-1);
    }

    @Test
    public void zorlugaGoreKural() {
        assertEquals(PointsRule.QUIZ_CORRECT_EASY, PointsRule.quizCorrect(1));
        assertEquals(PointsRule.QUIZ_CORRECT_MEDIUM, PointsRule.quizCorrect(2));
        assertEquals(PointsRule.QUIZ_CORRECT_HARD, PointsRule.quizCorrect(3));
        assertNull(PointsRule.quizCorrect(0));
        assertNull(PointsRule.quizCorrect(4));
    }

    @Test
    public void kazanimVeHarcamaTurleriAyrik() {
        for (PointsRule rule : PointsRule.values()) {
            boolean earn = rule.name().contains("CORRECT");
            assertEquals(rule.name(), earn ? PointsRule.Kind.EARN : PointsRule.Kind.SPEND, rule.getKind());
        }
    }
}
