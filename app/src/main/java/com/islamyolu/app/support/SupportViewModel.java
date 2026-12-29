package com.islamyolu.app.support;

import android.app.Activity;
import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.android.billingclient.api.ProductDetails;
import com.islamyolu.app.R;

import java.util.Map;

/** Destek Ol ekranının durumu; ekran dönerken ödeme bağlantısı kopmaz. */
public class SupportViewModel extends AndroidViewModel implements SupportBilling.Listener {

    private final MutableLiveData<Map<String, ProductDetails>> products = new MutableLiveData<>();
    private final MutableLiveData<Integer> message = new MutableLiveData<>(0);
    private final SupportBilling billing;

    public SupportViewModel(@NonNull Application application) {
        super(application);
        billing = new SupportBilling(application, this);
        billing.start();
    }

    /** Play'deki ürünler; yüklenirken değer yok, alınamadıysa boş. */
    LiveData<Map<String, ProductDetails>> getProducts() {
        return products;
    }

    /** Ekranda gösterilecek durum metni; yoksa 0. */
    LiveData<Integer> getMessage() {
        return message;
    }

    void refresh() {
        billing.refresh();
    }

    void buy(@NonNull Activity activity, @NonNull ProductDetails product) {
        showMessage(0);
        billing.buy(activity, product);
    }

    @Override
    public void onProducts(@NonNull Map<String, ProductDetails> found) {
        products.postValue(found);
        if (found.isEmpty()) {
            showMessage(R.string.support_unavailable);
        }
    }

    @Override
    public void onThanks() {
        showMessage(R.string.support_thanks);
    }

    @Override
    public void onPending() {
        showMessage(R.string.support_pending);
    }

    @Override
    public void onFailed() {
        showMessage(R.string.support_failed);
    }

    private void showMessage(@StringRes int text) {
        message.postValue(text);
    }

    @Override
    protected void onCleared() {
        billing.close();
    }
}
