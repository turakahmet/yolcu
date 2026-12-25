package com.islamyolu.app.muze;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.LayoutRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.Target;
import com.islamyolu.app.R;

import java.util.function.IntConsumer;

/** Eserin kaydırılan görselleri; eser sayfasında ve tam ekranda kullanılır. */
final class MuseumImageAdapter extends RecyclerView.Adapter<MuseumImageAdapter.Holder> {

    private final MuseumExhibit exhibit;
    @LayoutRes
    private final int layout;
    @Nullable
    private final IntConsumer onClick;

    /** @param onClick tam ekranda null: dokunma, yakınlaştırmaya bırakılır */
    MuseumImageAdapter(@NonNull MuseumExhibit exhibit, @LayoutRes int layout, @Nullable IntConsumer onClick) {
        this.exhibit = exhibit;
        this.layout = layout;
        this.onClick = onClick;
    }

    @Override
    public int getItemCount() {
        return exhibit.images.length;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(layout, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        ImageView image = holder.image;
        image.setContentDescription(image.getContext().getString(R.string.museum_image_description,
                image.getContext().getString(exhibit.title), position + 1, exhibit.images.length));
        if (onClick != null) {
            Glide.with(image).load(exhibit.images[position]).into(image);
            image.setOnClickListener(v -> onClick.accept(position));
        } else {
            // Yakınlaştırınca bulanıklaşmasın diye görsel küçültülmez
            Glide.with(image).load(exhibit.images[position]).override(Target.SIZE_ORIGINAL).into(image);
        }
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final ImageView image;

        Holder(@NonNull View view) {
            super(view);
            image = view.findViewById(R.id.museumImage);
        }
    }
}
