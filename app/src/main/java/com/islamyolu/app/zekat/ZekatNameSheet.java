package com.islamyolu.app.zekat;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.islamyolu.app.R;

/** Yeni kaydın adı ya da ad değiştirme. Ad, Fragment Result ile iletilir. */
public class ZekatNameSheet extends ZekatInputSheet {

    static final String REQUEST = "zekatName";
    static final String RESULT_NAME = "name";
    private static final String ARG_NAME = "current";

    /** @param current değiştirilecek ad; yeni kayıtta null */
    @NonNull
    static ZekatNameSheet newInstance(@Nullable String current) {
        Bundle args = new Bundle();
        args.putString(ARG_NAME, current);
        ZekatNameSheet sheet = new ZekatNameSheet();
        sheet.setArguments(args);
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_zekat_name, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        String current = requireArguments().getString(ARG_NAME);
        ((TextView) view.findViewById(R.id.zekatNameTitle))
                .setText(current == null ? R.string.zekat_new_record : R.string.zekat_rename);
        EditText field = view.findViewById(R.id.zekatNameField);
        if (savedInstanceState == null && current != null) {
            field.setText(current);
            field.setSelection(field.length());
        }
        field.setOnEditorActionListener((v, action, event) -> {
            if (action == EditorInfo.IME_ACTION_DONE) {
                submit(field);
                return true;
            }
            return false;
        });
        view.findViewById(R.id.zekatNameSave).setOnClickListener(v -> submit(field));
    }

    private void submit(EditText field) {
        String name = field.getText().toString().trim();
        Bundle result = new Bundle();
        // Ad yazılmadıysa kutuda soluk görünen öneri kullanılır
        result.putString(RESULT_NAME, name.isEmpty() ? getString(R.string.zekat_default_name) : name);
        getParentFragmentManager().setFragmentResult(REQUEST, result);
        dismiss();
    }
}
