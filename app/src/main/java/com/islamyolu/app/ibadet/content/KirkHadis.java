package com.islamyolu.app.ibadet.content;

import android.content.Context;

import androidx.annotation.NonNull;

import com.islamyolu.app.Entity.Ibadet;
import com.islamyolu.app.R;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** 40 Hadis'i konu sayfasının gösterebileceği yapıya çevirir. */
public final class KirkHadis {

    private KirkHadis() {
    }

    @NonNull
    public static List<Ibadet> list(@NonNull Context context) {
        return new Ibadet().KirkHadisListesiniAl(context);
    }

    @NonNull
    public static IbadetContent.Topic toTopic(@NonNull Context context, @NonNull Ibadet hadis, int number) {
        IbadetContent.Section text = new IbadetContent.Section(null, Collections.singletonList(
                new IbadetContent.Block(IbadetContent.Block.HADIS, null, hadis.getAciklama1(), hadis.getKaynak())));
        IbadetContent.Section lessons = new IbadetContent.Section(
                context.getString(R.string.hadisidenDersCikaralim), lessons(hadis.getAciklama2()));
        return new IbadetContent.Topic(hadis.getBaslik(),
                context.getString(R.string.ibadet_hadith_number, number), Arrays.asList(text, lessons));
    }

    /** "1. …\n\n2. …" biçimindeki dersleri maddelere ayırır; numarasız metin olduğu gibi kalır. */
    @NonNull
    static List<IbadetContent.Block> lessons(@NonNull String text) {
        List<IbadetContent.Block> blocks = new ArrayList<>();
        for (String line : text.split("\\n+")) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            String body = trimmed.replaceFirst("^\\d+\\s*[.)-]\\s*", "");
            boolean numbered = !body.equals(trimmed);
            blocks.add(new IbadetContent.Block(
                    numbered ? IbadetContent.Block.ITEM : IbadetContent.Block.TEXT, null, body, null));
        }
        return blocks;
    }
}
