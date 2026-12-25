package com.islamyolu.app.ibadet;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.islamyolu.app.R;
import com.islamyolu.app.ibadet.content.IbadetContent;

import java.util.ArrayList;
import java.util.List;

/** İbadet ana listesi: 40 Hadis kartı, grup başlıkları ve konu kartları. */
final class IbadetHomeAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    interface Listener {
        void onHadithsClick();

        void onTopicClick(@NonNull IbadetContent.Topic topic);
    }

    private static final int HERO = 0;
    private static final int GROUP = 1;
    private static final int TOPIC = 2;

    private final Listener listener;
    private final List<Entry> entries = new ArrayList<>();

    IbadetHomeAdapter(@NonNull Listener listener) {
        this.listener = listener;
    }

    void setContent(@NonNull IbadetContent content) {
        entries.clear();
        entries.add(new Entry(HERO));
        for (IbadetContent.Group group : content.getGroups()) {
            List<IbadetContent.Topic> topics = new ArrayList<>();
            for (String id : group.topics) {
                IbadetContent.Topic topic = content.findTopic(id);
                if (topic != null) {
                    topics.add(topic);
                }
            }
            if (topics.isEmpty()) {
                continue;
            }
            Entry header = new Entry(GROUP);
            header.title = group.title;
            header.count = topics.size();
            entries.add(header);
            for (int i = 0; i < topics.size(); i++) {
                Entry entry = new Entry(TOPIC);
                entry.topic = topics.get(i);
                entry.index = i;
                entry.count = topics.size();
                entries.add(entry);
            }
        }
        notifyDataSetChanged();
    }

    /** Satır genişlikleri: iki sütunda ilk konu tam genişlik; son konu satırın boşluğunu doldurur. */
    @NonNull
    GridLayoutManager.SpanSizeLookup spans(int columns) {
        GridLayoutManager.SpanSizeLookup lookup = new GridLayoutManager.SpanSizeLookup() {
            @Override
            public int getSpanSize(int position) {
                Entry entry = entries.get(position);
                return entry.type == TOPIC ? topicSpan(entry.index, entry.count, columns) : columns;
            }
        };
        lookup.setSpanIndexCacheEnabled(true);
        return lookup;
    }

    static int topicSpan(int index, int count, int columns) {
        boolean wideFirst = columns == 2 && count > 2;
        if (wideFirst && index == 0) {
            return columns;
        }
        int offset = wideFirst ? index - 1 : index;
        boolean last = index == count - 1;
        return last ? columns - offset % columns : 1;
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
        int layout = viewType == HERO ? R.layout.item_ibadet_hero
                : viewType == GROUP ? R.layout.item_ibadet_group : R.layout.item_ibadet_topic;
        View view = LayoutInflater.from(parent.getContext()).inflate(layout, parent, false);
        return viewType == GROUP ? new GroupHolder(view) : new CardHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Entry entry = entries.get(position);
        if (entry.type == GROUP) {
            GroupHolder group = (GroupHolder) holder;
            group.title.setText(entry.title);
            group.count.setText(holder.itemView.getResources()
                    .getQuantityString(R.plurals.ibadet_topic_count, entry.count, entry.count));
            return;
        }
        CardHolder card = (CardHolder) holder;
        if (entry.type == HERO) {
            IbadetImages.load(card.image, IbadetImages.HERO);
            card.itemView.setOnClickListener(v -> listener.onHadithsClick());
        } else {
            IbadetImages.load(card.image, entry.topic.image);
            card.title.setText(entry.topic.title);
            card.itemView.setOnClickListener(v -> listener.onTopicClick(entry.topic));
        }
    }

    private static final class Entry {
        final int type;
        String title;
        IbadetContent.Topic topic;
        int index;
        int count;

        Entry(int type) {
            this.type = type;
        }
    }

    private static final class GroupHolder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView count;

        GroupHolder(@NonNull View view) {
            super(view);
            title = view.findViewById(R.id.groupTitle);
            count = view.findViewById(R.id.groupCount);
            ViewCompat.setAccessibilityHeading(title, true);
        }
    }

    private static final class CardHolder extends RecyclerView.ViewHolder {
        final ImageView image;
        final TextView title;

        CardHolder(@NonNull View view) {
            super(view);
            image = view.findViewById(R.id.cardImage);
            title = view.findViewById(R.id.topicTitle);
        }
    }
}
