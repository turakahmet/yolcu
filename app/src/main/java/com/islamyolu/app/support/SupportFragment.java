package com.islamyolu.app.support;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.android.billingclient.api.ProductDetails;
import com.islamyolu.app.R;
import com.islamyolu.app.databinding.FragmentSupportBinding;
import com.islamyolu.app.databinding.ItemSupportOptionBinding;

import java.util.EnumMap;
import java.util.Map;

/** Sol menüdeki "Destek Ol": üç isteğe bağlı destek seçeneği. */
public class SupportFragment extends Fragment {

    private final Map<SupportProduct, ItemSupportOptionBinding> options = new EnumMap<>(SupportProduct.class);
    private SupportViewModel viewModel;

    public SupportFragment() {
        super(R.layout.fragment_support);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        FragmentSupportBinding binding = FragmentSupportBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(SupportViewModel.class);
        ViewCompat.setAccessibilityHeading(binding.supportTitle, true);

        options.clear();
        LayoutInflater inflater = getLayoutInflater();
        for (SupportProduct product : SupportProduct.values()) {
            ItemSupportOptionBinding option =
                    ItemSupportOptionBinding.inflate(inflater, binding.supportOptions, true);
            option.supportOptionIcon.setImageResource(product.icon);
            option.supportOptionTitle.setText(product.title);
            option.supportOptionText.setText(product.text);
            options.put(product, option);
        }

        viewModel.getProducts().observe(getViewLifecycleOwner(), this::showPrices);
        viewModel.getMessage().observe(getViewLifecycleOwner(), text -> {
            binding.supportStatus.setVisibility(text == 0 ? View.GONE : View.VISIBLE);
            if (text != 0) {
                binding.supportStatus.setText(text);
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        viewModel.refresh();
    }

    @Override
    public void onDestroyView() {
        options.clear();
        super.onDestroyView();
    }

    private void showPrices(Map<String, ProductDetails> products) {
        for (Map.Entry<SupportProduct, ItemSupportOptionBinding> entry : options.entrySet()) {
            ItemSupportOptionBinding option = entry.getValue();
            ProductDetails product = products.get(entry.getKey().id);
            ProductDetails.OneTimePurchaseOfferDetails offer =
                    product == null ? null : product.getOneTimePurchaseOfferDetails();
            option.supportOptionBuy.setEnabled(offer != null);
            if (offer == null) {
                option.supportOptionBuy.setText(R.string.support_price_unknown);
                continue;
            }
            option.supportOptionBuy.setText(offer.getFormattedPrice());
            option.supportOptionBuy.setContentDescription(getString(R.string.support_buy_description,
                    getString(entry.getKey().title), offer.getFormattedPrice()));
            option.supportOptionBuy.setOnClickListener(v -> viewModel.buy(requireActivity(), product));
        }
    }
}
