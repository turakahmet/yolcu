package com.islamyolu.app.main;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;

import com.islamyolu.app.IslamYoluApplication;
import com.islamyolu.app.R;
import com.islamyolu.app.account.AccountService;
import com.islamyolu.app.account.cloud.AccountError;
import com.islamyolu.app.account.db.UserAccountEntity;
import com.islamyolu.app.preferences.AppPreferences;
import com.islamyolu.app.prayertimes.LegacyCityMigration;
import com.islamyolu.app.prayertimes.PrayerSyncResult;
import com.islamyolu.app.prayertimes.ui.CitySelectionActivity;
import com.islamyolu.app.ui.MessageSheetFragment;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Uygulama açılışındaki adımlar, sırayla: şehir seçimi → Google ile giriş önerisi → bitti.
 * <ul>
 *   <li>Şehir seçilmemişse (ilk kurulum veya mevcut kullanıcı) seçim ekranı açılır. Seçmeden geri
 *       dönülebilir (ör. internet yoksa); bir sonraki açılışta yeniden sorulur.</li>
 *   <li>Eski sürümden kayıtlı il varsa önce o il önerilir ({@link LegacyCityMigration}).</li>
 *   <li>Giriş önerisi yalnızca misafire ve bir kez gösterilir; giriş isteğe bağlıdır.</li>
 * </ul>
 * İzin istekleri bu adımların üstüne binmesin diye {@link Host#onStartupDone()} sonrasına bırakılır.
 * Ekran döndürülürse kalınan adımdan sürer.
 */
final class StartupSteps {

    interface Host {
        /** Şehir hazır; vakitler yeniden okunmalı. */
        void onCityReady();

        /** Hesaba girildi; ad ve puan değişmiş olabilir. */
        void onSignedIn();

        /** Açılış adımları bitti; açılış başına en çok bir kez çağrılır. */
        void onStartupDone();
    }

    private static final String KEY_SIGN_IN = "startupSignIn";
    private static final String STATE_RUNNING = "startupRunning";
    private static final String STATE_CITY_OPEN = "startupCityOpen";

    private final AppCompatActivity activity;
    private final Host host;
    private final ActivityResultLauncher<Intent> cityLauncher;
    private final ExecutorService background = Executors.newSingleThreadExecutor();

    /** Açılış adımları sürüyor mu; sonradan şehir değiştirmek açılış sayılmaz. */
    private boolean running;
    /** Şehir ekranı açık; sonucu beklenir (ekran yeniden oluşursa ikinci kez açılmaz). */
    private boolean cityOpen;

    /** Activity oluşturulurken (alan tanımında) çağrılmalıdır; Activity Result API bunu gerektirir. */
    StartupSteps(@NonNull AppCompatActivity activity, @NonNull Host host) {
        this.activity = activity;
        this.host = host;
        cityLauncher = activity.registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(), result -> {
                    cityOpen = false;
                    if (result.getResultCode() == Activity.RESULT_OK) {
                        offerSignIn();
                    } else {
                        finish();
                    }
                });
    }

    /** onCreate'in sonunda çağrılır. */
    void begin(@Nullable Bundle savedState) {
        activity.getSupportFragmentManager().setFragmentResultListener(KEY_SIGN_IN, activity,
                (key, result) -> onSignInAnswered(result.getBoolean(MessageSheetFragment.RESULT_ACCEPTED)));
        running = savedState == null || savedState.getBoolean(STATE_RUNNING);
        cityOpen = savedState != null && savedState.getBoolean(STATE_CITY_OPEN);
        if (!running || cityOpen) {
            return;
        }
        if (AppPreferences.from(activity).location().getPrayerCitySelection() != null) {
            offerSignIn();
        } else if (LegacyCityMigration.hasPendingLegacyCity(activity)) {
            offerLegacyCity();
        } else {
            openCitySelection();
        }
    }

    void saveState(@NonNull Bundle outState) {
        outState.putBoolean(STATE_RUNNING, running);
        outState.putBoolean(STATE_CITY_OPEN, cityOpen);
    }

    void destroy() {
        background.shutdown();
    }

    void openCitySelection() {
        if (cityOpen) {
            return;
        }
        cityOpen = true;
        boolean firstChoice = AppPreferences.from(activity).location().getPrayerCitySelection() == null;
        cityLauncher.launch(CitySelectionActivity.intent(activity, firstChoice));
    }

    private void finish() {
        if (running) {
            running = false;
            host.onStartupDone();
        }
    }

    // --- Eski sürümden kayıtlı il ---

    /** İl merkezinin vakitlerini önerir; eşleşmez veya internet yoksa şehir seçimi açılır. */
    private void offerLegacyCity() {
        Context app = activity.getApplicationContext();
        background.execute(() -> {
            LegacyCityMigration.Offer offer = LegacyCityMigration.findOffer(app);
            onUi(() -> {
                if (offer != null) {
                    showLegacyCityDialog(offer);
                } else {
                    openCitySelection();
                }
            });
        });
    }

    private void showLegacyCityDialog(LegacyCityMigration.Offer offer) {
        new AlertDialog.Builder(activity)
                .setTitle(R.string.legacy_migration_title)
                .setMessage(activity.getString(R.string.legacy_migration_message,
                        offer.legacyName, offer.selection.getCityName()))
                .setCancelable(false)
                .setPositiveButton(R.string.legacy_migration_yes, (d, w) -> acceptLegacyCity(offer))
                .setNegativeButton(R.string.legacy_migration_other, (d, w) -> {
                    LegacyCityMigration.decline(activity.getApplicationContext());
                    openCitySelection();
                })
                .show();
    }

    private void acceptLegacyCity(LegacyCityMigration.Offer offer) {
        Context app = activity.getApplicationContext();
        Toast.makeText(app, activity.getString(R.string.city_selection_downloading, offer.selection.getCityName()),
                Toast.LENGTH_SHORT).show();
        background.execute(() -> {
            PrayerSyncResult result = LegacyCityMigration.accept(app, offer);
            onUi(() -> {
                if (result.isSuccess()) {
                    host.onCityReady();
                    offerSignIn();
                } else {
                    // İndirilemedi (internet/sunucu): taşıma durumu yazılmadı, sonraki açılışta yeniden sorulur
                    Toast.makeText(app, R.string.legacy_migration_failed, Toast.LENGTH_LONG).show();
                    openCitySelection();
                }
            });
        });
    }

    private void onUi(Runnable action) {
        activity.runOnUiThread(() -> {
            if (!activity.isFinishing() && !activity.isDestroyed()) {
                action.run();
            }
        });
    }

    // --- Google ile giriş önerisi ---

    private void offerSignIn() {
        IslamYoluApplication app = IslamYoluApplication.from(activity);
        AccountService service = app.getAccountService();
        // Giriş zaten sürüyorsa (ör. hesap seçilirken ekran döndü) öneri ikinci kez gösterilmez
        boolean signingIn = Boolean.TRUE.equals(service.observeBusy().getValue());
        if (AppPreferences.from(activity).intro().isSignInOffered() || signingIn || !service.isSupported()) {
            finish();
            return;
        }
        // Kayıt arka planda yüklenir; ilk değer gelince karar verilir
        LiveData<UserAccountEntity> account = app.getUserAccountRepository().observeAccount();
        account.observe(activity, new Observer<UserAccountEntity>() {
            @Override
            public void onChanged(@Nullable UserAccountEntity entity) {
                if (entity == null) {
                    return;
                }
                account.removeObserver(this);
                if (entity.isGuest()) {
                    showSignInSheet();
                } else {
                    finish();
                }
            }
        });
    }

    private void showSignInSheet() {
        FragmentManager fragments = activity.getSupportFragmentManager();
        if (fragments.isStateSaved() || fragments.findFragmentByTag(KEY_SIGN_IN) != null) {
            return;
        }
        MessageSheetFragment.newInstance(MessageSheetFragment.args(KEY_SIGN_IN,
                R.drawable.ic_settings_account, R.string.startup_sign_in_title,
                activity.getString(R.string.startup_sign_in_message),
                R.string.account_sign_in, R.string.startup_sign_in_later)).show(fragments, KEY_SIGN_IN);
    }

    private void onSignInAnswered(boolean accepted) {
        Context app = activity.getApplicationContext();
        if (!accepted) {
            AppPreferences.from(app).intro().setSignInOffered();
            finish();
            return;
        }
        IslamYoluApplication.from(app).getAccountService().signIn(activity, new AccountService.ResultCallback() {
            @Override
            public void onSuccess() {
                AppPreferences.from(app).intro().setSignInOffered();
                Toast.makeText(app, R.string.account_signed_in_toast, Toast.LENGTH_SHORT).show();
                onUi(() -> {
                    host.onSignedIn();
                    finish();
                });
            }

            @Override
            public void onError(@NonNull AccountError error) {
                if (error.messageRes != 0) {
                    // Hata (ör. internet yok): öneri sonraki açılışta yeniden gösterilir
                    Toast.makeText(app, error.messageRes, Toast.LENGTH_LONG).show();
                } else {
                    // Kullanıcı hesap seçmekten vazgeçti
                    AppPreferences.from(app).intro().setSignInOffered();
                }
                onUi(StartupSteps.this::finish);
            }
        });
    }
}
