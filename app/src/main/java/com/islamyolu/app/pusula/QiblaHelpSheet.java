package com.islamyolu.app.pusula;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;

import com.islamyolu.app.R;
import com.islamyolu.app.ui.ExpandedSheetFragment;

/** "Kıble nasıl bulunur?" penceresi. */
public class QiblaHelpSheet extends ExpandedSheetFragment {

    static final String TAG = "qibla_help";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_qibla_help, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        ViewCompat.setAccessibilityHeading(view.findViewById(R.id.qiblaHelpTitle), true);
        LinearLayout steps = view.findViewById(R.id.qiblaHelpSteps);
        LayoutInflater inflater = LayoutInflater.from(steps.getContext());
        String[] texts = getResources().getStringArray(R.array.qibla_help_steps);
        for (int i = 0; i < texts.length; i++) {
            View row = inflater.inflate(R.layout.item_qibla_help_step, steps, false);
            ((TextView) row.findViewById(R.id.stepNumber)).setText(String.valueOf(i + 1));
            ((TextView) row.findViewById(R.id.stepText)).setText(texts[i]);
            steps.addView(row);
        }
        view.findViewById(R.id.qiblaHelpClose).setOnClickListener(v -> dismiss());
    }
}
