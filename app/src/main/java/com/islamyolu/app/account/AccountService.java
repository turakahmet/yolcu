package com.islamyolu.app.account;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.GoogleApiAvailability;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.AdditionalUserInfo;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.firestore.FirebaseFirestore;
import com.islamyolu.app.R;
import com.islamyolu.app.Service.NetworkServiceUtil;
import com.islamyolu.app.account.cloud.AccountError;
import com.islamyolu.app.account.cloud.CloudAccountStore;
import com.islamyolu.app.account.cloud.CloudUser;
import com.islamyolu.app.account.cloud.GoogleCredentialClient;
import com.islamyolu.app.account.cloud.UsernamePolicy;
import com.islamyolu.app.account.db.UserAccountEntity;
import com.islamyolu.app.account.sync.AccountSyncScheduler;
import com.islamyolu.app.preferences.UserPreferences;

import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Google ile giriş, çıkış, hesap silme ve buluta eşitleme işlemlerinin tek giriş noktası.
 * Ekranlar Firebase'e doğrudan erişmez. Ağ işleri tek bir arka plan thread'inde sırayla
 * yapılır; sonuçlar ana thread'de bildirilir. Uygulama sınıfında tek örnek tutulur.
 * <p>
 * Kurallar: ilk kez açılan hesap her zaman {@link PointsMath#DEFAULT_POINTS} ile başlar
 * (misafir puanı taşınmaz); hesap zaten varsa buluttaki puan geçerlidir. Çıkışta ve hesap
 * silindiğinde cihaz yeni bir misafire döner. Kullanıcı adı da hesaba aittir: girişte hesaptaki
 * ad cihaza gelir (bkz. {@link com.islamyolu.app.account.sync.UsernameSync}), çıkışta silinir.
 */
public final class AccountService {

    private static final String TAG = "AccountService";
    private static final long AUTH_TIMEOUT_SECONDS = 30;

    /** İşlem sonucu; ana thread'de çağrılır. */
    public interface ResultCallback {
        void onSuccess();

        void onError(@NonNull AccountError error);
    }

    private final Context app;
    private final UserAccountRepository repository;
    private final UserPreferences userPreferences;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    /** Giriş/çıkış/silme sürüyor mu; ekran döndürülse de doğru durumu gösterebilmek için burada. */
    private final MutableLiveData<Boolean> busy = new MutableLiveData<>(false);

    @Nullable private GoogleCredentialClient googleClient;
    @Nullable private CloudAccountStore cloudStore;

    public AccountService(@NonNull Context context, @NonNull UserAccountRepository repository,
                          @NonNull UserPreferences userPreferences) {
        this.app = context.getApplicationContext();
        this.repository = repository;
        this.userPreferences = userPreferences;
    }

    /**
     * Bu cihazda Google ile giriş kullanılabilir mi. Google Play Hizmetleri olmayan
     * cihazlarda (ör. bazı Huawei modelleri) giriş gizlenir; uygulama misafir olarak çalışır.
     */
    public boolean isSupported() {
        try {
            return GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(app)
                    == ConnectionResult.SUCCESS;
        } catch (RuntimeException e) {
            Log.w(TAG, "Google Play Hizmetleri denetlenemedi", e);
            return false;
        }
    }

    /** Oturumdaki Google hesabının e-postası; yalnızca ekranda gösterilir, buluta yazılmaz. */
    @Nullable
    public String getSignedInEmail() {
        if (!isSupported()) {
            return null;
        }
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return user != null ? user.getEmail() : null;
    }

    /** Hesaba yeni belge açılırken yazılacak ad; ad girilmediyse varsayılan ad. */
    @NonNull
    public String cloudUsername() {
        return UsernamePolicy.sanitize(realUsername(userPreferences.getUsername(null)),
                app.getString(R.string.account_cloud_default_username));
    }

    /**
     * Kullanıcının gerçekten girdiği ad (buluta gidecek biçimde); boşsa ya da yalnızca
     * uygulamanın varsayılan metniyse null. Böylece varsayılan metin gerçek adın yerine geçmez.
     */
    @Nullable
    public String realUsername(@Nullable String name) {
        String clean = UsernamePolicy.sanitize(name, "");
        if (clean.isEmpty()) {
            return null;
        }
        // Belge başka dildeki bir cihazda açılmış olabilir; iki dilin varsayılanı da denetlenir
        for (String language : new String[]{"tr", "en"}) {
            Configuration configuration = new Configuration(app.getResources().getConfiguration());
            configuration.setLocale(Locale.forLanguageTag(language));
            Resources res = app.createConfigurationContext(configuration).getResources();
            if (clean.equals(res.getString(R.string.account_cloud_default_username))
                    || clean.equals(res.getString(R.string.defaultUserName))) {
                return null;
            }
        }
        return clean;
    }

    /** Hesaba gönderilmemiş ad değişikliği var mı. */
    public boolean isUsernamePending() {
        return userPreferences.isUsernamePending();
    }
    /** Giriş/çıkış/silme işlemi sürüyor mu (ana thread'de güncellenir). */
    @NonNull
    public LiveData<Boolean> observeBusy() {
        return busy;
    }

    /** Google hesabı seçtirip oturum açar ve puanı bulutla bağlar. Ana thread'den çağrılır. */
    public void signIn(@NonNull Activity activity, @NonNull ResultCallback callback) {
        if (!begin(callback)) {
            return;
        }
        google().requestIdToken(activity, new GoogleCredentialClient.Callback() {
            @Override
            public void onIdToken(@NonNull String idToken) {
                worker.execute(() -> deliver(callback, signInBlocking(idToken)));
            }

            @Override
            public void onError(@NonNull AccountError error) {
                deliver(callback, error);
            }
        });
    }

    /**
     * Oturumu kapatır ve cihazı yeni misafire döndürür. Buluta gönderilmemiş puan veya ad varsa
     * önce gönderilmeye çalışılır; internet yoksa o değişiklik kaybolur (ekran önceden uyarır).
     */
    public void signOut(@NonNull ResultCallback callback) {
        if (Boolean.TRUE.equals(busy.getValue())) {
            return;
        }
        busy.setValue(true);
        worker.execute(() -> {
            UserAccountEntity account = repository.current();
            String uid = account.getFirebaseUid();
            if (uid != null && NetworkServiceUtil.isConnected(app)) {
                String pendingName = isUsernamePending()
                        ? realUsername(userPreferences.getUsername(null)) : null;
                try {
                    if (account.isPendingSync()) {
                        store().push(uid, pendingName, account.getPoints(), account.getPointsUpdatedAt());
                    } else if (pendingName != null) {
                        store().pushUsername(uid, pendingName);
                    }
                } catch (CloudAccountStore.CloudException e) {
                    Log.w(TAG, "Çıkış öncesi puan/ad gönderilemedi", e);
                }
            }
            AccountSyncScheduler.cancel(app);
            FirebaseAuth.getInstance().signOut();
            becomeGuest();
            main.post(() -> google().clearState(app));
            deliver(callback, null);
        });
    }

    /**
     * Hesabı kalıcı olarak siler: bulut belgesi ve Firebase kullanıcısı kaldırılır, cihaz
     * yeni misafire döner. Güvenlik gereği Google hesabı yeniden doğrulanır.
     */
    public void deleteAccount(@NonNull Activity activity, @NonNull ResultCallback callback) {
        if (!begin(callback)) {
            return;
        }
        google().requestIdToken(activity, new GoogleCredentialClient.Callback() {
            @Override
            public void onIdToken(@NonNull String idToken) {
                worker.execute(() -> deliver(callback, deleteBlocking(idToken)));
            }

            @Override
            public void onError(@NonNull AccountError error) {
                deliver(callback, error);
            }
        });
    }

    /** "Şimdi eşitle": internet gelince arka planda hemen eşitlenir. */
    public void syncNow() {
        AccountSyncScheduler.requestSync(app);
    }

    // --- Arka plan ---

    @WorkerThread
    @Nullable
    private AccountError signInBlocking(@NonNull String idToken) {
        try {
            AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
            FirebaseUser user = awaitAuth(FirebaseAuth.getInstance().signInWithCredential(credential))
                    .getUser();
            if (user == null) {
                return AccountError.GENERIC;
            }
            String uid = user.getUid();
            String localName = userPreferences.getUsername(null);
            CloudUser cloud = store().fetch(uid);
            long now = System.currentTimeMillis();
            if (cloud == null) {
                // İlk giriş: hesap varsayılan puanla açılır, misafir puanı taşınmaz
                cloud = store().create(uid, cloudUsername(), PointsMath.DEFAULT_POINTS, now);
            }
            // Hesapta kayıtlı ad varsa cihaza gelir; yoksa cihazdaki ad kalır, eşitleme onu gönderir
            String accountName = realUsername(cloud.getUsername());
            userPreferences.setSyncedUsername(localName, accountName != null ? accountName : localName);
            repository.replace(UserAccountEntity.signedIn(uid, cloud.getPoints(),
                    cloud.getPointsUpdatedAt(), now));
            AccountSyncScheduler.requestSync(app);
            return null;
        } catch (CloudAccountStore.CloudException | AuthException e) {
            Log.e(TAG, "Giriş tamamlanamadı", e);
            // Firestore'a yazılamadıysa yarım oturum bırakılmaz
            FirebaseAuth.getInstance().signOut();
            return networkOrGeneric(e);
        }
    }

    @WorkerThread
    @Nullable
    private AccountError deleteBlocking(@NonNull String idToken) {
        String localUid = repository.current().getFirebaseUid();
        if (localUid == null) {
            return AccountError.GENERIC;
        }
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null && !localUid.equals(user.getUid())) {
            // Yarım kalmış başka bir oturum: bu cihazdaki hesap yerine o hesap silinmesin
            FirebaseAuth.getInstance().signOut();
            user = null;
        }
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        AccountError error = user != null ? reauthenticate(user, credential)
                : reopenSession(credential, localUid);
        if (error != null) {
            return error;
        }
        user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || !localUid.equals(user.getUid())) {
            return AccountError.GENERIC;
        }
        try {
            AccountSyncScheduler.cancel(app);
            store().delete(localUid);
            awaitAuth(user.delete());
        } catch (CloudAccountStore.CloudException | AuthException e) {
            Log.e(TAG, "Hesap silinemedi", e);
            return networkOrGeneric(e);
        }
        FirebaseAuth.getInstance().signOut();
        becomeGuest();
        main.post(() -> google().clearState(app));
        return null;
    }

    /** Açık oturumu silme öncesi yeniden doğrular; sorun yoksa null döner. */
    @WorkerThread
    @Nullable
    private static AccountError reauthenticate(@NonNull FirebaseUser user,
                                               @NonNull AuthCredential credential) {
        try {
            awaitAuth(user.reauthenticate(credential));
            return null;
        } catch (AuthException e) {
            Log.e(TAG, "Hesap yeniden doğrulanamadı", e);
            if (e.getCause() instanceof FirebaseAuthInvalidUserException
                    && "ERROR_USER_NOT_FOUND".equals(
                    ((FirebaseAuthInvalidUserException) e.getCause()).getErrorCode())) {
                // Hesap başka bir cihazdan silinmiş olabilir
                return AccountError.ACCOUNT_NOT_FOUND;
            }
            if (e.getCause() instanceof FirebaseAuthInvalidCredentialsException) {
                // Doğrulamada oturumdakinden farklı bir Google hesabı seçildi
                return AccountError.WRONG_ACCOUNT;
            }
            return networkOrGeneric(e);
        }
    }

    /**
     * Cihazda hesap görünüyor ama oturum düşmüşse yeniden açar; açılmadan bulut silinemez.
     * Seçilen Google hesabı cihazdaki hesap değilse oturum kapatılır ve hata döner.
     */
    @WorkerThread
    @Nullable
    private static AccountError reopenSession(@NonNull AuthCredential credential,
                                              @NonNull String localUid) {
        AuthResult result;
        try {
            result = awaitAuth(FirebaseAuth.getInstance().signInWithCredential(credential));
        } catch (AuthException e) {
            Log.e(TAG, "Silme için oturum açılamadı", e);
            FirebaseAuth.getInstance().signOut();
            return networkOrGeneric(e);
        }
        FirebaseUser user = result.getUser();
        if (user != null && localUid.equals(user.getUid())) {
            return null;
        }
        AdditionalUserInfo info = result.getAdditionalUserInfo();
        boolean created = user != null && info != null && info.isNewUser();
        if (created) {
            // Bu giriş yeni bir Firebase kaydı açtı; boş kayıt geride bırakılmaz
            try {
                awaitAuth(user.delete());
            } catch (AuthException e) {
                Log.w(TAG, "Yeni açılan boş kayıt silinemedi", e);
            }
        }
        FirebaseAuth.getInstance().signOut();
        return created ? AccountError.ACCOUNT_NOT_FOUND : AccountError.WRONG_ACCOUNT;
    }

    @NonNull
    private static AccountError networkOrGeneric(@NonNull Throwable e) {
        return isNetworkError(e) ? AccountError.NO_NETWORK : AccountError.GENERIC;
    }

    /** Puan ve ad hesaba aittir; cihazda kalıp sonraki hesaba geçmez. Profil resmi cihazda kalır. */
    @WorkerThread
    private void becomeGuest() {
        repository.resetToGuest();
        userPreferences.clearUsername();
    }

    /** Ön koşulları denetler ve işlemi başlatır; başka işlem sürüyorsa ikincisi başlamaz. */
    private boolean begin(@NonNull ResultCallback callback) {
        if (Boolean.TRUE.equals(busy.getValue())) {
            return false;
        }
        if (!isSupported()) {
            callback.onError(AccountError.NOT_SUPPORTED);
            return false;
        }
        if (!NetworkServiceUtil.isConnected(app)) {
            callback.onError(AccountError.NO_NETWORK);
            return false;
        }
        busy.setValue(true);
        return true;
    }

    /** İşlemi bitirir ve sonucu ana thread'de bildirir. */
    private void deliver(@NonNull ResultCallback callback, @Nullable AccountError error) {
        main.post(() -> {
            busy.setValue(false);
            if (error == null) {
                callback.onSuccess();
            } else {
                callback.onError(error);
            }
        });
    }

    @NonNull
    private GoogleCredentialClient google() {
        if (googleClient == null) {
            googleClient = new GoogleCredentialClient(app);
        }
        return googleClient;
    }

    @NonNull
    private synchronized CloudAccountStore store() {
        if (cloudStore == null) {
            cloudStore = new CloudAccountStore(FirebaseFirestore.getInstance());
        }
        return cloudStore;
    }

    private static boolean isNetworkError(@NonNull Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof FirebaseNetworkException || t instanceof TimeoutException) {
                return true;
            }
            if (t instanceof com.google.firebase.firestore.FirebaseFirestoreException
                    && ((com.google.firebase.firestore.FirebaseFirestoreException) t).getCode()
                    == com.google.firebase.firestore.FirebaseFirestoreException.Code.UNAVAILABLE) {
                return true;
            }
        }
        return false;
    }

    private static <T> T awaitAuth(@NonNull com.google.android.gms.tasks.Task<T> task)
            throws AuthException {
        try {
            return Tasks.await(task, AUTH_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw new AuthException(e.getCause() != null ? e.getCause() : e);
        } catch (TimeoutException e) {
            throw new AuthException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AuthException(e);
        }
    }

    /** Firebase Auth işlemi hatası. */
    private static final class AuthException extends Exception {
        AuthException(@NonNull Throwable cause) {
            super("Firebase Auth işlemi başarısız", cause);
        }
    }
}
