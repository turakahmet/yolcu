package com.islamyolu.app.ibadet;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Konu ızgarasında her satır dolu olmalı: son kartın yanında boşluk kalmaz. */
public class IbadetHomeAdapterTest {

    @Test
    public void rowsAreAlwaysFilled() {
        for (int columns = 2; columns <= 4; columns++) {
            for (int count = 1; count <= 9; count++) {
                int total = 0;
                for (int i = 0; i < count; i++) {
                    int span = IbadetHomeAdapter.topicSpan(i, count, columns);
                    // Kart satırın dışına taşmaz
                    assertEquals(true, total % columns + span <= columns);
                    total += span;
                }
                assertEquals(columns + " sütun, " + count + " konu", 0, total % columns);
            }
        }
    }
}
