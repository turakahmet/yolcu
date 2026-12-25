package com.islamyolu.app.zekat;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.islamyolu.app.R;
import com.islamyolu.app.sound.AppSound;
import com.islamyolu.app.sound.SoundManager;
import com.islamyolu.app.zekat.db.ZekatItemEntity;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Varlık ya da borç ekleme ve değiştirme. */
public class ZekatItemSheet extends ZekatInputSheet {

    interface Host {
        void onItemDeleted(@NonNull ZekatItemEntity item);
    }

    static final String TAG = "zekatItem";
    private static final String ARG_RECORD = "record";
    private static final String ARG_ITEM = "item";
    private static final String ARG_DEBT = "debt";
    private static final String STATE_CATEGORY = "category";
    private static final String STATE_UNIT = "unit";
    private static final String STATE_AUTO_PRICE = "autoPrice";

    private ZekatRepository repository;
    private boolean debt;
    private ZekatCategory category;
    private ZekatUnit unit;
    /** Kutuya kendiliğinden yazılan fiyat; kullanıcı değiştirmediyse yenisiyle güncellenir */
    private String autoPrice = "";
    @Nullable
    private ZekatItemEntity editing;
    @Nullable
    private ZekatPrices prices;
    private boolean filled;

    private EditText quantityField;
    private EditText priceField;
    private EditText noteField;
    private RadioGroup crop;

    /** @param itemId değiştirilecek kalem; yeni kalemde 0 */
    @NonNull
    static ZekatItemSheet newInstance(long recordId, long itemId, boolean debt) {
        Bundle args = new Bundle();
        args.putLong(ARG_RECORD, recordId);
        args.putLong(ARG_ITEM, itemId);
        args.putBoolean(ARG_DEBT, debt);
        ZekatItemSheet sheet = new ZekatItemSheet();
        sheet.setArguments(args);
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_zekat_item, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        repository = ZekatRepository.from(requireContext());
        debt = requireArguments().getBoolean(ARG_DEBT);
        long itemId = requireArguments().getLong(ARG_ITEM);
        quantityField = view.findViewById(R.id.zekatQuantity);
        priceField = view.findViewById(R.id.zekatPrice);
        noteField = view.findViewById(R.id.zekatNote);
        crop = view.findViewById(R.id.zekatCrop);

        ZekatCategory savedCategory = state == null ? null : ZekatCategory.find(state.getString(STATE_CATEGORY));
        ZekatUnit savedUnit = state == null ? null : ZekatUnit.find(state.getString(STATE_UNIT));
        category = savedCategory != null ? savedCategory : ZekatCategory.CASH;
        unit = savedUnit != null ? savedUnit : ZekatUnit.TRY;
        autoPrice = state == null ? "" : state.getString(STATE_AUTO_PRICE, "");
        filled = state != null || itemId == 0;

        ((TextView) view.findViewById(R.id.zekatItemTitle)).setText(itemId == 0
                ? (debt ? R.string.zekat_add_debt : R.string.zekat_add_asset)
                : (debt ? R.string.zekat_edit_debt : R.string.zekat_edit_asset));
        buildCategories(view.findViewById(R.id.zekatCategories));
        AmountWatcher.attach(quantityField, this::updateValue);
        AmountWatcher.attach(priceField, this::updateValue);
        view.findViewById(R.id.zekatUnitRow).setOnClickListener(v -> chooseUnit());
        view.findViewById(R.id.zekatUseCurrent).setOnClickListener(v -> fillPrice(true));
        view.findViewById(R.id.zekatItemSave).setOnClickListener(v -> save());
        View delete = view.findViewById(R.id.zekatItemDelete);
        delete.setVisibility(itemId == 0 ? View.GONE : View.VISIBLE);
        delete.setOnClickListener(v -> delete());
        render();

        repository.observePrices().observe(getViewLifecycleOwner(), value -> {
            prices = value;
            if (filled) {
                fillPrice(false);
            }
            updateValue();
        });
        if (itemId != 0) {
            repository.observeRecord(requireArguments().getLong(ARG_RECORD)).observe(getViewLifecycleOwner(), record -> {
                if (record == null) {
                    return;
                }
                for (ZekatItemEntity item : record.items) {
                    if (item.id == itemId) {
                        editing = item;
                        fillFrom(item);
                    }
                }
            });
        }
    }

    /** Kayıtlı kalem kutulara bir kez yazılır; ekran dönünce kullanıcının yazdığı korunur. */
    private void fillFrom(ZekatItemEntity item) {
        if (filled) {
            return;
        }
        filled = true;
        ZekatCategory itemCategory = ZekatCategory.find(item.category);
        ZekatUnit itemUnit = ZekatUnit.find(item.unit);
        category = itemCategory != null ? itemCategory : category;
        unit = itemUnit != null ? itemUnit : unit;
        quantityField.setText(display(item.quantity));
        noteField.setText(item.note);
        crop.check(item.irrigated ? R.id.zekatCropIrrigated : R.id.zekatCropRain);
        render();
        if (item.manualPrice != null) {
            priceField.setText(display(item.manualPrice));
        } else {
            fillPrice(true);
        }
        updateValue();
    }

    private static String display(String stored) {
        BigDecimal value = ZekatNumbers.stored(stored);
        return value == null ? "" : ZekatNumbers.plain(value);
    }

    private void buildCategories(ChipGroup group) {
        for (ZekatCategory option : ZekatCategory.available(debt)) {
            Chip chip = (Chip) LayoutInflater.from(group.getContext()).inflate(R.layout.item_zekat_chip, group, false);
            chip.setId(View.generateViewId());
            chip.setText(option.nameRes);
            chip.setTag(option);
            chip.setSaveEnabled(false);
            chip.setOnClickListener(v -> {
                if (category != option) {
                    category = option;
                    List<ZekatUnit> units = option.units();
                    if (!units.contains(unit)) {
                        unit = units.get(0);
                    }
                    fillPrice(true);
                }
                render();
                updateValue();
            });
            group.addView(chip);
        }
    }

