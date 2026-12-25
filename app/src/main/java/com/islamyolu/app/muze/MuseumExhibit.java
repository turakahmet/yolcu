package com.islamyolu.app.muze;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.islamyolu.app.R;

/** Müzedeki eserler, listedeki sırasıyla. İlk görsel kapaktır. */
enum MuseumExhibit {
    MUSHAF(R.string.museum_mushaf, R.string.musafserif,
            R.drawable.mushafi_serif_2, R.drawable.mushafi_serif_1, R.drawable.mushafi_serif_3),
    HIRKA(R.string.museum_hirka, R.string.hirkaiiserif, R.drawable.hirkai_serif_1,
            R.drawable.hirkai_serif_2, R.drawable.hirkai_serif_3, R.drawable.hirkai_serif_4),
    SAKAL(R.string.museum_sakal, R.string.sakaliserif, R.drawable.sakali_serif_1,
            R.drawable.sakali_serif, R.drawable.sakali_serif_2, R.drawable.sakali_serif_3),
    KISVE(R.string.museum_kisve, R.string.kisveiserif, R.drawable.kisvei_serif_2,
            R.drawable.kisvei_serif_1, R.drawable.kisvei_serif_3, R.drawable.kisvei_serif_4),
    KILIC(R.string.museum_kilic, R.string.kilicveyay,
            R.drawable.kilic_2, R.drawable.kilic_1, R.drawable.kilic_3, R.drawable.kilic_4),
    KADEM(R.string.museum_kadem, R.string.kademiserif,
            R.drawable.kademi_serif_2, R.drawable.kademi_serif_1, R.drawable.kademi_serif_3),
    NAL(R.string.museum_nal, R.string.naliserif, R.drawable.nali_serif_1, R.drawable.nali_serif_2),
    SANCAK(R.string.museum_sancak, R.string.sancakiserif,
            R.drawable.sancaki_serif_1, R.drawable.sancaki_serif_2, R.drawable.sancaki_serif_3),
    EV(R.string.museum_ev, R.string.efendimizevi,
            R.drawable.efendimiz_1, R.drawable.efendimiz_2, R.drawable.efendimiz_3, R.drawable.efendimiz_4);

    @StringRes
    final int title;
    @StringRes
    final int text;
    @DrawableRes
    final int[] images;

    MuseumExhibit(@StringRes int title, @StringRes int text, @DrawableRes int... images) {
        this.title = title;
        this.text = text;
        this.images = images;
    }

    @NonNull
    static MuseumExhibit of(@Nullable String name) {
        for (MuseumExhibit exhibit : values()) {
            if (exhibit.name().equals(name)) {
                return exhibit;
            }
        }
        return values()[0];
    }

    /** @param step -1 önceki, +1 sonraki; listenin sonunda başa döner */
    @NonNull
    MuseumExhibit neighbour(int step) {
        MuseumExhibit[] all = values();
        return all[(ordinal() + step + all.length) % all.length];
    }
}
