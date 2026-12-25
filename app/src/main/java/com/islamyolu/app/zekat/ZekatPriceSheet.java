package com.islamyolu.app.zekat;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.islamyolu.app.R;

import java.math.BigDecimal;

/** Altın servisi çalışmadığında nisap için gram altın fiyatının elle girilmesi. */
public class ZekatPriceSheet extends ZekatInputSheet {

    static final String TAG = "zekatPrice";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_zekat_price, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        ZekatRepository repository = ZekatRepository.from(requireContext());
        EditText field = view.findViewById(R.id.zekatPriceField);
        TextView nisab = view.findViewById(R.id.zekatPriceNisab);
        TextView error = view.findViewById(R.id.zekatPriceError);
        Runnable update = () -> {
            BigDecimal price = ZekatNumbers.parse(field.getText());
            nisab.setText(price == null || price.signum() == 0 ? "—"
                    : ZekatNumbers.money(ZekatCalculator.nisab(price)));
            error.setVisibility(View.GONE);
        };
        AmountWatcher.attach(field, update);
        update.run();
        view.findViewById(R.id.zekatPriceSave).setOnClickListener(v -> {
            BigDecimal price = ZekatNumbers.parse(field.getText());
            if (price == null || price.signum() == 0) {
                error.setVisibility(View.VISIBLE);
                return;
            }
            repository.setManualGold(price);
            dismiss();
        });
        view.findViewById(R.id.zekatPriceRetry).setOnClickListener(v -> {
            repository.refreshPrices(true);
            dismiss();
        });
    }
}
