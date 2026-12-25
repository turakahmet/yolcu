package com.islamyolu.app.zekat;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;

import com.islamyolu.app.R;
import com.islamyolu.app.ui.ExpandedSheetFragment;

/** Kaydın işlemleri; seçilen işlem Fragment Result ile iletilir. */
public class ZekatActionsSheet extends ExpandedSheetFragment {

    enum Action {
        PDF(R.drawable.ic_zekat_pdf, R.string.zekat_action_pdf, R.string.zekat_action_pdf_text),
        SHARE_RESULT(R.drawable.baseline_share_24, R.string.zekat_action_share, R.string.zekat_action_share_text),
        SHARE_ALL(R.drawable.baseline_share_24, R.string.zekat_action_share_all, R.string.zekat_action_share_all_text),
        COPY(R.drawable.ic_zekat_copy, R.string.zekat_action_copy, R.string.zekat_action_copy_text),
        BACKUP(R.drawable.ic_zekat_backup, R.string.zekat_action_backup, R.string.zekat_action_backup_text),
        RENAME(R.drawable.baseline_edit_24, R.string.zekat_rename, 0),
        DELETE(R.drawable.baseline_delete_24, R.string.zekat_action_delete, 0);

        @DrawableRes
        final int icon;
        @StringRes
        final int title;
        @StringRes
        final int text;

        Action(@DrawableRes int icon, @StringRes int title, @StringRes int text) {
            this.icon = icon;
            this.title = title;
            this.text = text;
        }
    }

    static final String TAG = "zekatActions";
    static final String REQUEST = "zekatAction";
    static final String RESULT_ACTION = "action";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_zekat_actions, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        LinearLayout rows = view.findViewById(R.id.zekatActions);
        for (Action action : Action.values()) {
            View row = LayoutInflater.from(rows.getContext()).inflate(R.layout.item_zekat_action, rows, false);
            TextView title = row.findViewById(R.id.zekatActionTitle);
            title.setText(action.title);
            TextView text = row.findViewById(R.id.zekatActionText);
            text.setVisibility(action.text == 0 ? View.GONE : View.VISIBLE);
            if (action.text != 0) {
                text.setText(action.text);
            }
            ImageView icon = row.findViewById(R.id.zekatActionIcon);
            icon.setImageResource(action.icon);
            if (action == Action.DELETE) {
                int red = ContextCompat.getColor(requireContext(), R.color.color_error);
                title.setTextColor(red);
                ImageViewCompat.setImageTintList(icon, android.content.res.ColorStateList.valueOf(red));
            }
            row.setOnClickListener(v -> {
                Bundle result = new Bundle();
                result.putString(RESULT_ACTION, action.name());
                getParentFragmentManager().setFragmentResult(REQUEST, result);
                dismiss();
            });
            rows.addView(row);
        }
    }
}
