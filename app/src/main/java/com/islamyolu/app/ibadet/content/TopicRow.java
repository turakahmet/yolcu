package com.islamyolu.app.ibadet.content;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Konu sayfasının bir satırı. Konu; bölüm kartlarına, numaralı maddelere ve kutulara açılır. */
public final class TopicRow {

    public enum Kind {HEADER, CHIPS, TITLE, TEXT, HEADING, ITEM, QUOTE, ARABIC, SOURCE}

    public final Kind kind;
    @Nullable
    public final IbadetContent.Block block;
    /** Bölüm başlığı (TITLE) */
    @Nullable
    public final String title;
    /** Madde ya da dua sırası; numarasızsa 0 */
    public final int number;
    /** Aynı karttaki ilk/son satır mı (köşe yuvarlama ve ayırıcı için) */
    public boolean cardStart;
    public boolean cardEnd;

    private TopicRow(Kind kind, @Nullable IbadetContent.Block block, @Nullable String title, int number) {
        this.kind = kind;
        this.block = block;
        this.title = title;
        this.number = number;
    }

    /** Beyaz bölüm kartının parçası mı; değilse kendi kutusunda durur. */
    public boolean inCard() {
        return kind == Kind.TITLE || kind == Kind.TEXT || kind == Kind.HEADING || kind == Kind.ITEM;
    }

    @NonNull
    public static List<TopicRow> of(@NonNull IbadetContent.Topic topic, boolean withHeader) {
        List<TopicRow> rows = new ArrayList<>();
        if (withHeader) {
            rows.add(new TopicRow(Kind.HEADER, null, null, 0));
        }
        if (sectionTitles(topic).size() > 1) {
            rows.add(new TopicRow(Kind.CHIPS, null, null, 0));
        }
        int duaNumber = 0;
        boolean arabic = false;
        for (IbadetContent.Section section : topic.sections) {
            if (!isEmpty(section.title)) {
                rows.add(new TopicRow(Kind.TITLE, null, section.title, 0));
            }
            int itemNumber = 0;
            for (IbadetContent.Block block : section.blocks) {
                if (block.type == null) {
                    continue;
                }
                arabic |= !isEmpty(block.ar);
                switch (block.type) {
                    case IbadetContent.Block.TEXT:
                        rows.add(new TopicRow(Kind.TEXT, block, null, 0));
                        break;
                    case IbadetContent.Block.HEADING:
                        itemNumber = 0;
                        rows.add(new TopicRow(Kind.HEADING, block, null, 0));
                        break;
                    case IbadetContent.Block.ITEM:
                        rows.add(new TopicRow(Kind.ITEM, block, null, ++itemNumber));
                        break;
                    case IbadetContent.Block.AYET:
                    case IbadetContent.Block.HADIS:
                        rows.add(new TopicRow(Kind.QUOTE, block, null, 0));
                        break;
                    case IbadetContent.Block.DUA:
                        rows.add(new TopicRow(Kind.ARABIC, block, null, ++duaNumber));
                        break;
                    case IbadetContent.Block.ARAPCA:
                        rows.add(new TopicRow(Kind.ARABIC, block, null, 0));
                        break;
                    default:
                        // Yeni sürümde eklenen tür: eski uygulama atlar
                        break;
                }
            }
        }
        if (arabic) {
            rows.add(new TopicRow(Kind.SOURCE, null, null, 0));
        }
        markCards(rows);
        return rows;
    }

    /** Hızlı geçiş düğmelerinde gösterilecek bölüm başlıkları. */
    @NonNull
    public static List<String> sectionTitles(@NonNull IbadetContent.Topic topic) {
        List<String> titles = new ArrayList<>();
        for (IbadetContent.Section section : topic.sections) {
            if (!isEmpty(section.title)) {
                titles.add(section.title);
            }
        }
        return titles;
    }

    private static void markCards(List<TopicRow> rows) {
        for (int i = 0; i < rows.size(); i++) {
            TopicRow row = rows.get(i);
            if (!row.inCard()) {
                continue;
            }
            // Her bölüm başlığı yeni bir kart başlatır
            row.cardStart = i == 0 || !rows.get(i - 1).inCard() || row.kind == Kind.TITLE;
            row.cardEnd = i == rows.size() - 1 || !rows.get(i + 1).inCard()
                    || rows.get(i + 1).kind == Kind.TITLE;
        }
    }

    private static boolean isEmpty(@Nullable String text) {
        return text == null || text.isEmpty();
    }
}
