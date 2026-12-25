package com.islamyolu.app.zekat;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.islamyolu.app.R;
import com.islamyolu.app.zekat.db.ZekatRecord;

import java.util.ArrayList;
import java.util.List;

/** Zekât ana listesi: gizlilik notu, bugünkü nisap ve kayıtlar. */
final class ZekatListAdapter extends RecyclerView.Adapter<ZekatListAdapter.Holder> {

    interface Listener {
        void onRecordClick(long id);

        void onNisabClick();

        void onGuideClick();
    }

    private static final int HEADER = 0;
    private static final int RECORD = 1;
    private static final int EMPTY = 2;

    private final Listener listener;
    private final ZekatText text;
    private final List<ZekatRecord> records = new ArrayList<>();
    private ZekatPrices prices;
    @Nullable
    private ZekatRepository.PriceState state;

    ZekatListAdapter(@NonNull Context context, @NonNull Listener listener) {
        this.listener = listener;
        this.text = new ZekatText(context);
    }

    void show(@NonNull List<ZekatRecord> records, @NonNull ZekatPrices prices,
              @Nullable ZekatRepository.PriceState state) {
        this.records.clear();
        this.records.addAll(records);
        this.prices = prices;
        this.state = state;
        notifyDataSetChanged();
    }

    @Override
    public int getItemCount() {
        return prices == null ? 0 : 1 + Math.max(1, records.size());
    }

    @Override
    public int getItemViewType(int position) {
        return position == 0 ? HEADER : records.isEmpty() ? EMPTY : RECORD;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layout = viewType == HEADER ? R.layout.view_zekat_overview
                : viewType == RECORD ? R.layout.item_zekat_record : R.layout.item_zekat_empty;
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(layout, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        int type = getItemViewType(position);
        if (type == HEADER) {
            bindHeader(holder);
        } else if (type == RECORD) {
            bindRecord(holder, records.get(position - 1));
        }
    }

    private void bindHeader(Holder holder) {
        Context context = holder.itemView.getContext();
        boolean known = prices.nisab() != null;
        holder.text(R.id.zekatNisab).setText(known ? ZekatNumbers.money(prices.nisab()) : "—");
        boolean loading = state == ZekatRepository.PriceState.LOADING;
        holder.text(R.id.zekatNisabDetail).setText(known
                ? context.getString(R.string.zekat_gold_price,
                ZekatNumbers.plain(prices.of(ZekatUnit.NISAB)), text.dateTime(prices.goldUpdatedAt))
                : context.getString(loading ? R.string.zekat_price_loading : R.string.zekat_price_enter));
        boolean stale = System.currentTimeMillis() - prices.goldUpdatedAt > ZekatText.STALE_MS;
        TextView tag = holder.text(R.id.zekatNisabTag);
        tag.setVisibility(known || loading ? View.VISIBLE : View.GONE);
        tag.setText(loading ? R.string.zekat_tag_loading : prices.goldManual ? R.string.zekat_tag_manual
                : stale ? R.string.zekat_tag_stale : R.string.zekat_tag_current);
        good(tag, !loading && !stale && !prices.goldManual);
        holder.itemView.findViewById(R.id.zekatNisabCard).setOnClickListener(v -> listener.onNisabClick());
        holder.itemView.findViewById(R.id.zekatGuide).setOnClickListener(v -> listener.onGuideClick());
        TextView title = holder.text(R.id.zekatRecordsTitle);
        ViewCompat.setAccessibilityHeading(title, true);
        TextView count = holder.text(R.id.zekatRecordsCount);
        count.setVisibility(records.isEmpty() ? View.GONE : View.VISIBLE);
        count.setText(context.getResources().getQuantityString(R.plurals.zekat_records_count,
                records.size(), records.size()));
    }

    private void bindRecord(Holder holder, ZekatRecord record) {
        Context context = holder.itemView.getContext();
        ZekatCalculator.Result result = ZekatCalculator.calculate(record, prices);
        holder.text(R.id.zekatRecordName).setText(record.info.name);
        holder.text(R.id.zekatRecordInfo).setText(record.info.solarYear
                ? context.getString(R.string.zekat_record_info_solar, text.counts(result), text.day(record.info.updatedAt))
                : context.getString(R.string.zekat_record_info, text.counts(result), text.day(record.info.updatedAt)));
        holder.text(R.id.zekatRecordNet).setText(
                context.getString(R.string.zekat_net_value, ZekatNumbers.money(result.net)));
        boolean pay = result.total().signum() > 0;
        TextView tag = holder.text(R.id.zekatRecordTag);
        tag.setVisibility(result.nisab == null || record.items.isEmpty() ? View.GONE : View.VISIBLE);
        tag.setText(pay ? R.string.zekat_tag_due : R.string.zekat_tag_below);
        good(tag, !pay);
        TextView amount = holder.text(R.id.zekatRecordAmount);
        amount.setVisibility(pay ? View.VISIBLE : View.GONE);
        amount.setText(ZekatNumbers.money(result.total()));
        holder.itemView.setOnClickListener(v -> listener.onRecordClick(record.info.id));
    }

    private static void good(TextView tag, boolean good) {
        tag.setBackgroundResource(good ? R.drawable.bg_game_chip : R.drawable.bg_game_chip_gold);
        tag.setTextColor(ContextCompat.getColor(tag.getContext(),
                good ? R.color.color_secondary : R.color.color_game_on_gold));
    }

    static final class Holder extends RecyclerView.ViewHolder {
        Holder(@NonNull View view) {
            super(view);
        }

        TextView text(int id) {
            return itemView.findViewById(id);
        }
    }
}
