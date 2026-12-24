package com.islamyolu.app.main;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Hadis metni yalnızca giriş ":" ile bitip tırnak açılıyorsa ayrılır; metin hiçbir durumda değişmez. */
public class HadithTextTest {

    @Test
    public void girisVeHadisAyrilir() {
        HadithText text = HadithText.of("İbn Ömer’in naklettiğine göre, Resûlullah (sav) şöyle buyurmuştur: “İslâm beş esas üzerine kurulmuştur.”");
        assertEquals("İbn Ömer’in naklettiğine göre, Resûlullah (sav) şöyle buyurmuştur:", text.intro);
        assertEquals("“İslâm beş esas üzerine kurulmuştur.”", text.body);
    }

    @Test
    public void ikiNoktaYoksaTekParcaKalir() {
        String source = "Resûlullah (sav), “Müflis kimdir, biliyor musunuz?” diye sordu.";
        HadithText text = HadithText.of(source);
        assertEquals("", text.intro);
        assertEquals(source, text.body);
    }

    @Test
    public void tirnaksizVeTirnaklaBaslayanMetinTekParca() {
        assertEquals("Tırnaksız metin", HadithText.of("Tırnaksız metin").body);
        assertEquals("“Alıntı”", HadithText.of("“Alıntı”").body);
        assertEquals("", HadithText.of("“Alıntı”").intro);
    }
}
