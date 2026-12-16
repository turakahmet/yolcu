package com.islamyolu.app.Service;

import com.islamyolu.app.sound.AppSound;
import com.islamyolu.app.sound.SoundManager;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.View;
import android.widget.Button;

import com.islamyolu.app.IslamYoluApplication;
import com.islamyolu.app.R;
import com.islamyolu.app.account.UserAccountRepository;

import java.util.Objects;

/**
 * Oyun ekranlarının altın (puan) işlemleri. Puanın kaynağı Room'daki kullanıcı kaydıdır
 * ({@link UserAccountRepository}); bu sınıf yalnızca oyunlara alışık oldukları arayüzü sunar.
 */
public class GoldService {
    private final UserAccountRepository account;
    private SoundManager sounds;


    public GoldService(Context context) {
        account = IslamYoluApplication.from(context).getUserAccountRepository();
    }

    // Kayıtlı altın miktarını getir
    public int getGoldAmount() {
        return account.getPoints();
    }

    // Altın ekle
    public void addGoldAmount(int goldAmount) {
        account.addPoints(goldAmount);
    }

    // Altın harca (bakiye 0'ın altına inmez)
    public void minusGoldAmount(int goldAmount) {
        account.addPoints(-goldAmount);
    }

    /**
     * Açılışta kullanıcı kaydının arka planda yüklenmesini başlatır. İlk açılışta kayıt
     * başlangıç puanıyla (eski sürümden geçişte mevcut altınla) oluşturulur.
     */
    public void setInitialGoldAmount() {
        // Depo oluşturulduğunda yükleme kendiliğinden başlar; burada ek iş yoktur
    }

    public void yetersizKaynakDialog(Context context) {
        sounds = SoundManager.from(context);
        Dialog mDialog = new Dialog(context);
        mDialog.setContentView(R.layout.yetersiz_kaynak_popup);
        Objects.requireNonNull(mDialog.getWindow()).setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        mDialog.setCancelable(false);
        // Kapat butonunu bul ve tıklama olayını ayarla
        Button closeButton = mDialog.findViewById(R.id.closeButtonYetersizKaynak);
        closeButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                sounds.play(AppSound.COMMON_BUTTON);
                mDialog.dismiss();
            }
        });
        mDialog.show();
    }
}


