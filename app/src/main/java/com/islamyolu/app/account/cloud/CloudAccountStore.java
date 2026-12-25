package com.islamyolu.app.account.cloud;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Source;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Firestore users/{uid} belgesinin okunup yazılması. Tüm metotlar engelleyicidir ve yalnızca
 * arka plan thread'inden (WorkManager, hesap servisi) çağrılır.
 * <p>
 * Kurallar (firebase/firestore.rules): kullanıcı yalnızca kendi belgesine erişir, belge ilk
 * oluşturulurken puan {@link com.islamyolu.app.account.PointsMath#DEFAULT_POINTS} olmalıdır.
 */
public final class CloudAccountStore {

    private static final String COLLECTION_USERS = "users";
    /** Tek bir ağ işleminin en uzun süresi; aşılırsa işlem hata sayılır ve sonra yeniden denenir. */
    private static final long TIMEOUT_SECONDS = 20;

    private final FirebaseFirestore firestore;

    public CloudAccountStore(@NonNull FirebaseFirestore firestore) {
        this.firestore = firestore;
    }

    /** Sunucudaki belge; yoksa null. Önbellek kullanılmaz (girişte güncel puan gerekir). */
    @WorkerThread
    @Nullable
    public CloudUser fetch(@NonNull String uid) throws CloudException {
        DocumentSnapshot snapshot = await(doc(uid).get(Source.SERVER));
        if (!snapshot.exists()) {
            return null;
        }
        Long points = snapshot.getLong(CloudUser.FIELD_POINTS);
        Long updatedAt = snapshot.getLong(CloudUser.FIELD_POINTS_UPDATED_AT);
        if (points == null || updatedAt == null) {
            throw new CloudException("Bulut belgesi eksik alan içeriyor");
        }
        return new CloudUser(snapshot.getString(CloudUser.FIELD_USERNAME),
                (int) Math.max(0, Math.min(Integer.MAX_VALUE, points)), updatedAt,
                uid.equals(snapshot.getString(CloudUser.FIELD_UID)));
    }

    /** İlk girişte belgeyi başlangıç puanıyla oluşturur. */
    @WorkerThread
    @NonNull
    public CloudUser create(@NonNull String uid, @NonNull String username, int initialPoints,
                            long now) throws CloudException {
        Map<String, Object> data = new HashMap<>();
        data.put(CloudUser.FIELD_UID, uid);
        data.put(CloudUser.FIELD_USERNAME, username);
        data.put(CloudUser.FIELD_POINTS, initialPoints);
        data.put(CloudUser.FIELD_POINTS_UPDATED_AT, now);
        data.put(CloudUser.FIELD_CREATED_AT, FieldValue.serverTimestamp());
        data.put(CloudUser.FIELD_UPDATED_AT, FieldValue.serverTimestamp());
        await(doc(uid).set(data));
        return new CloudUser(username, initialPoints, now, true);
    }

    /** Cihazdaki puanı ve kullanıcı adını buluta yazar; ad null ise buluttaki ada dokunulmaz. */
    @WorkerThread
    public void push(@NonNull String uid, @Nullable String username, int points,
                     long pointsUpdatedAt) throws CloudException {
        Map<String, Object> data = new HashMap<>();
        // Eski belgelerde (uid alanı eklenmeden önce açılanlar) ilk eşitlemede alan tamamlanır
        data.put(CloudUser.FIELD_UID, uid);
        if (username != null) {
            data.put(CloudUser.FIELD_USERNAME, username);
        }
        data.put(CloudUser.FIELD_POINTS, points);
        data.put(CloudUser.FIELD_POINTS_UPDATED_AT, pointsUpdatedAt);
        data.put(CloudUser.FIELD_UPDATED_AT, FieldValue.serverTimestamp());
        await(doc(uid).update(data));
    }

    /** Yalnızca kullanıcı adını yazar; puana dokunmaz. */
    @WorkerThread
    public void pushUsername(@NonNull String uid, @NonNull String username) throws CloudException {
        Map<String, Object> data = new HashMap<>();
        data.put(CloudUser.FIELD_UID, uid);
        data.put(CloudUser.FIELD_USERNAME, username);
        data.put(CloudUser.FIELD_UPDATED_AT, FieldValue.serverTimestamp());
        await(doc(uid).update(data));
    }

    /** Hesap silinirken belgeyi kaldırır (belge yoksa da başarılı sayılır). */
    @WorkerThread
    public void delete(@NonNull String uid) throws CloudException {
        await(doc(uid).delete());
    }

    @NonNull
    private DocumentReference doc(@NonNull String uid) {
        return firestore.collection(COLLECTION_USERS).document(uid);
    }

    private static <T> T await(@NonNull Task<T> task) throws CloudException {
        try {
            return Tasks.await(task, TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            throw new CloudException("Firestore işlemi başarısız", cause);
        } catch (TimeoutException e) {
            throw new CloudException("Firestore işlemi zaman aşımına uğradı", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new CloudException("Firestore işlemi kesildi", e);
        }
    }

    /** Bulut işlemi hatası; çağıran yeniden denemeye veya kullanıcıya bildirmeye karar verir. */
    public static final class CloudException extends Exception {
        CloudException(@NonNull String message) {
            super(message);
        }

        CloudException(@NonNull String message, @NonNull Throwable cause) {
            super(message, cause);
        }
    }
}
