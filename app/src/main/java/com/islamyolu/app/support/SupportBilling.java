package com.islamyolu.app.support;

import android.app.Activity;
import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.android.billingclient.api.BillingClient;
import com.android.billingclient.api.BillingClient.BillingResponseCode;
import com.android.billingclient.api.BillingClientStateListener;
import com.android.billingclient.api.BillingFlowParams;
import com.android.billingclient.api.BillingResult;
import com.android.billingclient.api.ConsumeParams;
import com.android.billingclient.api.PendingPurchasesParams;
import com.android.billingclient.api.ProductDetails;
import com.android.billingclient.api.Purchase;
import com.android.billingclient.api.QueryProductDetailsParams;
import com.android.billingclient.api.QueryPurchasesParams;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Destek ödemeleri (Google Play Billing). Ürünler tüketilebilir: ödeme tamamlanınca tüketilir,
 * böylece hem Google ödemeyi 3 gün sonra iade etmez hem de kullanıcı yeniden destek olabilir.
 * Destek uygulamada bir özellik açmadığı için sunucu doğrulaması gerekmez.
 */
public final class SupportBilling {

    private static final String TAG = "SupportBilling";

    /** Sonuçlar ana iş parçacığı dışında gelebilir. */
    public interface Listener {
        /** Ürün kimliğine göre Play'deki bilgiler; alınamadıysa boş. */
        void onProducts(@NonNull Map<String, ProductDetails> products);

        void onThanks();

        /** Ödeme (ör. onay bekleyen kart) henüz tamamlanmadı. */
        void onPending();

        void onFailed();
    }

    private final BillingClient client;
    @Nullable private final Listener listener;

    public SupportBilling(@NonNull Context context, @Nullable Listener listener) {
        this.listener = listener;
        client = BillingClient.newBuilder(context.getApplicationContext())
                .setListener(this::onPurchasesUpdated)
                .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
                .enableAutoServiceReconnection()
                .build();
    }

    /**
     * Destek ekranı açık değilken tamamlanan ödemeleri (ör. sonradan onaylanan kart) bitirir ve
     * bağlantıyı kapatır. Uygulama açılışında çağrılır.
     */
    public static void finishPurchasesInBackground(@NonNull Context context) {
        SupportBilling billing = new SupportBilling(context, null);
        billing.connect(() -> billing.finishPurchases(billing::close), billing::close);
    }

    /** Bağlanır, yarım kalmış ödemeleri tamamlar ve fiyatları getirir. */
    public void start() {
        connect(() -> {
            finishPurchases(null);
            queryProducts();
        }, () -> deliverProducts(Collections.emptyMap()));
    }

    /** Ekrana dönülünce: ödeme bu arada tamamlanmış olabilir. */
    public void refresh() {
        if (client.isReady()) {
            finishPurchases(null);
        }
    }

    public void close() {
        client.endConnection();
    }

    public void buy(@NonNull Activity activity, @NonNull ProductDetails product) {
        BillingFlowParams.ProductDetailsParams.Builder params =
                BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(product);
        ProductDetails.OneTimePurchaseOfferDetails offer = product.getOneTimePurchaseOfferDetails();
        if (offer != null && offer.getOfferToken() != null) {
            params.setOfferToken(offer.getOfferToken());
        }
        BillingResult result = client.launchBillingFlow(activity, BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(Collections.singletonList(params.build()))
                .build());
        if (result.getResponseCode() != BillingResponseCode.OK) {
            onPurchasesUpdated(result, null);
        }
    }

    private void connect(Runnable onReady, Runnable onUnavailable) {
        client.startConnection(new BillingClientStateListener() {
            @Override
            public void onBillingSetupFinished(@NonNull BillingResult result) {
                if (result.getResponseCode() == BillingResponseCode.OK) {
                    onReady.run();
                } else {
                    Log.i(TAG, "Google Play ödemesi kullanılamıyor: " + result.getResponseCode());
                    onUnavailable.run();
                }
            }

            @Override
            public void onBillingServiceDisconnected() {
                Log.i(TAG, "Google Play bağlantısı koptu; kitaplık yeniden bağlanır");
            }
        });
    }

    private void onPurchasesUpdated(@NonNull BillingResult result, @Nullable List<Purchase> purchases) {
        int code = result.getResponseCode();
        if (code == BillingResponseCode.OK && purchases != null) {
            finish(purchases, null);
        } else if (code == BillingResponseCode.ITEM_ALREADY_OWNED) {
            // Önceki ödeme tüketilmemiş kalmış; tamamlanınca yeniden destek olunabilir
            finishPurchases(null);
        } else if (code != BillingResponseCode.OK && code != BillingResponseCode.USER_CANCELED) {
            Log.w(TAG, "Ödeme tamamlanamadı: " + code + " " + result.getDebugMessage());
            if (listener != null) {
                listener.onFailed();
            }
        }
    }

    private void queryProducts() {
        List<QueryProductDetailsParams.Product> wanted = new ArrayList<>();
        for (SupportProduct product : SupportProduct.values()) {
            wanted.add(QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(product.id)
                    .setProductType(BillingClient.ProductType.INAPP)
                    .build());
        }
        client.queryProductDetailsAsync(
                QueryProductDetailsParams.newBuilder().setProductList(wanted).build(),
                (result, response) -> {
                    Map<String, ProductDetails> found = new HashMap<>();
                    if (result.getResponseCode() == BillingResponseCode.OK) {
                        for (ProductDetails details : response.getProductDetailsList()) {
                            found.put(details.getProductId(), details);
                        }
                    } else {
                        Log.i(TAG, "Fiyatlar alınamadı: " + result.getResponseCode());
                    }
                    deliverProducts(found);
                });
    }

    private void deliverProducts(Map<String, ProductDetails> products) {
        if (listener != null) {
            listener.onProducts(products);
        }
    }

    private void finishPurchases(@Nullable Runnable onDone) {
        client.queryPurchasesAsync(
                QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build(),
                (result, purchases) -> finish(purchases, onDone));
    }

    /** Tamamlanan ödemeleri tüketir; hepsi bitince onDone çalışır. */
    private void finish(List<Purchase> purchases, @Nullable Runnable onDone) {
        List<Purchase> paid = new ArrayList<>();
        for (Purchase purchase : purchases) {
            if (purchase.getPurchaseState() == Purchase.PurchaseState.PURCHASED) {
                paid.add(purchase);
            } else if (purchase.getPurchaseState() == Purchase.PurchaseState.PENDING && listener != null) {
                listener.onPending();
            }
        }
        if (paid.isEmpty()) {
            if (onDone != null) {
                onDone.run();
            }
            return;
        }
        AtomicInteger remaining = new AtomicInteger(paid.size());
        for (Purchase purchase : paid) {
            client.consumeAsync(
                    ConsumeParams.newBuilder().setPurchaseToken(purchase.getPurchaseToken()).build(),
                    (result, token) -> {
                        if (result.getResponseCode() != BillingResponseCode.OK) {
                            // Bir sonraki açılışta yeniden denenir
                            Log.w(TAG, "Ödeme tamamlanamadı (tüketme): " + result.getResponseCode());
                        } else if (listener != null) {
                            listener.onThanks();
                        }
                        if (remaining.decrementAndGet() == 0 && onDone != null) {
                            onDone.run();
                        }
                    });
        }
    }
}
