package com.islamyolu.app.zekat;

import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;

import androidx.annotation.NonNull;

/** Tutar yazılırken binlik noktaları koyar; klavyedeki nokta tuşu da ondalık virgül sayılır. */
final class AmountWatcher implements TextWatcher {

    private final EditText field;
    private final Runnable onChange;
    private int typedDot = -1;
    private boolean editing;

    private AmountWatcher(EditText field, Runnable onChange) {
        this.field = field;
        this.onChange = onChange;
    }

    static void attach(@NonNull EditText field, @NonNull Runnable onChange) {
        field.addTextChangedListener(new AmountWatcher(field, onChange));
    }

    @Override
    public void beforeTextChanged(CharSequence s, int start, int count, int after) {
    }

    @Override
    public void onTextChanged(CharSequence s, int start, int before, int count) {
        if (!editing) {
            typedDot = before == 0 && count == 1 && s.charAt(start) == '.' ? start : -1;
        }
    }

    @Override
    public void afterTextChanged(Editable s) {
        if (editing) {
            return;
        }
        StringBuilder raw = new StringBuilder(s);
        if (typedDot >= 0 && typedDot < raw.length()) {
            raw.setCharAt(typedDot, ',');
        }
        String grouped = ZekatNumbers.regroup(raw.toString());
        if (!grouped.contentEquals(s)) {
            // İmlecin sağındaki karakter sayısı korunur
            int fromEnd = s.length() - Math.max(0, field.getSelectionEnd());
            editing = true;
            s.replace(0, s.length(), grouped);
            editing = false;
            field.setSelection(Math.max(0, Math.min(field.length(), field.length() - fromEnd)));
        }
        onChange.run();
    }
}
