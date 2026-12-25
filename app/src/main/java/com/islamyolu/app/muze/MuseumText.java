package com.islamyolu.app.muze;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Eser metnini bölümlere ayırır. Metinde "❖" bölüm başlığını, "•" maddeyi, "1." ya da noktalama
 * içermeyen kısa satır ara başlığı gösterir; kalan satırlar paragraftır.
 */
final class MuseumText {

    enum Kind {PARAGRAPH, SUBTITLE, BULLET}

    static final class Line {
        final Kind kind;
        final String text;

        Line(Kind kind, String text) {
            this.kind = kind;
            this.text = text;
        }
    }

    static final class Section {
        final String title;
        final List<Line> lines = new ArrayList<>();

        Section(String title) {
            this.title = title;
        }
    }

    private static final Pattern NUMBER = Pattern.compile("^\\d+\\.\\s*");
    private static final int MAX_SUBTITLE = 45;

    /** Başlıktan önceki giriş */
    final List<Line> intro = new ArrayList<>();
    final List<Section> sections = new ArrayList<>();

    private MuseumText() {
    }

    @NonNull
    static MuseumText parse(@NonNull String raw) {
        MuseumText text = new MuseumText();
        List<Line> target = text.intro;
        for (String row : raw.split("\n")) {
            String line = row.trim();
            if (line.isEmpty()) {
                continue;
            }
            if (line.startsWith("❖")) {
                Section section = new Section(withoutColon(line.substring(1).trim()));
                text.sections.add(section);
                target = section.lines;
            } else {
                target.add(line(line));
            }
        }
        return text;
    }

    private static Line line(String line) {
        boolean bullet = line.startsWith("•");
        String text = bullet ? line.substring(1).trim() : line;
        if (NUMBER.matcher(text).find()) {
            return new Line(Kind.SUBTITLE, withoutColon(NUMBER.matcher(text).replaceFirst("")));
        }
        if (text.length() <= MAX_SUBTITLE && Character.isLetterOrDigit(text.charAt(text.length() - 1))) {
            return new Line(Kind.SUBTITLE, text);
        }
        return new Line(bullet ? Kind.BULLET : Kind.PARAGRAPH, text);
    }

    private static String withoutColon(String text) {
        return text.endsWith(":") ? text.substring(0, text.length() - 1) : text;
    }
}
