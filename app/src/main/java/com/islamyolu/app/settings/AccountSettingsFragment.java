package com.islamyolu.app.settings;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.islamyolu.app.IslamYoluApplication;
import com.islamyolu.app.R;
import com.islamyolu.app.account.AccountService;
import com.islamyolu.app.account.UserAccountRepository;
import com.islamyolu.app.account.cloud.AccountError;
import com.islamyolu.app.account.db.UserAccountEntity;

/**
 * Hesap ve Senkronizasyon: misafir veya Google hesabı durumu, puan ve eşitleme durumu,
 * giriş/çıkış ve "Hesabımı sil". Firebase işlemleri {@link AccountService} üzerinden yapılır.
 * Google Play Hizmetleri olmayan cihazlarda giriş gizlenir; uygulama misafir olarak çalışır.
 */
public class AccountSettingsFragment extends Fragment {

    private AccountService service;
    private SettingsRowView rowStatus;
    private SettingsRowView rowPoints;
    private LinearProgressIndicator progress;
    private TextView info;
    private MaterialButton signInButton;
    private MaterialButton syncButton;
    private MaterialButton signOutButton;
    private MaterialButton deleteButton;

    /** Son çizilen kayıt; null ise henüz yüklenmedi. */
    @Nullable private UserAccountEntity account;
    /** Giriş/çıkış/silme sürüyor mu (servisten gelir; ekran döndürülse de doğru kalır). */
    private boolean busy;

    public AccountSettingsFragment() {
        super(R.layout.fragment_settings_account);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        IslamYoluApplication app = IslamYoluApplication.from(requireContext());
        service = app.getAccountService();
        UserAccountRepository repository = app.getUserAccountRepository();

        rowStatus = view.findViewById(R.id.rowAccountStatus);
        rowPoints = view.findViewById(R.id.rowAccountPoints);
        progress = view.findViewById(R.id.accountProgress);
        info = view.findViewById(R.id.accountInfo);
        signInButton = view.findViewById(R.id.accountSignInButton);
        syncButton = view.findViewById(R.id.accountSyncButton);
        signOutButton = view.findViewById(R.id.accountSignOutButton);
        deleteButton = view.findViewById(R.id.accountDeleteButton);

        signInButton.setOnClickListener(v -> signIn());
        syncButton.setOnClickListener(v -> {
            service.syncNow();
            Toast.makeText(requireContext(), R.string.account_sync_requested, Toast.LENGTH_SHORT).show();
        });
        signOutButton.setOnClickListener(v -> confirmSignOut());
        deleteButton.setOnClickListener(v -> confirmDelete());

        repository.observeAccount().observe(getViewLifecycleOwner(), entity -> {
            account = entity;
            render();
        });
        service.observeBusy().observe(getViewLifecycleOwner(), value -> {
            busy = Boolean.TRUE.equals(value);
            render();
        });
        render();
    }

    private void render() {
        boolean supported = service.isSupported();
        boolean loaded = account != null;
        boolean signedIn = loaded && !account.isGuest();

        if (signedIn) {
            rowStatus.setTitle(R.string.account_signed_in_title);
            String email = service.getSignedInEmail();
            rowStatus.setSubtitle(email != null ? email : getString(R.string.account_signed_in_title));
        } else {
            rowStatus.setTitle(R.string.account_guest_title);
            rowStatus.setSubtitle(R.string.account_guest_subtitle);
        }

        if (loaded) {
            @StringRes int format = !signedIn ? R.string.account_points_value
                    : account.isPendingSync() ? R.string.account_points_pending
                    : R.string.account_points_synced;
            rowPoints.setSubtitle(getString(format, account.getPoints()));
        } else {
            rowPoints.setSubtitle((CharSequence) null);
        }

        if (!supported) {
            info.setText(R.string.account_unavailable);
        } else {
            info.setText(signedIn ? R.string.account_info_signed_in : R.string.account_info_guest);
        }

        progress.setVisibility(busy ? View.VISIBLE : View.GONE);
        signInButton.setVisibility(supported && loaded && !signedIn ? View.VISIBLE : View.GONE);
        syncButton.setVisibility(supported && signedIn ? View.VISIBLE : View.GONE);
        signOutButton.setVisibility(supported && signedIn ? View.VISIBLE : View.GONE);
        deleteButton.setVisibility(supported && signedIn ? View.VISIBLE : View.GONE);
        boolean enabled = !busy;
        signInButton.setEnabled(enabled);
        syncButton.setEnabled(enabled);
        signOutButton.setEnabled(enabled);
        deleteButton.setEnabled(enabled);
    }

    private void signIn() {
        service.signIn(requireActivity(), callback(R.string.account_signed_in_toast));
    }

    private void confirmSignOut() {
        boolean pending = (account != null && account.isPendingSync()) || service.isUsernamePending();
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.account_sign_out_confirm_title)
                .setMessage(pending ? R.string.account_sign_out_confirm_message_pending
                        : R.string.account_sign_out_confirm_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.account_sign_out, (d, w) ->
                        service.signOut(callback(R.string.account_signed_out_toast)))
                .show();
    }

    private void confirmDelete() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.account_delete_confirm_title)
                .setMessage(R.string.account_delete_confirm_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.account_delete_confirm, (d, w) ->
                        service.deleteAccount(requireActivity(), callback(R.string.account_deleted_toast)))
                .show();
    }

    /**
     * Sonuç mesajı uygulama bağlamıyla gösterilir; ekran döndürülse ya da kapansa da güvenlidir
     * ve eski ekrana başvuru tutulmaz. Ekran durumu kayıt ve servis gözlemcileriyle güncellenir.
     */
    @NonNull
    private AccountService.ResultCallback callback(@StringRes int successMessage) {
        android.content.Context appContext = requireContext().getApplicationContext();
        return new AccountService.ResultCallback() {
            @Override
            public void onSuccess() {
                Toast.makeText(appContext, successMessage, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(@NonNull AccountError error) {
                if (error.messageRes != 0) {
                    Toast.makeText(appContext, error.messageRes, Toast.LENGTH_LONG).show();
                }
            }
        };
    }
}
