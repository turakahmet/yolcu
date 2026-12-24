package com.islamyolu.app.game;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Kelime oyunundaki harf kutularının satırlara dağılımı: her kelime kendi satırında başlar,
 * satıra sığmayan kelime birbirine yakın uzunlukta parçalara bölünür (ör. 11 harf → 6 + 5).
 * <p>
 * Saf Java'dır; birim testle doğrulanır.
 */
final class LetterRows {

    private LetterRows() {
    }

    /**
     * @param words     yanıtın kelimeleri
     * @param maxPerRow bir satıra sığan en çok kutu (en az 1)
     * @return satırlardaki kutu sayıları, sırayla
     */
    @NonNull
    static List<Integer> split(@NonNull String[] words, int maxPerRow) {
        if (maxPerRow < 1) {
            throw new IllegalArgumentException("Satırda en az bir kutu olmalı: " + maxPerRow);
        }
        List<Integer> rows = new ArrayList<>();
        for (String word : words) {
            int remaining = word.length();
            int rowCount = (remaining + maxPerRow - 1) / maxPerRow;
            while (rowCount > 0) {
                int size = (remaining + rowCount - 1) / rowCount;
                rows.add(size);
                remaining -= size;
                rowCount--;
            }
        }
        return rows;
    }
}
