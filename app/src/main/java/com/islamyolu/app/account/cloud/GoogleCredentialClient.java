package com.islamyolu.app.account.cloud;

import android.app.Activity;
import android.content.Context;
import android.os.CancellationSignal;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.credentials.ClearCredentialStateRequest;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.ClearCredentialException;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;
import androidx.credentials.exceptions.NoCredentialException;

import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.islamyolu.app.R;

/**
 * Credential Manager ile "Google ile giriş yap" penceresini açar ve Google kimlik belirtecini
 * (ID token) döndürür. Belirteç yalnızca Firebase Auth'a verilir; saklanmaz, loglanmaz.
 */
public final class GoogleCredentialClient {

    private static final String TAG = "GoogleCredentialClient";

    /** Sonuç ana thread'de bildirilir. */
    public interface Callback {
        void onIdToken(@NonNull String idToken);

        void onError(@NonNull AccountError error);
    }

    private final CredentialManager credentialManager;
    private final String serverClientId;

    public GoogleCredentialClient(@NonNull Context context) {
        Context app = context.getApplicationContext();
        credentialManager = CredentialManager.create(app);
        // google-services eklentisinin google-services.json'dan ürettiği web istemci kimliği
        serverClientId = app.getString(R.string.default_web_client_id);
    }

    /** Hesap seçme penceresini açar; pencere için Activity gerekir. */
    public void requestIdToken(@NonNull Activity activity, @NonNull Callback callback) {
        GetSignInWithGoogleOption option = new GetSignInWithGoogleOption.Builder(serverClientId).build();
        GetCredentialRequest request = new GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build();
        credentialManager.getCredentialAsync(activity, request, new CancellationSignal(),
                ContextCompat.getMainExecutor(activity),
                new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                    @Override
                    public void onResult(GetCredentialResponse response) {
                        Credential credential = response.getCredential();
                        if (credential instanceof CustomCredential
                                && GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                                .equals(credential.getType())) {
                            try {
                                callback.onIdToken(GoogleIdTokenCredential
                                        .createFrom(credential.getData()).getIdToken());
                            } catch (RuntimeException e) {
                                Log.e(TAG, "Google kimlik bilgisi okunamadı", e);
                                callback.onError(AccountError.GENERIC);
                            }
                        } else {
                            Log.e(TAG, "Beklenmeyen kimlik bilgisi türü: " + credential.getType());
                            callback.onError(AccountError.GENERIC);
                        }
                    }

                    @Override
                    public void onError(@NonNull GetCredentialException e) {
                        if (e instanceof GetCredentialCancellationException) {
                            callback.onError(AccountError.CANCELLED);
                        } else if (e instanceof NoCredentialException) {
                            callback.onError(AccountError.NO_GOOGLE_ACCOUNT);
                        } else {
                            Log.e(TAG, "Google ile giriş başarısız: " + e.getType(), e);
                            callback.onError(AccountError.GENERIC);
                        }
                    }
                });
    }

    /** Çıkışta seçili Google hesabı hatırlanmasın (sonraki girişte hesap seçimi yeniden sorulur). */
    public void clearState(@NonNull Context context) {
        credentialManager.clearCredentialStateAsync(new ClearCredentialStateRequest(),
                new CancellationSignal(), ContextCompat.getMainExecutor(context),
                new CredentialManagerCallback<Void, ClearCredentialException>() {
                    @Override
                    public void onResult(Void result) {
                        // Yapılacak ek iş yok
                    }

                    @Override
                    public void onError(@NonNull ClearCredentialException e) {
                        Log.w(TAG, "Kimlik durumu temizlenemedi", e);
                    }
                });
    }
}
