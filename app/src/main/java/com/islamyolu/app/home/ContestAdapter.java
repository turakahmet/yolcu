package com.islamyolu.app.home;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.islamyolu.app.R;
import com.islamyolu.app.points.PointsFormat;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;

/** Yarışma menüsü: altın satırı, öne çıkan oyun, bölüm başlıkları ve oyun kartları. */
final class ContestAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int POINTS = 0;
    private static final int HERO = 1;
    private static final int SECTION = 2;
    private static final int GAME = 3;

    private final List<Entry> entries = new ArrayList<>();
    private final ToIntFunction<ContestGame> joins;
    private final Consumer<ContestGame> onClick;
    private int points;

    ContestAdapter(@NonNull ToIntFunction<ContestGame> joins, @NonNull Consumer<ContestGame> onClick) {
        this.joins = joins;
        this.onClick = onClick;
        entries.add(new Entry(POINTS, 0, null, 1));
        entries.add(new Entry(HERO, 0, ContestGame.INFO, 1));
        addSection(R.string.contest_section_words, ContestGame.WORD, ContestGame.MATCHES);
        addSection(R.string.contest_section_topics, ContestGame.KURAN, ContestGame.SIYER,
                ContestGame.PROPHETS, ContestGame.HISTORY);
    }

    private void addSection(@StringRes int title, ContestGame... games) {
        entries.add(new Entry(SECTION, title, null, 1));
        for (ContestGame game : games) {
            entries.add(new Entry(GAME, 0, game, games.length));
        }
    }

    void setPoints(int points) {
        this.points = points;
        notifyItemChanged(0);
    }

    /** Oyundan dönünce katılım sayıları değişmiş olabilir. */
    void refreshJoins() {
        notifyItemRangeChanged(1, entries.size() - 1);
    }

    @NonNull
    GridLayoutManager.SpanSizeLookup spans(int columns) {
        return new GridLayoutManager.SpanSizeLookup() {
            @Override
            public int getSpanSize(int position) {
                Entry entry = entries.get(position);
                return entry.type == GAME ? gameSpan(columns, entry.siblings) : columns;
            }
        };
    }

    /** Bölümün kartları satırı doldurur: geniş pencerede iki kartlık bölümde kart iki sütun kaplar. */
    static int gameSpan(int columns, int siblings) {
        return Math.max(1, columns / siblings);
    }

    @Override
    public int getItemCount() {
        return entries.size();
    }

    @Override
    public int getItemViewType(int position) {
        return entries.get(position).type;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layout = viewType == POINTS ? R.layout.item_contest_points
                : viewType == HERO ? R.layout.item_contest_hero
                : viewType == SECTION ? R.layout.item_contest_section : R.layout.item_contest_game;
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(layout, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder viewHolder, int position) {
        Holder holder = (Holder) viewHolder;
        Entry entry = entries.get(position);
        Context context = holder.itemView.getContext();
        if (entry.type == POINTS) {
            String amount = PointsFormat.format(points);
            holder.title.setText(amount);
            holder.title.setContentDescription(context.getString(R.string.contest_points_description, amount));
        } else if (entry.type == SECTION) {
            holder.title.setText(entry.title);
            ViewCompat.setAccessibilityHeading(holder.title, true);
        } else {
            bindGame(holder, entry.game);
        }
    }

    private void bindGame(Holder holder, ContestGame game) {
        Context context = holder.itemView.getContext();
        Glide.with(holder.image).load(game.image).into(holder.image);
        holder.title.setText(game.title);
        holder.info.setText(game.info);
        int count = joins.applyAsInt(game);
        int left = ContestGame.joinsLeft(count);
        holder.badge.setVisibility(game.badge == null ? View.GONE : View.VISIBLE);
        holder.badge.setText(left == 0 ? context.getString(R.string.contest_badge_earned)
                : context.getResources().getQuantityString(R.plurals.contest_badge_left, left, left));
        if (holder.progress != null) {
            holder.progress.setVisibility(game.badge == null ? View.GONE : View.VISIBLE);
            holder.progress.setMax(ContestGame.BADGE_JOINS);
            holder.progress.setProgressCompat(Math.min(count, ContestGame.BADGE_JOINS), false);
        }
        holder.itemView.setOnClickListener(v -> onClick.accept(game));
    }

    private static final class Entry {
        final int type;
        @StringRes
        final int title;
        final ContestGame game;
        final int siblings;

        Entry(int type, @StringRes int title, ContestGame game, int siblings) {
            this.type = type;
            this.title = title;
            this.game = game;
            this.siblings = siblings;
        }
    }

    private static final class Holder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView info;
        final TextView badge;
        final ImageView image;
        final LinearProgressIndicator progress;

        Holder(@NonNull View view) {
            super(view);
            title = view.findViewById(R.id.contestTitle);
            info = view.findViewById(R.id.contestInfo);
            badge = view.findViewById(R.id.contestBadge);
            image = view.findViewById(R.id.contestImage);
            progress = view.findViewById(R.id.contestProgress);
        }
    }
}
