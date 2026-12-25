package com.islamyolu.app.account.sync;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.islamyolu.app.IslamYoluApplication;
import com.islamyolu.app.account.AccountService;
import com.islamyolu.app.account.UserAccountRepository;
import com.islamyolu.app.account.cloud.CloudAccountStore;
import com.islamyolu.app.account.cloud.CloudUser;
import com.islamyolu.app.account.db.UserAccountEntity;
import com.islamyolu.app.preferences.AppPreferences;
import com.islamyolu.app.preferences.UserPreferences;

/**
 * Cihazdaki puanı ("en son güncellenen kazanır", bkz. {@link SyncDecision}) ve kullanıcı adını
 * (bkz. {@link UsernameSync}) Firestore ile eşitler.
 * Misafirde ve oturum yoksa hiçbir şey yapmaz. Ağ hatasında WorkManager yeniden dener;
 * cihazdaki puan hiçbir durumda silinmez.
 */
public class AccountSyncWorker extends Worker {

    private static final String TAG = "AccountSyncWorker";
    private static final int MAX_ATTEMPTS = 5;
    /** Eşitleme sırasında oyunda puan değişirse aynı çalışmada en çok bu kadar yeniden denenir. */
    private static final int MAX_ROUNDS = 3;

    public AccountSyncWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        IslamYoluApplication app = IslamYoluApplication.from(getApplicationContext());
        UserAccountRepository repository = app.getUserAccountRepository();
        AccountService service = app.getAccountService();
        if (!service.isSupported()) {
            return Result.success();
        }
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        UserPreferences preferences = AppPreferences.from(app).user();
        CloudAccountStore store = new CloudAccountStore(FirebaseFirestore.getInstance());
        try {
            for (int round = 0; round < MAX_ROUNDS; round++) {
                UserAccountEntity local = repository.current();
                String uid = local.getFirebaseUid();
                if (uid == null || user == null || !uid.equals(user.getUid())) {
                    // Misafir ya da oturum kapanmış: eşitlenecek hesap yok
                    return Result.success();
                }
                if (syncOnce(repository, store, local, uid, service, preferences)) {
                    return Result.success();
                }
            }
            // Puan sürekli değişiyor; kalan değişiklik bir sonraki puan değişiminde gönderilir
            return Result.success();
        } catch (CloudAccountStore.CloudException e) {
            Log.w(TAG, "Eşitleme başarısız, yeniden denenecek", e);
            return getRunAttemptCount() + 1 < MAX_ATTEMPTS ? Result.retry() : Result.failure();
        }
    }

    /** @return true: eşitleme tamamlandı; false: bu sırada puan veya ad değişti, yeniden dene. */
    private boolean syncOnce(@NonNull UserAccountRepository repository,
                             @NonNull CloudAccountStore store,
                             @NonNull UserAccountEntity local, @NonNull String uid,
                             @NonNull AccountService service,
                             @NonNull UserPreferences preferences) throws CloudAccountStore.CloudException {
        String savedName = preferences.getUsername(null);
        CloudUser cloud = store.fetch(uid);
        if (cloud == null) {
            // Belge başka cihazdan silinmiş (hesap silindi); burada yeniden oluşturulmaz
            Log.w(TAG, "Bulut belgesi bulunamadı; eşitleme atlandı");
            return true;
        }
        String localName = service.realUsername(savedName);
        String cloudName = service.realUsername(cloud.getUsername());
        UsernameSync nameSync = UsernameSync.decide(localName, preferences.isUsernamePending(), cloudName);
        if (nameSync == UsernameSync.PULL && !preferences.setSyncedUsername(savedName, cloudName)) {
            return false;
        }
        // Gönderilecek ad; ad değişmiyorsa buluttaki aynen kalır (eksikse varsayılan ad yazılır)
        String username = nameSync == UsernameSync.PUSH ? localName
                : cloud.getUsername() != null ? cloud.getUsername() : service.cloudUsername();

        SyncDecision decision = SyncDecision.decide(local.isPendingSync(), local.getPoints(),
                local.getPointsUpdatedAt(), cloud.getPoints(), cloud.getPointsUpdatedAt(),
                username, cloud.getUsername());
        if (decision == SyncDecision.NONE && !cloud.hasUid()) {
            // uid alanı eklenmeden önce açılmış belge: alan bir kez tamamlanır
            decision = SyncDecision.PUSH;
        }
        UserAccountEntity next = local.isPendingSync() ? local.withSynced() : local;
        if (decision == SyncDecision.PULL) {
            next = local.withRemotePoints(cloud.getPoints(), cloud.getPointsUpdatedAt());
            if (nameSync == UsernameSync.PUSH) {
                // Puan buluttan alınırken bu cihazda düzenlenen ad kaybolmasın
                store.pushUsername(uid, username);
            }
        } else if (decision == SyncDecision.PUSH) {
            store.push(uid, username, local.getPoints(), local.getPointsUpdatedAt());
        }
        boolean nameDone = nameSync == UsernameSync.PULL
                || preferences.setSyncedUsername(savedName, savedName);
        boolean pointsDone = next == local || repository.replaceIfUnchanged(local, next);
        return nameDone && pointsDone;
    }
}
