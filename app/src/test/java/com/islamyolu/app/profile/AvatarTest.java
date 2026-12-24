package com.islamyolu.app.profile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

public class AvatarTest {

    /** Önceki sürümlerde kaydedilen adlar: biri bile değişirse kullanıcının seçimi kaybolur */
    @Test
    public void oldSavedNamesAreStillKnown() {
        for (int i = 1; i <= 6; i++) {
            assertEquals("MAN_" + i, Avatar.fromName("MAN_" + i).name());
            assertEquals("WOMEN_" + i, Avatar.fromName("WOMEN_" + i).name());
        }
    }

    @Test
    public void unknownOrMissingNameFallsBackToDefault() {
        assertEquals(Avatar.MAN_1, Avatar.fromName(null));
        assertEquals(Avatar.MAN_1, Avatar.fromName(""));
        assertEquals(Avatar.MAN_1, Avatar.fromName("SILINMIS_RESIM"));
    }

    /** Seçme penceresinde her grup 6'lı ve 3'lü satırları tam doldurur; resimler tekrar etmez */
    @Test
    public void groupsFillRowsAndImagesAreUnique() {
        Set<Integer> images = new HashSet<>();
        int[] counts = new int[Avatar.Group.values().length];
        for (Avatar avatar : Avatar.values()) {
            assertTrue(avatar.name(), images.add(avatar.getResId()));
            counts[avatar.getGroup().ordinal()]++;
        }
        for (int count : counts) {
            assertEquals(0, count % 6);
        }
    }
}
