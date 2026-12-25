package com.islamyolu.app.zekat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.regex.Pattern;

/** Zekât tutarlarının yazımı ve okunması: binlik nokta, ondalık virgül (1.250,50). */
final class ZekatNumbers {

    static final int MAX_INTEGER_DIGITS = 13;
    static final int MAX_DECIMALS = 4;

    /** Saklanan biçim: 1250.5 — üslü ya da aşırı uzun sayı kabul edilmez */
    private static final Pattern STORED =
            Pattern.compile("\\d{1," + MAX_INTEGER_DIGITS + "}(\\.\\d{1," + MAX_DECIMALS + "})?");

    private ZekatNumbers() {
    }

    @Nullable
    static BigDecimal stored(@Nullable String value) {
        return value != null && STORED.matcher(value).matches() ? new BigDecimal(value) : null;
    }

    @NonNull
    static String store(@NonNull BigDecimal value) {
        return value.signum() == 0 ? "0" : value.stripTrailingZeros().toPlainString();
    }

    /** Kullanıcının yazdığı "1.250,50"; boş ya da geçersizse null. */
    @Nullable
    static BigDecimal parse(@NonNull CharSequence input) {
        String plain = input.toString().replace(".", "").replace(',', '.');
        if (plain.endsWith(".")) {
            plain = plain.substring(0, plain.length() - 1);
        }
        return stored(plain);
    }

    @NonNull
    static String money(@NonNull BigDecimal value) {
        return format("#,##0.00", value) + " ₺";
    }

    /** Miktar ya da birim fiyat: gereksiz sıfırlar yazılmaz. */
    @NonNull
    static String plain(@NonNull BigDecimal value) {
        return format("#,##0.####", value);
    }

    private static String format(String pattern, BigDecimal value) {
        DecimalFormatSymbols symbols = DecimalFormatSymbols.getInstance(Locale.ROOT);
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');
        return new DecimalFormat(pattern, symbols).format(value);
    }

    /** Yazılırken binlik noktaları yerleştirir; fazla basamakları atar. */
    @NonNull
    static String regroup(@NonNull String input) {
        StringBuilder integer = new StringBuilder();
        StringBuilder decimals = null;
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c == ',') {
                if (decimals == null) {
                    decimals = new StringBuilder();
                }
            } else if (c >= '0' && c <= '9') {
                if (decimals == null) {
                    if (integer.length() < MAX_INTEGER_DIGITS) {
                        integer.append(c);
                    }
                } else if (decimals.length() < MAX_DECIMALS) {
                    decimals.append(c);
                }
            }
        }
        while (integer.length() > 1 && integer.charAt(0) == '0') {
            integer.deleteCharAt(0);
        }
        if (integer.length() == 0 && decimals != null) {
            integer.append('0');
        }
        for (int i = integer.length() - 3; i > 0; i -= 3) {
            integer.insert(i, '.');
        }
        return decimals == null ? integer.toString() : integer + "," + decimals;
    }
}
