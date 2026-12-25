package com.islamyolu.app.muze;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.islamyolu.app.R;

import java.util.function.Consumer;

/** Müze listesi: kısa açıklama ve eser kartları. İki sütunda ilk eser tam genişliktedir. */
final class DigitalMuzeAdapter extends RecyclerView.Adapter<DigitalMuzeAdapter.Holder> {

    private static final int INTRO = 0;
    private static final int CARD = 1;
    private static final int HERO = 2;

    private final MuseumExhibit[] exhibits = MuseumExhibit.values();
    private final Consumer<MuseumExhibit> onClick;
    private int columns = 2;

    DigitalMuzeAdapter(@NonNull Consumer<MuseumExhibit> onClick) {
        this.onClick = onClick;
    }

    void setColumns(int columns) {
        this.columns = columns;
        notifyItemChanged(1);
    }

    @NonNull
    GridLayoutManager.SpanSizeLookup spans() {
        return new GridLayoutManager.SpanSizeLookup() {
            @Override
            public int getSpanSize(int position) {
                return getItemViewType(position) == CARD ? 1 : columns;
            }
        };
    }

    @Override
    public int getItemCount() {
        return exhibits.length + 1;
    }

    @Override
    public int getItemViewType(int position) {
        return position == 0 ? INTRO : position == 1 && columns <= 2 ? HERO : CARD;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layout = viewType == INTRO ? R.layout.item_museum_intro
                : viewType == HERO ? R.layout.item_museum_hero : R.layout.item_museum_card;
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(layout, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        if (position == 0) {
            return;
        }
        MuseumExhibit exhibit = exhibits[position - 1];
        holder.title.setText(exhibit.title);
        holder.count.setText(holder.itemView.getResources().getQuantityString(
                R.plurals.museum_images, exhibit.images.length, exhibit.images.length));
        Glide.with(holder.image).load(exhibit.images[0]).centerCrop().into(holder.image);
        holder.itemView.setOnClickListener(v -> onClick.accept(exhibit));
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final ImageView image;
        final TextView title;
        final TextView count;

        Holder(@NonNull View view) {
            super(view);
            image = view.findViewById(R.id.museumCardImage);
            title = view.findViewById(R.id.museumCardTitle);
            count = view.findViewById(R.id.museumCardCount);
        }
    }
}
