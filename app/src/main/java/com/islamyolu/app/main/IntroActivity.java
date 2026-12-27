package com.islamyolu.app.main;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;

import com.islamyolu.app.R;
import com.islamyolu.app.preferences.AppPreferences;
import com.islamyolu.app.theme.SystemBars;
import com.tbuonomo.viewpagerdotsindicator.WormDotsIndicator;

public class IntroActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SystemBars.enablePlainScreen(this);
        super.onCreate(savedInstanceState);

        boolean isIntroCompleted = AppPreferences.from(this).intro().isCompleted();

        if (!isIntroCompleted) {
            // Tanıtım ekranını göster
            setContentView(R.layout.activity_intro);
            // Noktalar ve düğme gezinme çubuğunun altında kalmasın
            SystemBars.padScreenWithKeyboard(findViewById(R.id.introRoot));

            ViewPager2 viewPager = findViewById(R.id.viewPager);
            WormDotsIndicator wormDotsIndicator = findViewById(R.id.wormDotsIndicator);
            IntroPagerAdapter adapter = new IntroPagerAdapter(this);

            adapter.addFragment(IntroFragment.newInstance(getString(R.string.intro_1), getString(R.string.intro_1_desc), R.drawable.intro_1));
            adapter.addFragment(IntroFragment.newInstance(getString(R.string.intro_2), getString(R.string.intro_2_desc), R.drawable.intro_2));
            adapter.addFragment(IntroFragment.newInstance(getString(R.string.intro_3), getString(R.string.intro_3_desc), R.drawable.intro_3));
            adapter.addFragment(IntroFragment.newInstance(getString(R.string.intro_4), getString(R.string.intro_4_desc), R.drawable.intro_4));
            adapter.addFragment(IntroFragment.newInstance(getString(R.string.intro_5), getString(R.string.intro_5_desc), R.drawable.intro_5));
            adapter.addFragment(IntroFragment.newInstance(getString(R.string.intro_6), getString(R.string.intro_6_desc), R.drawable.intro_6));

            viewPager.setAdapter(adapter);
            wormDotsIndicator.attachTo(viewPager);

            View startButton = findViewById(R.id.introStartButton);
            startButton.setOnClickListener(v -> {
                AppPreferences.from(this).intro().setCompleted();
                openMain();
            });
            viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
                @Override
                public void onPageSelected(int position) {
                    boolean last = position == adapter.getItemCount() - 1;
                    startButton.setVisibility(last ? View.VISIBLE : View.INVISIBLE);
                }
            });
        } else {
            // Tanıtım tamamlandıysa doğrudan MainActivity'ye geç
            openMain();
        }
    }

    /** Şehir seçimi ve giriş önerisi MainActivity açılışında yapılır (StartupSteps). */
    private void openMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}


