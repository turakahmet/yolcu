package com.islamyolu.app.zekat;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.text.TextPaint;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.annotation.WorkerThread;

import com.islamyolu.app.R;
import com.islamyolu.app.zekat.db.ZekatItemEntity;
import com.islamyolu.app.zekat.db.ZekatRecord;

import java.io.IOException;
import java.io.OutputStream;

/** Kaydın A4 dökümü. Kalemler sığmazsa yeni sayfaya geçilir. */
final class ZekatPdf {

    private static final int WIDTH = 595;
    private static final int HEIGHT = 842;
    private static final int MARGIN = 44;
    private static final int GREEN = 0xFF2E7D32;
    private static final int DARK = 0xFF26332C;
    private static final int GRAY = 0xFF6B7280;
    private static final int RED = 0xFFB3261E;
    private static final int LINE = 0xFFE5E7EB;

    private final Context context;
    private final ZekatText text;
    private final PdfDocument document = new PdfDocument();
    private final TextPaint paint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private PdfDocument.Page page;
    private Canvas canvas;
    private int pageNumber;
    private float y;

    private ZekatPdf(Context context) {
        this.context = context;
        this.text = new ZekatText(context);
    }

    @WorkerThread
    static void write(@NonNull Context context, @NonNull ZekatRecord record, @NonNull ZekatPrices prices,
                      @NonNull OutputStream out) throws IOException {
        ZekatPdf pdf = new ZekatPdf(context);
        try {
            pdf.draw(record, prices);
            pdf.document.writeTo(out);
        } finally {
            pdf.document.close();
        }
    }

    private void draw(ZekatRecord record, ZekatPrices prices) {
        ZekatCalculator.Result result = ZekatCalculator.calculate(record, prices);
        newPage();
        style(20, GREEN, true);
        left(context.getString(R.string.zekat_share_title), WIDTH - 2 * MARGIN);
        y += 22;
        style(14, DARK, true);
        left(record.info.name, WIDTH - 2 * MARGIN);
        y += 17;
        style(10, GRAY, false);
        left(text.dateTime(System.currentTimeMillis()), WIDTH - 2 * MARGIN);
        y += 26;

        section(record, prices, false, R.string.zekat_assets);
        section(record, prices, true, R.string.zekat_debts);

        space(150);
        y += 6;
        total(context.getString(R.string.zekat_net), ZekatNumbers.money(result.net), 12, DARK);
        if (result.nisab != null) {
            total(context.getString(R.string.zekat_nisab), ZekatNumbers.money(result.nisab), 12, DARK);
        }
        total(context.getString(R.string.zekat_due_with_rate, text.rate(record.info.solarYear)),
                ZekatNumbers.money(result.zekat), 16, GREEN);
        if (result.cropDue.signum() > 0) {
            total(context.getString(R.string.zekat_crop_due), ZekatNumbers.money(result.cropDue), 16, GREEN);
        }
        style(10, GRAY, false);
        left(text.nisabStatus(result), WIDTH - 2 * MARGIN);
        y += 15;
        if (result.missing > 0) {
            left(context.getResources().getQuantityString(R.plurals.zekat_missing_prices,
                    result.missing, result.missing), WIDTH - 2 * MARGIN);
            y += 15;
        }
        if (prices.goldUpdatedAt > 0) {
            left(context.getString(R.string.zekat_prices_from, text.dateTime(prices.goldUpdatedAt)), WIDTH - 2 * MARGIN);
            y += 15;
        }
        left(context.getString(R.string.zekat_disclaimer_short), WIDTH - 2 * MARGIN);
        document.finishPage(page);
    }

    private void section(ZekatRecord record, ZekatPrices prices, boolean debt, int title) {
        boolean first = true;
        for (ZekatItemEntity item : record.items) {
            if (item.debt != debt) {
                continue;
            }
            space(first ? 60 : 36);
            if (first) {
                style(13, DARK, true);
                left(context.getString(title), WIDTH - 2 * MARGIN);
                y += 20;
                first = false;
            }
            String value = text.value(item, prices);
            style(12, debt ? RED : DARK, true);
            float valueWidth = right(value);
            style(12, DARK, false);
            left(text.itemTitle(item), WIDTH - 2 * MARGIN - valueWidth - 12);
            String detail = text.itemDetail(item, prices);
            if (!detail.isEmpty()) {
                y += 13;
                style(9.5f, GRAY, false);
                left(detail, WIDTH - 2 * MARGIN - valueWidth - 12);
            }
            y += 8;
            paint.setColor(LINE);
            canvas.drawLine(MARGIN, y, WIDTH - MARGIN, y, paint);
            y += 16;
        }
        if (!first) {
            y += 8;
        }
    }

    private void total(String label, String value, float size, int color) {
        style(size, color, true);
        float width = right(value);
        left(label, WIDTH - 2 * MARGIN - width - 12);
        y += size + 9;
    }

    private void style(float size, int color, boolean bold) {
        paint.setTextSize(size);
        paint.setColor(color);
        paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, bold ? Typeface.BOLD : Typeface.NORMAL));
    }

    private void left(String value, float width) {
        canvas.drawText(TextUtils.ellipsize(value, paint, width, TextUtils.TruncateAt.END).toString(), MARGIN, y, paint);
    }

    private float right(String value) {
        float width = paint.measureText(value);
        canvas.drawText(value, WIDTH - MARGIN - width, y, paint);
        return width;
    }

    private void space(float needed) {
        if (y + needed > HEIGHT - MARGIN) {
            document.finishPage(page);
            newPage();
        }
    }

    private void newPage() {
        page = document.startPage(new PdfDocument.PageInfo.Builder(WIDTH, HEIGHT, ++pageNumber).create());
        canvas = page.getCanvas();
        y = MARGIN + 16;
    }
}
