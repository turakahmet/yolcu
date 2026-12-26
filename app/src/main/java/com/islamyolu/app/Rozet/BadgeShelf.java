package com.islamyolu.app.Rozet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.islamyolu.app.home.ContestGame;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/** Rozetlerin ekrana göre seçilmesi ve gruplanması (Android'den bağımsız). */
public final class BadgeShelf {

    enum Filter {ALL, EARNED, REMAINING}

    /** Bir yarışmanın süzgeçten geçen rozetleri ve toplam ilerlemesi */
    static final class Section {
        final BadgeGroup group;
        final List<BadgeType> badges = new ArrayList<>();
        int earned;
        int total;

        Section(BadgeGroup group) {
            this.group = group;
        }
    }

    private BadgeShelf() {
    }

    @NonNull
    static List<Section> sections(@NonNull Predicate<BadgeType> earned, @NonNull Filter filter) {
        List<Section> sections = new ArrayList<>();
        for (BadgeGroup group : BadgeGroup.values()) {
            Section section = new Section(group);
            for (BadgeType badge : BadgeType.values()) {
                if (badge.group != group) {
                    continue;
                }
                boolean has = earned.test(badge);
                section.total++;
                section.earned += has ? 1 : 0;
                if (filter == Filter.ALL || has == (filter == Filter.EARNED)) {
                    section.badges.add(badge);
                }
            }
            if (!section.badges.isEmpty()) {
                sections.add(section);
            }
        }
        return sections;
    }

    /**
     * Sıradaki hedef: başlanmış katılım rozetlerinden en çok ilerleyeni; yoksa kazanılmamış ilk rozet.
     *
     * @return bütün rozetler kazanıldıysa null
     */
    @Nullable
    public static BadgeType nearest(@NonNull Predicate<BadgeType> earned, @NonNull ToIntFunction<BadgeGroup> joins) {
        BadgeType first = null;
        BadgeType best = null;
        int bestJoins = 0;
        for (BadgeType badge : BadgeType.values()) {
            if (earned.test(badge)) {
                continue;
            }
            if (first == null) {
                first = badge;
            }
            int count = badge.countsJoins() ? Math.min(joins.applyAsInt(badge.group), ContestGame.BADGE_JOINS) : 0;
            if (count > bestJoins) {
                best = badge;
                bestJoins = count;
            }
        }
        return best != null ? best : first;
    }
}
