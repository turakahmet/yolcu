package com.islamyolu.app.ibadet;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.islamyolu.app.ui.GridColumns;
import com.islamyolu.app.Entity.Ibadet;
import com.islamyolu.app.R;
import com.islamyolu.app.ibadet.content.KirkHadis;
import com.islamyolu.app.sound.AppSound;
import com.islamyolu.app.sound.SoundManager;
import com.islamyolu.app.theme.SystemBars;

import java.util.List;

/** 40 Hadis listesi; hadis {@link IbadetTopicActivity}'de açılır. */
public class KirkHadisActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SystemBars.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ibadet_reading);
        findViewById(R.id.readingSmaller).setVisibility(View.GONE);
        findViewById(R.id.readingLarger).setVisibility(View.GONE);

        RecyclerView list = findViewById(R.id.readingList);
        int side = getResources().getDimensionPixelSize(R.dimen.ibadet_gap);
        list.setPadding(side, side, side, side);
        GridLayoutManager manager = new GridLayoutManager(this, 1);
        list.setLayoutManager(manager);
        list.setAdapter(new HadithAdapter(KirkHadis.list(this)));
        GridColumns.follow(list, manager, width -> width >= 960 ? 3 : width >= 600 ? 2 : 1, columns -> {
        });

        IbadetTopBar topBar = new IbadetTopBar(this);
        topBar.setTitle(getString(R.string.ibadet_hero_title));
        topBar.setOverPhoto(false);
    }

    private final class HadithAdapter extends RecyclerView.Adapter<HadithHolder> {

        private final List<Ibadet> hadiths;

        HadithAdapter(List<Ibadet> hadiths) {
            this.hadiths = hadiths;
        }

        @NonNull
        @Override
        public HadithHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new HadithHolder(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_ibadet_hadith, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull HadithHolder holder, int position) {
            Ibadet hadith = hadiths.get(position);
            holder.number.setText(getString(R.string.ibadet_hadith_number, position + 1));
            holder.title.setText(hadith.getBaslik());
            Glide.with(holder.image).load(hadith.getResimKaynak()).into(holder.image);
            holder.itemView.setOnClickListener(v -> {
                SoundManager.from(v.getContext()).play(AppSound.COMMON_BUTTON);
                startActivity(IbadetTopicActivity.hadithIntent(v.getContext(), position));
            });
        }

        @Override
        public int getItemCount() {
            return hadiths.size();
        }
    }

    private static final class HadithHolder extends RecyclerView.ViewHolder {
        final ImageView image;
        final TextView number;
        final TextView title;

        HadithHolder(@NonNull View view) {
            super(view);
            image = view.findViewById(R.id.hadithImage);
            number = view.findViewById(R.id.hadithNumber);
            title = view.findViewById(R.id.hadithTitle);
        }
    }
}