    private void chooseUnit() {
        List<ZekatUnit> units = category.units();
        CharSequence[] names = new CharSequence[units.size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = getString(units.get(i).nameRes);
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.zekat_unit)
                .setSingleChoiceItems(names, units.indexOf(unit), (dialog, which) -> {
                    dialog.dismiss();
                    if (getView() != null && unit != units.get(which)) {
                        unit = units.get(which);
                        fillPrice(true);
                        render();
                        updateValue();
                    }
                })
                .show();
    }

    /** @param always kullanıcının yazdığı fiyatın yerine de güncel fiyat konur */
    private void fillPrice(boolean always) {
        if (always || priceField.length() == 0 || priceField.getText().toString().equals(autoPrice)) {
            BigDecimal price = prices == null ? null : prices.of(unit);
            autoPrice = price == null ? "" : ZekatNumbers.plain(price);
            priceField.setText(autoPrice);
        }
    }

    private void render() {
        View view = requireView();
        ChipGroup group = view.findViewById(R.id.zekatCategories);
        for (int i = 0; i < group.getChildCount(); i++) {
            Chip chip = (Chip) group.getChildAt(i);
            chip.setChecked(chip.getTag() == category);
        }
        ((TextView) view.findViewById(R.id.zekatHint))
                .setText(debt ? R.string.zekat_hint_debt : category.hintRes);
        show(R.id.zekatUnitRow, category.units().size() > 1);
        ((TextView) view.findViewById(R.id.zekatUnitName)).setText(unit.nameRes);
        ((TextView) view.findViewById(R.id.zekatQuantityLabel)).setText(quantityLabel());
        ((TextView) view.findViewById(R.id.zekatPriceLabel)).setText(priceLabel());
        show(R.id.zekatPriceBox, unit != ZekatUnit.TRY);
        show(R.id.zekatCrop, category == ZekatCategory.CROP);
    }

    @StringRes
    private int quantityLabel() {
        switch (unit.measure) {
            case GRAM:
                return R.string.zekat_label_gram;
            case PIECE:
                return R.string.zekat_label_piece;
            default:
                return unit == ZekatUnit.TRY ? R.string.zekat_label_amount_try : R.string.zekat_label_amount;
        }
    }

    @StringRes
    private int priceLabel() {
        switch (unit.measure) {
            case GRAM:
                return R.string.zekat_label_gram_price;
            case PIECE:
                return R.string.zekat_label_piece_price;
            default:
                return R.string.zekat_label_rate;
        }
    }

    private void show(int id, boolean visible) {
        requireView().findViewById(id).setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    private void updateValue() {
        if (getView() == null) {
            return;
        }
        BigDecimal quantity = ZekatNumbers.parse(quantityField.getText());
        BigDecimal price = unit == ZekatUnit.TRY ? BigDecimal.ONE : ZekatNumbers.parse(priceField.getText());
        ((TextView) requireView().findViewById(R.id.zekatValue)).setText(quantity == null || price == null ? "—"
                : ZekatNumbers.money(quantity.multiply(price).setScale(2, RoundingMode.HALF_UP)));
        BigDecimal current = prices == null || unit == ZekatUnit.TRY ? null : prices.of(unit);
        show(R.id.zekatUseCurrent, current != null && (price == null || price.compareTo(current) != 0));
        show(R.id.zekatError, false);
    }

    private void save() {
        BigDecimal quantity = ZekatNumbers.parse(quantityField.getText());
        BigDecimal price = unit == ZekatUnit.TRY ? BigDecimal.ONE : ZekatNumbers.parse(priceField.getText());
        boolean noQuantity = quantity == null || quantity.signum() == 0;
        if (noQuantity || price == null || price.signum() == 0) {
            ((TextView) requireView().findViewById(R.id.zekatError))
                    .setText(noQuantity ? R.string.zekat_error_quantity : R.string.zekat_error_price);
            show(R.id.zekatError, true);
            (noQuantity ? quantityField : priceField).requestFocus();
            return;
        }
        BigDecimal current = prices == null ? null : prices.of(unit);
        String note = noteField.getText().toString().trim();
        ZekatItemEntity item = new ZekatItemEntity();
        item.id = requireArguments().getLong(ARG_ITEM);
        item.recordId = requireArguments().getLong(ARG_RECORD);
        item.debt = debt;
        item.category = category.name();
        item.unit = unit.name();
        item.quantity = ZekatNumbers.store(quantity);
        // Güncel fiyat değiştirilmediyse saklanmaz: kalem sonraki fiyatlarla kendiliğinden yenilenir
        item.manualPrice = current != null && current.compareTo(price) == 0 ? null : ZekatNumbers.store(price);
        item.note = note.isEmpty() ? null : note;
        item.irrigated = category == ZekatCategory.CROP
                && crop.getCheckedRadioButtonId() == R.id.zekatCropIrrigated;
        SoundManager.from(requireContext()).play(AppSound.COMMON_BUTTON);
        repository.saveItem(item);
        dismiss();
    }

    private void delete() {
        if (editing != null) {
            repository.deleteItem(editing);
            ((Host) requireActivity()).onItemDeleted(editing);
            dismiss();
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (category != null) {
            outState.putString(STATE_CATEGORY, category.name());
            outState.putString(STATE_UNIT, unit.name());
            outState.putString(STATE_AUTO_PRICE, autoPrice);
        }
    }
}
