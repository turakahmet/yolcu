package com.islamyolu.app.ui;

import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.function.IntUnaryOperator;

/** Izgara sütun sayısını listenin gerçek genişliğine göre ayarlar (tablet, bölünmüş ekran, katlama). */
public final class GridColumns {

    private GridColumns() {
    }

    public interface OnColumns {
        void onColumns(int columns);
    }

    public static void follow(@NonNull RecyclerView list, @NonNull GridLayoutManager manager,
                       @NonNull IntUnaryOperator columnsForWidthDp, @NonNull OnColumns onChange) {
        list.addOnLayoutChangeListener((View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) -> {
            int widthDp = Math.round((r - l) / v.getResources().getDisplayMetrics().density);
            int columns = columnsForWidthDp.applyAsInt(widthDp);
            if (widthDp > 0 && columns != manager.getSpanCount()) {
                v.post(() -> {
                    manager.setSpanCount(columns);
                    onChange.onColumns(columns);
                });
            }
        });
    }
}
