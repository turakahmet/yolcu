package com.islamyolu.app.zekat;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;

import com.islamyolu.app.R;
import com.islamyolu.app.theme.SystemBars;

/** Zekât rehberi: verilerin nerede tutulduğu, hesabın adımları ve merak edilenler. */
public class ZekatGuideActivity extends AppCompatActivity {

    private static final String STATE_OPEN = "open";
    private boolean[] open;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        SystemBars.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_zekat_guide);
        SystemBars.padHeader(findViewById(R.id.zekatHeader));
        SystemBars.padContent(findViewById(R.id.zekatGuideContent));
        findViewById(R.id.zekatBack).setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        ViewCompat.setAccessibilityHeading(findViewById(R.id.zekatTitle), true);

        LinearLayout steps = findViewById(R.id.zekatSteps);
        String[] stepTexts = getResources().getStringArray(R.array.zekat_steps);
        for (int i = 0; i < stepTexts.length; i++) {
            View row = LayoutInflater.from(this).inflate(R.layout.item_zekat_step, steps, false);
            ((TextView) row.findViewById(R.id.zekatStepNumber)).setText(String.valueOf(i + 1));
            ((TextView) row.findViewById(R.id.zekatStepText)).setText(stepTexts[i]);
            steps.addView(row);
        }

        LinearLayout faq = findViewById(R.id.zekatFaq);
        String[] questions = getResources().getStringArray(R.array.zekat_questions);
        String[] answers = getResources().getStringArray(R.array.zekat_answers);
        boolean[] saved = savedInstanceState == null ? null : savedInstanceState.getBooleanArray(STATE_OPEN);
        open = saved != null && saved.length == questions.length ? saved : new boolean[questions.length];
        for (int i = 0; i < questions.length; i++) {
            View row = LayoutInflater.from(this).inflate(R.layout.item_zekat_question, faq, false);
            ((TextView) row.findViewById(R.id.zekatQuestion)).setText(questions[i]);
            ((TextView) row.findViewById(R.id.zekatAnswer)).setText(answers[i]);
            int index = i;
            row.setOnClickListener(v -> {
                open[index] = !open[index];
                expand(row, open[index]);
            });
            expand(row, open[i]);
            faq.addView(row);
        }
    }

    private void expand(View row, boolean expanded) {
        row.findViewById(R.id.zekatAnswer).setVisibility(expanded ? View.VISIBLE : View.GONE);
        row.findViewById(R.id.zekatArrow).setRotation(expanded ? 180 : 0);
        ViewCompat.setStateDescription(row,
                getString(expanded ? R.string.zekat_state_open : R.string.zekat_state_closed));
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBooleanArray(STATE_OPEN, open);
    }
}
