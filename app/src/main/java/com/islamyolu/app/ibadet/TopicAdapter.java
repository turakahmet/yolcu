package com.islamyolu.app.ibadet;

import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.shape.MaterialShapeDrawable;
import com.google.android.material.shape.ShapeAppearanceModel;
import com.islamyolu.app.R;
import com.islamyolu.app.ibadet.content.IbadetContent;
import com.islamyolu.app.ibadet.content.TopicRow;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Konu sayfasının satırları ({@link TopicRow}). Yazı boyutu kullanıcının seçtiği yüzdeyle ölçeklenir. */
final class TopicAdapter extends RecyclerView.Adapter<TopicAdapter.Holder> {

    interface Listener {
        void onSectionClick(int rowPosition);

        void onShareClick(@NonNull IbadetContent.Block block);

        void onSourceClick();
    }

    private final Listener listener;
    private List<TopicRow> rows = Collections.emptyList();
    private IbadetContent.Topic topic;
    private int imageRes;
    private String arabicSource;
    private float scale = 1f;
    private int headerTopInset;

    TopicAdapter(@NonNull Listener listener) {
        this.listener = listener;
    }

    /** @param imageRes 40 Hadis görseli (uygulama kaynağı); diğer konularda 0 */
    void setTopic(@NonNull IbadetContent.Topic topic, int imageRes, boolean withHeader, String arabicSource) {
        this.topic = topic;
        this.imageRes = imageRes;
        this.arabicSource = arabicSource;
        this.rows = TopicRow.of(topic, withHeader);
        notifyDataSetChanged();
    }

    void setTextPercent(int percent) {
        scale = percent / 100f;
        notifyDataSetChanged();
    }

    /** Fotoğraftaki başlık, sabit üst çubuğun altında başlasın. */
    void setHeaderTopInset(int inset) {
        if (headerTopInset != inset) {
            headerTopInset = inset;
            if (!rows.isEmpty() && rows.get(0).kind == TopicRow.Kind.HEADER) {
                notifyItemChanged(0);
            }
        }
    }

