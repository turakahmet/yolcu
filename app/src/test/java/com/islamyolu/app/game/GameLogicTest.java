package com.islamyolu.app.game;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;

/** Oyunların saf Java kuralları: süre biçimi, kutu satırları ve kelime karşılaştırma. */
public class GameLogicTest {

    @Test
    public void sureDakikaSaniyeYazilir() {
        assertEquals("4:00", GameClock.format(240));
        assertEquals("0:09", GameClock.format(9));
        assertEquals("0:00", GameClock.format(-1));
    }

    @Test
    public void herKelimeKendiSatirinda() {
        assertEquals(Arrays.asList(4, 4), LetterRows.split(new String[]{"SEVR", "DAĞI"}, 8));
    }

    @Test
    public void sigmayanKelimeDengeliBolunur() {
        assertEquals(Arrays.asList(6, 5), LetterRows.split(new String[]{"ABDULMUTTAL"}, 8));
        assertEquals(Arrays.asList(8), LetterRows.split(new String[]{"ABCDEFGH"}, 8));
        assertEquals(Arrays.asList(3, 2, 2), LetterRows.split(new String[]{"ABCDEFG"}, 3));
    }

    @Test
    public void yanitKelimelereAyrilir() {
        assertArrayEquals(new String[]{"HİRA", "DAĞI"}, WordAnswer.words(" Hira  dağı "));
    }

    @Test
    public void turkceVeSapkaliHarflerEsitSayilir() {
        assertTrue(WordAnswer.matches("KABE", "KÂBE"));
        assertTrue(WordAnswer.matches("ışık", "IŞIK"));
        assertTrue(WordAnswer.matches("İNSIRAH", "İNŞİRAH"));
        assertFalse(WordAnswer.matches("HIRA", "HARA"));
        assertFalse(WordAnswer.matches(null, "HİRA"));
    }
}
