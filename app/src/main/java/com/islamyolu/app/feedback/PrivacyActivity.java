package com.islamyolu.app.feedback;

import android.os.Bundle;
import android.text.method.LinkMovementMethod;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;

import com.islamyolu.app.R;
import com.islamyolu.app.theme.SystemBars;

/** Gizlilik politikası; metin web sayfasındakiyle aynıdır (strings_privacy.xml). */
public class PrivacyActivity extends AppCompatActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        SystemBars.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.privacy_form);
        SystemBars.padHeader(findViewById(R.id.privacyToolbar));
        SystemBars.padContent(findViewById(R.id.privacyContent));
        findViewById(R.id.privacyBack).setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        ViewCompat.setAccessibilityHeading(findViewById(R.id.privacyHeader), true);
        // Metindeki bağlantılar (hesap silme sayfası, e-posta, hizmet politikaları) açılabilsin
        ((TextView) findViewById(R.id.privacyText)).setMovementMethod(LinkMovementMethod.getInstance());
    }
}
