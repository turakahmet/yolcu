package com.islamyolu.app.zekat;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.islamyolu.app.R;
import com.islamyolu.app.sound.AppSound;
import com.islamyolu.app.sound.SoundManager;
import com.islamyolu.app.zekat.db.ZekatRecord;

import java.util.List;

/** Zekât ana ekranı: kayıtlar, yeni kayıt ve yedekten alma. */
public class ZekatHesaplaFragment extends Fragment implements ZekatListAdapter.Listener {

    private static final String STATE_PRICE_ASKED = "priceAsked";

    private ZekatRepository repository;
    private ZekatListAdapter adapter;
    @Nullable
    private List<ZekatRecord> records;
    @Nullable
    private ZekatPrices prices;
    @Nullable
    private ZekatRepository.PriceState priceState;
    /** Fiyat penceresi kendiliğinden yalnızca bir kez açılır */
    private boolean priceAsked;
    private ActivityResultLauncher<String[]> openBackup;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        repository = ZekatRepository.from(requireContext());
        priceAsked = savedInstanceState != null && savedInstanceState.getBoolean(STATE_PRICE_ASKED);
        openBackup = registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::importBackup);
        getChildFragmentManager().setFragmentResultListener(ZekatNameSheet.REQUEST, this, (key, result) ->
                repository.create(result.getString(ZekatNameSheet.RESULT_NAME, ""), this::openRecord));
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_zekat_hesapla, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SoundManager.from(requireContext()).play(AppSound.COMMON_BUTTON);
        RecyclerView list = view.findViewById(R.id.zekatList);
        adapter = new ZekatListAdapter(requireContext(), this);
        adapter.setStateRestorationPolicy(RecyclerView.Adapter.StateRestorationPolicy.PREVENT_WHEN_EMPTY);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);
        view.findViewById(R.id.zekatNew).setOnClickListener(v -> show(ZekatNameSheet.newInstance(null), "zekatName"));
        view.findViewById(R.id.zekatImport).setOnClickListener(v -> openBackup.launch(new String[]{"*/*"}));

        repository.observeRecords().observe(getViewLifecycleOwner(), value -> {
            records = value;
            render();
        });
        repository.observePrices().observe(getViewLifecycleOwner(), value -> {
            prices = value;
            render();
        });
        repository.observePriceState().observe(getViewLifecycleOwner(), value -> {
            priceState = value;
            render();
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        repository.refreshPrices(false);
    }

    private void render() {
        if (records == null || prices == null) {
            return;
        }
        adapter.show(records, prices, priceState);
        if (priceState == ZekatRepository.PriceState.FAILED && prices.nisab() == null && !priceAsked) {
            priceAsked = true;
            show(new ZekatPriceSheet(), ZekatPriceSheet.TAG);
        }
    }

    private void show(DialogFragment sheet, String tag) {
        if (!getChildFragmentManager().isStateSaved() && getChildFragmentManager().findFragmentByTag(tag) == null) {
            sheet.show(getChildFragmentManager(), tag);
        }
    }

    private void openRecord(long id) {
        if (isAdded()) {
            startActivity(ZekatRecordActivity.intent(requireContext(), id));
        }
    }

    @Override
    public void onRecordClick(long id) {
        SoundManager.from(requireContext()).play(AppSound.COMMON_BUTTON);
        openRecord(id);
    }

    /** Fiyat biliniyorsa yenilenir, bilinmiyorsa elle girilir. */
    @Override
    public void onNisabClick() {
        if (prices != null && prices.nisab() == null) {
            show(new ZekatPriceSheet(), ZekatPriceSheet.TAG);
        } else {
            repository.refreshPrices(true);
        }
    }

    @Override
    public void onGuideClick() {
        startActivity(new Intent(requireContext(), ZekatGuideActivity.class));
    }

    private void importBackup(@Nullable Uri uri) {
        if (uri == null) {
            return;
        }
        int[] added = {0};
        android.content.Context app = requireContext().getApplicationContext();
        repository.runOnDisk(() -> added[0] = repository.importAll(ZekatFiles.read(app, uri)), done -> {
            if (!done) {
                toast(app, R.string.zekat_import_failed);
            } else if (added[0] == 0) {
                toast(app, R.string.zekat_import_known);
            } else {
                Toast.makeText(app, app.getResources().getQuantityString(R.plurals.zekat_imported, added[0], added[0]),
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private static void toast(android.content.Context context, @StringRes int text) {
        Toast.makeText(context, text, Toast.LENGTH_LONG).show();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_PRICE_ASKED, priceAsked);
    }
}
