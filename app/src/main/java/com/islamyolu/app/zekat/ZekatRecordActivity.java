package com.islamyolu.app.zekat;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;
import com.islamyolu.app.R;
import com.islamyolu.app.sound.AppSound;
import com.islamyolu.app.sound.SoundManager;
import com.islamyolu.app.theme.SystemBars;
import com.islamyolu.app.ui.MessageSheetFragment;
import com.islamyolu.app.zekat.db.ZekatItemEntity;
import com.islamyolu.app.zekat.db.ZekatRecord;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

/** Bir zekât kaydı: sonuç, varlıklar, borçlar ve kayıt işlemleri. */
public class ZekatRecordActivity extends AppCompatActivity
        implements ZekatRecordAdapter.Listener, ZekatItemSheet.Host {

    private static final String EXTRA_ID = "recordId";
    private static final String REQUEST_DELETE = "zekatDelete";

    private ZekatRepository repository;
    private ZekatRecordAdapter adapter;
    private long id;
    @Nullable
    private ZekatRecord record;
    @Nullable
    private ZekatPrices prices;
    @Nullable
    private Uri pendingPdf;

    private final ActivityResultLauncher<String> createPdf = registerForActivityResult(
            new ActivityResultContracts.CreateDocument("application/pdf"), this::savePdf);
    private final ActivityResultLauncher<String> createBackup = registerForActivityResult(
            new ActivityResultContracts.CreateDocument("application/json"), this::saveBackup);

    @NonNull
    static Intent intent(@NonNull Context context, long id) {
        return new Intent(context, ZekatRecordActivity.class).putExtra(EXTRA_ID, id);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        SystemBars.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_zekat_record);
        id = getIntent().getLongExtra(EXTRA_ID, 0);
        repository = ZekatRepository.from(this);

        SystemBars.padHeader(findViewById(R.id.zekatHeader));
        SystemBars.padSides(findViewById(R.id.zekatItems));
        SystemBars.padContent(findViewById(R.id.zekatActionsBar));
        ViewCompat.setAccessibilityHeading(findViewById(R.id.zekatTitle), true);
        RecyclerView list = findViewById(R.id.zekatItems);
        adapter = new ZekatRecordAdapter(this, this);
        adapter.setStateRestorationPolicy(RecyclerView.Adapter.StateRestorationPolicy.PREVENT_WHEN_EMPTY);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        findViewById(R.id.zekatBack).setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        findViewById(R.id.zekatMore).setOnClickListener(v -> show(new ZekatActionsSheet(), ZekatActionsSheet.TAG));
        findViewById(R.id.zekatAddAsset).setOnClickListener(v -> openItem(0, false));
        findViewById(R.id.zekatAddDebt).setOnClickListener(v -> openItem(0, true));

        FragmentManager fragments = getSupportFragmentManager();
        fragments.setFragmentResultListener(ZekatActionsSheet.REQUEST, this, (key, result) -> {
            ZekatActionsSheet.Action action =
                    ZekatActionsSheet.Action.valueOf(result.getString(ZekatActionsSheet.RESULT_ACTION));
            // Kapanan pencerenin yerine yenisi açılabilsin
            findViewById(R.id.zekatHeader).post(() -> run(action));
        });
        fragments.setFragmentResultListener(ZekatNameSheet.REQUEST, this, (key, result) ->
                repository.rename(id, result.getString(ZekatNameSheet.RESULT_NAME, "")));
        fragments.setFragmentResultListener(REQUEST_DELETE, this, (key, result) -> {
            if (result.getBoolean(MessageSheetFragment.RESULT_ACCEPTED)) {
                repository.delete(id);
            }
        });

        repository.observeRecord(id).observe(this, value -> {
            if (value == null) {
                finish();
                return;
            }
            record = value;
            render();
        });
        repository.observePrices().observe(this, value -> {
            prices = value;
            render();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        repository.refreshPrices(false);
    }

    private void render() {
        if (record != null && prices != null) {
            ((TextView) findViewById(R.id.zekatTitle)).setText(record.info.name);
            adapter.show(record, prices);
            writePendingPdf(record, prices);
        }
    }

    private void openItem(long itemId, boolean debt) {
        SoundManager.from(this).play(AppSound.COMMON_BUTTON);
        show(ZekatItemSheet.newInstance(id, itemId, debt), ZekatItemSheet.TAG);
    }

    private void show(DialogFragment sheet, String tag) {
        FragmentManager manager = getSupportFragmentManager();
        if (!manager.isStateSaved() && manager.findFragmentByTag(tag) == null) {
            sheet.show(manager, tag);
        }
    }

    @Override
    public void onItemClick(@NonNull ZekatItemEntity item) {
        openItem(item.id, item.debt);
    }

    @Override
    public void onYearClick(boolean solar) {
        if (record != null && record.info.solarYear != solar) {
            repository.setSolarYear(id, solar);
        }
    }

    @Override
    public void onItemDeleted(@NonNull ZekatItemEntity item) {
        Snackbar.make(findViewById(R.id.zekatItems), R.string.zekat_item_deleted, Snackbar.LENGTH_LONG)
                .setAnchorView(R.id.zekatActionsBar)
                .setAction(R.string.zekat_undo, v -> repository.saveItem(item))
                .show();
    }

    private void run(ZekatActionsSheet.Action action) {
        if (record == null || prices == null || isFinishing()) {
            return;
        }
        switch (action) {
            case PDF:
                createPdf.launch(getString(R.string.zekat_pdf_file, LocalDate.now().toString()));
                break;
            case SHARE_RESULT:
            case SHARE_ALL:
                Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,
                        new ZekatText(this).share(record, prices, action == ZekatActionsSheet.Action.SHARE_ALL));
                startActivity(Intent.createChooser(send, getString(R.string.zekat_action_share)));
                break;
            case COPY:
                repository.duplicate(id, copyName(record.info.name), copy -> {
                    if (!isFinishing()) {
                        toast(R.string.zekat_copied);
                        startActivity(intent(this, copy));
                        finish();
                    }
                });
                break;
            case BACKUP:
                createBackup.launch(getString(R.string.zekat_backup_file, LocalDate.now().toString()));
                break;
            case RENAME:
                show(ZekatNameSheet.newInstance(record.info.name), "zekatName");
                break;
            case DELETE:
                show(MessageSheetFragment.newInstance(MessageSheetFragment.args(REQUEST_DELETE,
                        R.drawable.baseline_delete_24, R.string.zekat_delete_title,
                        getString(R.string.zekat_delete_message, record.info.name),
                        R.string.zekat_action_delete, R.string.location_off_decline)), REQUEST_DELETE);
                break;
        }
    }

    private String copyName(String name) {
        String copy = getString(R.string.zekat_copy_name, name);
        return copy.length() <= ZekatBackup.MAX_NAME ? copy : name;
    }

    /** Dosya seçilirken uygulama kapatılmış olabilir: kayıt ve fiyatlar gelince yazılır. */
    private void savePdf(@Nullable Uri uri) {
        pendingPdf = uri;
        render();
    }

    private void writePendingPdf(@NonNull ZekatRecord current, @NonNull ZekatPrices currentPrices) {
        Uri uri = pendingPdf;
        if (uri != null) {
            pendingPdf = null;
            repository.runOnDisk(() -> ZekatFiles.write(this, uri, out ->
                    ZekatPdf.write(this, current, currentPrices, out)), this::onFileDone);
        }
    }
    private void saveBackup(@Nullable Uri uri) {
        if (uri != null) {
            repository.runOnDisk(() -> {
                byte[] json = repository.exportAll().getBytes(StandardCharsets.UTF_8);
                ZekatFiles.write(this, uri, out -> out.write(json));
            }, this::onFileDone);
        }
    }

    private void onFileDone(boolean done) {
        toast(done ? R.string.zekat_file_saved : R.string.zekat_file_failed);
    }

    private void toast(@StringRes int text) {
        Toast.makeText(getApplicationContext(), text, Toast.LENGTH_LONG).show();
    }
}
