package com.islamyolu.app.zekat;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.islamyolu.app.R;
import com.islamyolu.app.zekat.db.ZekatItemEntity;
import com.islamyolu.app.zekat.db.ZekatRecord;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** Kaydın içeriği: sonuç, yıl türü, varlıklar ve borçlar. */
final class ZekatRecordAdapter extends RecyclerView.Adapter<ZekatListAdapter.Holder> {

    interface Listener {
        void onItemClick(@NonNull ZekatItemEntity item);

        void onYearClick(boolean solar);
    }

    private static final int RESULT = 0;
    private static final int SECTION = 1;
    private static final int ITEM = 2;
    private static final int EMPTY = 3;

    private final Listener listener;
    private final ZekatText text;
    private final List<Row> rows = new ArrayList<>();
    private ZekatRecord record;
    private ZekatPrices prices;
    private ZekatCalculator.Result result;

    ZekatRecordAdapter(@NonNull Context context, @NonNull Listener listener) {
        this.listener = listener;
        this.text = new ZekatText(context);
    }

    void show(@NonNull ZekatRecord record, @NonNull ZekatPrices prices) {
        this.record = record;
        this.prices = prices;
        result = ZekatCalculator.calculate(record, prices);
        rows.clear();
        rows.add(new Row(RESULT, false, null));
        addSection(false);
        addSection(true);
        if (record.items.isEmpty()) {
            rows.add(new Row(EMPTY, false, null));
        }
        notifyDataSetChanged();
    }

    private void addSection(boolean debt) {
        boolean first = true;
        for (ZekatItemEntity item : record.items) {
            if (item.debt == debt) {
                if (first) {
                    rows.add(new Row(SECTION, debt, null));
                    first = false;
                }
                rows.add(new Row(ITEM, debt, item));
            }
        }
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    @Override
    public int getItemViewType(int position) {
        return rows.get(position).type;
    }

    @NonNull
    @Override
    public ZekatListAdapter.Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layout = viewType == RESULT ? R.layout.view_zekat_result
                : viewType == SECTION ? R.layout.item_zekat_section
                : viewType == ITEM ? R.layout.item_zekat_item : R.layout.item_zekat_record_empty;
        return new ZekatListAdapter.Holder(LayoutInflater.from(parent.getContext()).inflate(layout, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ZekatListAdapter.Holder holder, int position) {
        Row row = rows.get(position);
        Context context = holder.itemView.getContext();
        if (row.type == RESULT) {
            bindResult(holder, context);
        } else if (row.type == SECTION) {
            TextView title = holder.text(R.id.zekatSectionTitle);
            title.setText(row.debt ? R.string.zekat_debts : R.string.zekat_assets);
            ViewCompat.setAccessibilityHeading(title, true);
            TextView total = holder.text(R.id.zekatSectionTotal);
            total.setText(row.debt ? "−" + ZekatNumbers.money(result.debts)
                    : ZekatNumbers.money(result.assets.add(result.crops)));
            total.setTextColor(color(context, row.debt));
        } else if (row.type == ITEM) {
            holder.text(R.id.zekatItemName).setText(text.itemTitle(row.item));
            String detail = text.itemDetail(row.item, prices);
            holder.text(R.id.zekatItemDetail).setVisibility(detail.isEmpty() ? View.GONE : View.VISIBLE);
            holder.text(R.id.zekatItemDetail).setText(detail);
            holder.text(R.id.zekatItemValue).setText(text.value(row.item, prices));
            holder.text(R.id.zekatItemValue).setTextColor(color(context, row.debt));
            holder.itemView.setOnClickListener(v -> listener.onItemClick(row.item));
        }
    }

    private static int color(Context context, boolean debt) {
        return ContextCompat.getColor(context, debt ? R.color.color_error : R.color.color_text_primary);
    }

    private void bindResult(ZekatListAdapter.Holder holder, Context context) {
        boolean crop = result.cropDue.signum() > 0;
        holder.text(R.id.zekatResultLabel).setText(crop ? context.getString(R.string.zekat_due_total)
                : context.getString(R.string.zekat_due_with_rate, text.rate(record.info.solarYear)));
        holder.text(R.id.zekatResultAmount).setText(ZekatNumbers.money(result.total()));
        holder.text(R.id.zekatResultNet).setText(ZekatNumbers.money(result.net));
        holder.text(R.id.zekatResultStatus).setText(text.nisabStatus(result));
        TextView cropText = holder.text(R.id.zekatResultCrop);
        cropText.setVisibility(crop ? View.VISIBLE : View.GONE);
        cropText.setText(context.getString(R.string.zekat_result_split,
                ZekatNumbers.money(result.zekat), ZekatNumbers.money(result.cropDue)));
        ProgressBar bar = holder.itemView.findViewById(R.id.zekatResultBar);
        bar.setProgress(progress());
        TextView missing = holder.text(R.id.zekatResultMissing);
        missing.setVisibility(result.missing > 0 ? View.VISIBLE : View.GONE);
        missing.setText(context.getResources().getQuantityString(R.plurals.zekat_missing_prices,
                result.missing, result.missing));

        ((RadioGroup) holder.itemView.findViewById(R.id.zekatYear))
                .check(record.info.solarYear ? R.id.zekatYearSolar : R.id.zekatYearLunar);
        holder.itemView.findViewById(R.id.zekatYearLunar).setOnClickListener(v -> listener.onYearClick(false));
        holder.itemView.findViewById(R.id.zekatYearSolar).setOnClickListener(v -> listener.onYearClick(true));
    }

    /** Net varlığın nisaba oranı, yüzde. */
    private int progress() {
        if (result.nisab == null || result.nisab.signum() == 0) {
            return 0;
        }
        return result.net.multiply(BigDecimal.valueOf(100)).divide(result.nisab, 0, RoundingMode.DOWN)
                .min(BigDecimal.valueOf(100)).intValue();
    }

    private static final class Row {
        final int type;
        final boolean debt;
        @Nullable
        final ZekatItemEntity item;

        Row(int type, boolean debt, @Nullable ZekatItemEntity item) {
            this.type = type;
            this.debt = debt;
            this.item = item;
        }
    }
}
