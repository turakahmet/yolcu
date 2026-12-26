package com.islamyolu.app.Rozet;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.islamyolu.app.R;
import com.islamyolu.app.Service.BadgeService;
import com.islamyolu.app.home.ContestGame;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Rozetler ekranı: ilerleme kartı, süzgeç ve yarışmalara göre rozetler. */
final class BadgeListAdapter extends RecyclerView.Adapter<BadgeListAdapter.Holder> {

    static final int WIDE_SPAN = 2;

    private static final int HERO = 0;
    private static final int FILTER = 1;
    private static final int SECTION = 2;
    private static final int EMPTY = 3;
    /** Bu kadardan çok rozeti olan grup, geniş ekranda bütün satırı kaplar */
    private static final int HALF_ROW = 3;

    private final BadgeService service;
    private final Consumer<BadgeType> onBadge;
    private final Consumer<BadgeShelf.Filter> onFilter;
    private BadgeShelf.Filter filter;
    private List<BadgeShelf.Section> sections = new ArrayList<>();
    private int span = 1;
    private boolean narrow;

    BadgeListAdapter(@NonNull BadgeService service, @NonNull BadgeShelf.Filter filter,
                     @NonNull Consumer<BadgeType> onBadge, @NonNull Consumer<BadgeShelf.Filter> onFilter) {
        this.service = service;
        this.filter = filter;
        this.onBadge = onBadge;
        this.onFilter = onFilter;
        refresh();
    }

    void refresh() {
        sections = BadgeShelf.sections(service::isEarned, filter);
        notifyDataSetChanged();
    }

    /** @param span 1: telefon, 2: geniş pencere; narrow: üç rozetin yan yana sığmadığı dar pencere */
    void setLayout(int span, boolean narrow) {
        this.span = span;
        this.narrow = narrow;
        notifyDataSetChanged();
    }

    @NonNull
    GridLayoutManager.SpanSizeLookup spans() {
        return new GridLayoutManager.SpanSizeLookup() {
            @Override
            public int getSpanSize(int position) {
                return getItemViewType(position) == SECTION && section(position).total <= HALF_ROW ? 1 : span;
            }
        };
    }

    private BadgeShelf.Section section(int position) {
        return sections.get(position - 2);
    }

    @Override
    public int getItemCount() {
        return 2 + Math.max(1, sections.size());
    }

