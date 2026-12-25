package com.islamyolu.app.account;

import static org.junit.Assert.assertEquals;

import com.islamyolu.app.account.cloud.UsernamePolicy;
import com.islamyolu.app.account.sync.SyncDecision;
import com.islamyolu.app.account.sync.UsernameSync;

import org.junit.Test;

/** Bulut eşitleme kararı ("en son güncellenen kazanır") ve buluta giden kullanıcı adı biçimi. */
public class AccountSyncRulesTest {

    @Test
    public void bulutDahaYeniyse_bulutKazanir() {
        assertEquals(SyncDecision.PULL,
                SyncDecision.decide(true, 1500, 1_000L, 900, 2_000L, "Ali", "Ali"));
    }

    @Test
    public void cihazdaBekleyenDegisiklikVarsa_buluteGonderilir() {
        assertEquals(SyncDecision.PUSH,
                SyncDecision.decide(true, 1500, 3_000L, 900, 2_000L, "Ali", "Ali"));
    }

    @Test
    public void ayniZamanVeAyniPuan_islemYok() {
        assertEquals(SyncDecision.NONE,
                SyncDecision.decide(false, 900, 2_000L, 900, 2_000L, "Ali", "Ali"));
    }

    @Test
    public void yalnizcaKullaniciAdiDegistiyse_gonderilir() {
        assertEquals(SyncDecision.PUSH,
                SyncDecision.decide(false, 900, 2_000L, 900, 2_000L, "Ayşe", "Ali"));
    }

    @Test
    public void yeniCihazdaAdYoksa_hesaptakiAdGelir() {
        assertEquals(UsernameSync.PULL, UsernameSync.decide(null, false, "Ali"));
    }

    @Test
    public void baskaCihazdaDegisenAd_buCihazaGelir() {
        assertEquals(UsernameSync.PULL, UsernameSync.decide("Ali", false, "Ayşe"));
    }

    @Test
    public void buCihazdaDuzenlenenAd_hesabaYazilir() {
        assertEquals(UsernameSync.PUSH, UsernameSync.decide("Ayşe", true, "Ali"));
    }

    @Test
    public void hesaptaAdYoksa_cihazdakiAdYazilir() {
        assertEquals(UsernameSync.PUSH, UsernameSync.decide("Ali", false, null));
    }

    @Test
    public void adlarAyniysaVeyaHicYoksa_islemYok() {
        assertEquals(UsernameSync.NONE, UsernameSync.decide("Ali", true, "Ali"));
        assertEquals(UsernameSync.NONE, UsernameSync.decide(null, false, null));
    }

    @Test
    public void kullaniciAdi_kirpilirVeBossaYedekKullanilir() {
        assertEquals("Ali", UsernamePolicy.sanitize("  Ali\n ", "Kullanıcı"));
        assertEquals("Kullanıcı", UsernamePolicy.sanitize("   ", "Kullanıcı"));
        assertEquals("Kullanıcı", UsernamePolicy.sanitize(null, "Kullanıcı"));
    }

    @Test
    public void kullaniciAdi_elliKaraktereKisaltilir() {
        StringBuilder longName = new StringBuilder();
        for (int i = 0; i < 60; i++) {
            longName.append('a');
        }
        assertEquals(UsernamePolicy.MAX_LENGTH, UsernamePolicy.sanitize(longName.toString(), "x").length());
    }

    @Test
    public void kullaniciAdi_emojiOrtadanBolunmez() {
        StringBuilder name = new StringBuilder();
        for (int i = 0; i < 49; i++) {
            name.append('a');
        }
        name.append("\uD83D\uDE00"); // 49 harf + emoji (2 karakter) = 51
        String result = UsernamePolicy.sanitize(name.toString(), "x");
        assertEquals(49, result.length());
    }
}