    boolean isHeader(int position) {
        return position >= 0 && position < rows.size() && rows.get(position).kind == TopicRow.Kind.HEADER;
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    @Override
    public int getItemViewType(int position) {
        return rows.get(position).kind.ordinal();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        TopicRow.Kind kind = TopicRow.Kind.values()[viewType];
        Holder holder = new Holder(LayoutInflater.from(parent.getContext()).inflate(layout(kind), parent, false));
        if (kind == TopicRow.Kind.TITLE || kind == TopicRow.Kind.HEADING) {
            ViewCompat.setAccessibilityHeading(holder.itemView, true);
        } else if (kind == TopicRow.Kind.HEADER) {
            roundBottom(holder.itemView);
        }
        return holder;
    }

    /** Fotoğrafın alt köşeleri uygulama başlığı gibi yuvarlak. */
    private static void roundBottom(View view) {
        int radius = view.getResources().getDimensionPixelSize(R.dimen.app_header_corner_radius);
        view.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View v, Outline outline) {
                // Üst köşeler görünümün dışında kalır, yalnızca alt köşeler yuvarlanır
                outline.setRoundRect(0, -radius, v.getWidth(), v.getHeight(), radius);
            }
        });
        view.setClipToOutline(true);
    }

    private static int layout(TopicRow.Kind kind) {
        switch (kind) {
            case HEADER:
                return R.layout.item_ibadet_header;
            case CHIPS:
                return R.layout.item_ibadet_chips;
            case ITEM:
                return R.layout.item_ibadet_item;
            case QUOTE:
                return R.layout.item_ibadet_quote;
            case ARABIC:
                return R.layout.item_ibadet_arabic;
            case SOURCE:
                return R.layout.item_ibadet_source;
            default:
                return R.layout.item_ibadet_text;
        }
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        TopicRow row = rows.get(position);
        if (row.inCard()) {
            styleCard(holder.itemView, row);
        }
        switch (row.kind) {
            case HEADER:
                bindHeader(holder);
                break;
            case CHIPS:
                bindChips((ChipGroup) holder.itemView);
                break;
            case TITLE:
                bindText(holder, row.title, 18, true, R.color.color_text_primary);
                break;
            case HEADING:
                bindText(holder, row.block.text, 16, true, R.color.color_icon);
                break;
            case TEXT:
                bindText(holder, row.block.text, 16, false, R.color.color_text_primary);
                break;
            case ITEM:
                bindItem(holder, row);
                break;
            case QUOTE:
                bindQuote(holder, row.block);
                break;
            case ARABIC:
                bindArabic(holder, row);
                break;
            case SOURCE:
                TextView source = holder.text(R.id.sourceText);
                source.setText(arabicSource);
                source.setOnClickListener(v -> listener.onSourceClick());
                break;
        }
    }

    private void bindHeader(Holder holder) {
        ImageView image = holder.itemView.findViewById(R.id.headerImage);
        if (imageRes != 0) {
            Glide.with(image).load(imageRes).into(image);
        } else {
            IbadetImages.load(image, topic.image);
        }
        View texts = holder.itemView.findViewById(R.id.headerTexts);
        texts.setPadding(texts.getPaddingLeft(), headerTopInset, texts.getPaddingRight(), texts.getPaddingBottom());
        TextView title = holder.text(R.id.headerTitle);
        title.setText(topic.title);
        ViewCompat.setAccessibilityHeading(title, true);
        setOrHide(holder.text(R.id.headerSubtitle), topic.subtitle);
    }

    private void bindChips(ChipGroup group) {
        group.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(group.getContext());
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).kind != TopicRow.Kind.TITLE) {
                continue;
            }
            int target = i;
            Chip chip = (Chip) inflater.inflate(R.layout.item_ibadet_chip, group, false);
            chip.setText(rows.get(i).title);
            chip.setOnClickListener(v -> listener.onSectionClick(target));
            group.addView(chip);
        }
    }

    private void bindText(Holder holder, String text, int sp, boolean bold, @ColorRes int color) {
        TextView view = holder.text(R.id.rowText);
        ArabicText.setMixed(view, text);
        size(view, sp);
        view.setTypeface(null, bold ? Typeface.BOLD : Typeface.NORMAL);
        view.setTextColor(ContextCompat.getColor(view.getContext(), color));
    }

    private void bindItem(Holder holder, TopicRow row) {
        holder.itemView.findViewById(R.id.itemDivider)
                .setVisibility(row.cardStart ? View.INVISIBLE : View.VISIBLE);
        TextView number = holder.text(R.id.itemNumber);
        number.setText(String.valueOf(row.number));
        size(number, 13);
        TextView title = holder.text(R.id.itemTitle);
        setOrHide(title, row.block.title);
        size(title, 16);
        TextView text = holder.text(R.id.itemText);
        setOrHide(text, row.block.text);
        size(text, 15);
    }

    private void bindQuote(Holder holder, IbadetContent.Block block) {
        boolean ayah = IbadetContent.Block.AYET.equals(block.type);
        MaterialCardView card = (MaterialCardView) holder.itemView;
        card.setCardBackgroundColor(ContextCompat.getColor(card.getContext(),
                ayah ? R.color.color_surface_variant : R.color.color_hadith_end));
        card.findViewById(R.id.quoteBar).setBackgroundColor(ContextCompat.getColor(card.getContext(),
                ayah ? R.color.color_secondary : R.color.color_highlight));
        TextView ref = holder.text(R.id.quoteRef);
        ref.setText(card.getContext().getString(
                ayah ? R.string.ibadet_ayah_label : R.string.ibadet_hadith_label, block.ref));
        ref.setTextColor(ContextCompat.getColor(card.getContext(),
                ayah ? R.color.color_icon : R.color.color_hadith_title));
        size(ref, 13);
        TextView arabic = holder.text(R.id.quoteArabic);
        ArabicText.setArabic(arabic, block.ar);
        arabic.setVisibility(block.ar == null ? View.GONE : View.VISIBLE);
        size(arabic, 26);
        TextView text = holder.text(R.id.quoteText);
        ArabicText.setMixed(text, block.text);
        size(text, 16);
    }

    private void bindArabic(Holder holder, TopicRow row) {
        IbadetContent.Block block = row.block;
        TextView number = holder.text(R.id.arabicNumber);
        number.setText(String.valueOf(row.number));
        number.setVisibility(row.number == 0 ? View.GONE : View.VISIBLE);
        TextView title = holder.text(R.id.arabicTitle);
        title.setText(block.title);
        TextView share = holder.text(R.id.arabicShare);
        share.setContentDescription(share.getContext().getString(R.string.ibadet_share_item_cd, block.title));
        share.setOnClickListener(v -> listener.onShareClick(block));
        TextView arabic = holder.text(R.id.arabicText);
        ArabicText.setArabic(arabic, block.ar);
        size(arabic, 28);
        TextView reading = holder.text(R.id.arabicReading);
        reading.setText(block.read);
        size(reading, 15);
        TextView meaning = holder.text(R.id.arabicMeaning);
        ArabicText.setMixed(meaning, block.text);
        size(meaning, 15);
    }

    /** Ardışık satırlar tek kart gibi görünür: köşeler yalnızca ilk ve son satırda yuvarlaktır. */
    private static void styleCard(View view, TopicRow row) {
        Resources res = view.getResources();
        float radius = res.getDimension(R.dimen.ibadet_card_radius);
        float top = row.cardStart ? radius : 0;
        float bottom = row.cardEnd ? radius : 0;
        MaterialShapeDrawable background = new MaterialShapeDrawable(ShapeAppearanceModel.builder()
                .setTopLeftCornerSize(top).setTopRightCornerSize(top)
                .setBottomLeftCornerSize(bottom).setBottomRightCornerSize(bottom).build());
        background.setFillColor(ColorStateList.valueOf(
                ContextCompat.getColor(view.getContext(), R.color.color_surface)));
        view.setBackground(background);
        ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) view.getLayoutParams();
        params.topMargin = row.cardStart ? res.getDimensionPixelSize(R.dimen.ibadet_gap) : 0;
        view.setLayoutParams(params);
    }

    private static void setOrHide(TextView view, String text) {
        ArabicText.setMixed(view, text);
        view.setVisibility(text == null || text.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void size(TextView view, int sp) {
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp * scale);
    }

    static final class Holder extends RecyclerView.ViewHolder {

        private final Map<Integer, TextView> texts = new HashMap<>();

        Holder(@NonNull View view) {
            super(view);
        }

        TextView text(int id) {
            TextView view = texts.get(id);
            if (view == null) {
                view = itemView.findViewById(id);
                texts.put(id, view);
            }
            return view;
        }
    }
}