    @Override
    public int getItemViewType(int position) {
        return position < 2 ? position : sections.isEmpty() ? EMPTY : SECTION;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layout = viewType == HERO ? R.layout.item_badge_hero : viewType == FILTER ? R.layout.item_badge_filter
                : viewType == EMPTY ? R.layout.item_badge_empty : R.layout.item_badge_section;
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(layout, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        switch (getItemViewType(position)) {
            case HERO:
                bindHero(holder.itemView);
                break;
            case FILTER:
                bindFilter((ChipGroup) holder.itemView.findViewById(R.id.badgeFilter));
                break;
            case EMPTY:
                ((TextView) holder.itemView).setText(filter == BadgeShelf.Filter.EARNED
                        ? R.string.badge_empty_earned : R.string.badge_empty_remaining);
                break;
            default:
                bindSection(holder.itemView, section(position));
        }
    }

    private void bindHero(View view) {
        Context context = view.getContext();
        int earned = service.earnedCount();
        int total = BadgeService.total();
        CircularProgressIndicator ring = view.findViewById(R.id.badgeRing);
        ring.setMax(total);
        ring.setProgressCompat(earned, false);
        ((TextView) view.findViewById(R.id.badgeRingCount)).setText(String.valueOf(earned));
        ((TextView) view.findViewById(R.id.badgeRingTotal)).setText(context.getString(R.string.badge_total, total));
        BadgeType next = service.nearest();
        TextView title = view.findViewById(R.id.badgeHeroTitle);
        TextView text = view.findViewById(R.id.badgeHeroText);
        title.setText(next == null ? context.getString(R.string.badge_all_earned)
                : earned == 0 ? context.getString(R.string.badge_none_earned)
                : context.getResources().getQuantityString(R.plurals.badge_earned_count, earned, earned));
        if (next == null) {
            text.setText(R.string.badge_all_earned_text);
        } else {
            int joins = service.joins(next.group);
            String goal = next.countsJoins() && joins > 0
                    ? context.getResources().getQuantityString(R.plurals.badge_joins_left,
                    ContestGame.joinsLeft(joins), ContestGame.joinsLeft(joins))
                    : next.goal(context, false);
            text.setText(context.getString(R.string.badge_next_goal, context.getString(next.shortName), goal));
            view.setOnClickListener(v -> onBadge.accept(next));
        }
        view.setClickable(next != null);
    }

    private void bindFilter(ChipGroup group) {
        group.setOnCheckedStateChangeListener(null);
        group.check(filter == BadgeShelf.Filter.EARNED ? R.id.badgeFilterEarned
                : filter == BadgeShelf.Filter.REMAINING ? R.id.badgeFilterRemaining : R.id.badgeFilterAll);
        group.setOnCheckedStateChangeListener((g, ids) -> {
            int id = g.getCheckedChipId();
            filter = id == R.id.badgeFilterEarned ? BadgeShelf.Filter.EARNED
                    : id == R.id.badgeFilterRemaining ? BadgeShelf.Filter.REMAINING : BadgeShelf.Filter.ALL;
            onFilter.accept(filter);
            // Seçim sırasında liste düzenleniyor olabilir
            g.post(this::refreshSections);
        });
    }

    private void refreshSections() {
        int old = getItemCount() - 2;
        sections = BadgeShelf.sections(service::isEarned, filter);
        notifyItemRangeRemoved(2, old);
        notifyItemRangeInserted(2, getItemCount() - 2);
    }

    private void bindSection(View view, BadgeShelf.Section section) {
        Context context = view.getContext();
        TextView title = view.findViewById(R.id.badgeSectionTitle);
        title.setText(ContestGame.of(section.group).title);
        ViewCompat.setAccessibilityHeading(title, true);
        ((TextView) view.findViewById(R.id.badgeSectionCount)).setText(
                context.getString(R.string.badge_section_count, section.earned, section.total));
        LinearProgressIndicator progress = view.findViewById(R.id.badgeSectionProgress);
        progress.setIndicatorColor(ContextCompat.getColor(context, section.group.start));
        progress.setMax(section.total);
        progress.setProgressCompat(section.earned, false);

        int columns = narrow ? 2 : span == WIDE_SPAN && section.total > HALF_ROW ? 6 : 3;
        LinearLayout rows = view.findViewById(R.id.badgeRows);
        rows.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(context);
        for (int start = 0; start < section.badges.size(); start += columns) {
            LinearLayout row = new LinearLayout(context);
            row.setBaselineAligned(false);
            row.setWeightSum(columns);
            for (int i = start; i < Math.min(start + columns, section.badges.size()); i++) {
                row.addView(tile(inflater, row, section.badges.get(i)));
            }
            rows.addView(row);
        }
    }

    private View tile(LayoutInflater inflater, ViewGroup row, BadgeType badge) {
        Context context = row.getContext();
        boolean earned = service.isEarned(badge);
        View tile = inflater.inflate(R.layout.item_badge, row, false);
        ((ImageView) tile.findViewById(R.id.badgeImage)).setImageDrawable(new BadgeDrawable(context, badge, earned));
        TextView name = tile.findViewById(R.id.badgeName);
        name.setText(badge.shortName);
        name.setTextColor(ColorStateList.valueOf(ContextCompat.getColor(context,
                earned ? R.color.color_text_primary : R.color.color_text_secondary)));
        tile.setContentDescription(context.getString(
                earned ? R.string.badge_tile_earned : R.string.badge_tile_locked, badge.fullName(context)));
        tile.setOnClickListener(v -> onBadge.accept(badge));
        return tile;
    }

    static final class Holder extends RecyclerView.ViewHolder {
        Holder(@NonNull View view) {
            super(view);
        }
    }
}
