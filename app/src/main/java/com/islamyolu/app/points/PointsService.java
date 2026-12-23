package com.islamyolu.app.points;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;

import com.islamyolu.app.IslamYoluApplication;
import com.islamyolu.app.account.UserAccountRepository;

/**
 * Puan (altın) işlemlerinin tek giriş noktası. Bütün ekranlar puanı bu servis üzerinden
 * okur, kazanır ve harcar; miktarlar {@link PointsRule} içinde tanımlıdır.
 * <p>
 * Saklama, eşitleme ve sınır kontrolleri {@link UserAccountRepository}'dedir; bu servis
 * kuralların doğru yönde kullanılmasını (kazanım kuralıyla harcama yapılamaz) ve harcamanın
 * tek adımda yapılmasını sağlar. Uygulama sınıfında tek örnek tutulur.
 */
public final class PointsService {

    private final UserAccountRepository repository;

    public PointsService(@NonNull UserAccountRepository repository) {
        this.repository = repository;
    }

    @NonNull
    public static PointsService from(@NonNull Context context) {
        return IslamYoluApplication.from(context).getPointsService();
    }

    /** Güncel bakiye. */
    public int balance() {
        return repository.getPoints();
    }

    /** Bakiye değişikliklerini (oyun, buluttan eşitleme, giriş/çıkış) gözlemlemek için. */
    @NonNull
    public LiveData<Integer> observeBalance() {
        return repository.observePoints();
    }

    /**
     * Kazanım kuralını uygular.
     *
     * @return eklenen puan
     */
    public int earn(@NonNull PointsRule rule) {
        return earn(rule, 1);
    }

    /**
     * Çarpanlı kazanım (ör. kelime oyununda kalan harf sayısı). Çarpan 0 ise puan eklenmez.
     *
     * @return eklenen puan
     */
    public int earn(@NonNull PointsRule rule, int multiplier) {
        requireKind(rule, PointsRule.Kind.EARN);
        int amount = rule.amount(multiplier);
        if (amount > 0) {
            repository.addPoints(amount);
        }
        return amount;
    }

    /** Bakiye yeterliyse harcama kuralını uygular; yetmezse puana dokunmaz. */
    public boolean trySpend(@NonNull PointsRule rule) {
        return trySpend(rule, 1);
    }

    /** Çarpanlı harcama (ör. yanlış cevaptan sonra artan devam ücreti). */
    public boolean trySpend(@NonNull PointsRule rule, int multiplier) {
        requireKind(rule, PointsRule.Kind.SPEND);
        int amount = rule.amount(multiplier);
        return amount == 0 || repository.trySpend(amount);
    }

    /** Harcamaya yetecek puan var mı (yalnızca arayüzde göstermek için; harcama trySpend ile). */
    public boolean canAfford(@NonNull PointsRule rule, int multiplier) {
        requireKind(rule, PointsRule.Kind.SPEND);
        return balance() >= rule.amount(multiplier);
    }

    private static void requireKind(@NonNull PointsRule rule, @NonNull PointsRule.Kind kind) {
        if (rule.getKind() != kind) {
            throw new IllegalArgumentException(rule + " bir " + kind + " kuralı değil");
        }
    }
}
