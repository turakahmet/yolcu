package com.islamyolu.app.zekat;

import androidx.annotation.NonNull;
import androidx.annotation.WorkerThread;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.islamyolu.app.Utils.ContentFiles;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/** Altınkaynak'ın herkese açık altın ve döviz alış fiyatları. Kullanıcı verisi gönderilmez. */
final class ZekatPriceService {

    private static final String GOLD_URL = "https://static.altinkaynak.com/public/Gold";
    private static final String CURRENCY_URL = "https://static.altinkaynak.com/public/Currency";
    private static final int TIMEOUT_MS = 10_000;

    /** @throws IOException servis yanıt vermediğinde ya da gram altın fiyatı gelmediğinde */
    @WorkerThread
    @NonNull
    Map<ZekatUnit, BigDecimal> fetch() throws IOException {
        Map<String, BigDecimal> codes = parse(download(GOLD_URL));
        codes.putAll(parse(download(CURRENCY_URL)));
        Map<ZekatUnit, BigDecimal> prices = toUnits(codes);
        if (!prices.containsKey(ZekatUnit.NISAB)) {
            throw new IOException("Gram altın fiyatı gelmedi");
        }
        return prices;
    }

    private static String download(String address) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        connection.setConnectTimeout(TIMEOUT_MS);
        connection.setReadTimeout(TIMEOUT_MS);
        try {
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                throw new IOException("HTTP " + connection.getResponseCode());
            }
            try (InputStream in = connection.getInputStream()) {
                return ContentFiles.read(in);
            }
        } finally {
            connection.disconnect();
        }
    }

    /** Servis kodu → alış fiyatı. Fiyatı okunamayan satır atlanır. */
    @NonNull
    static Map<String, BigDecimal> parse(@NonNull String json) throws IOException {
        Map<String, BigDecimal> prices = new HashMap<>();
        try {
            JsonArray rows = JsonParser.parseString(json).getAsJsonArray();
            for (JsonElement row : rows) {
                JsonObject item = row.getAsJsonObject();
                if (!item.has("Kod") || !item.has("Alis") || item.get("Kod").isJsonNull()
                        || item.get("Alis").isJsonNull()) {
                    continue;
                }
                BigDecimal price = ZekatNumbers.parse(item.get("Alis").getAsString().trim());
                if (price != null && price.signum() > 0) {
                    prices.put(item.get("Kod").getAsString(), price);
                }
            }
        } catch (JsonParseException | IllegalStateException | UnsupportedOperationException e) {
            throw new IOException("Fiyat listesi okunamadı", e);
        }
        return prices;
    }

    @NonNull
    static Map<ZekatUnit, BigDecimal> toUnits(@NonNull Map<String, BigDecimal> codes) {
        Map<ZekatUnit, BigDecimal> prices = new EnumMap<>(ZekatUnit.class);
        for (ZekatUnit unit : ZekatUnit.values()) {
            for (String code : unit.serviceCodes) {
                BigDecimal price = codes.get(code);
                if (price != null) {
                    prices.put(unit, price);
                    break;
                }
            }
        }
        return prices;
    }
}
