package com.islamyolu.app.ui;

import android.content.DialogInterface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.view.ViewCompat;

import com.islamyolu.app.R;

/**
 * Uygulamanın ortak bilgi/soru penceresi: ikon, başlık, açıklama ve bir ya da iki düğme.
 * Ekran dönünce kaybolmaz; cevap Fragment Result ile ({@link #RESULT_ACCEPTED}) iletilir.
 */
public class MessageSheetFragment extends ExpandedSheetFragment {

    public static final String RESULT_ACCEPTED = "accepted";

    private static final String ARG_KEY = "requestKey";
    private static final String ARG_ICON = "icon";
    private static final String ARG_TITLE = "title";
    private static final String ARG_MESSAGE = "message";
    private static final String ARG_PRIMARY = "primary";
    private static final String ARG_SECONDARY = "secondary";

    /** @param secondary ikinci düğme; yoksa 0 */
    @NonNull
    public static Bundle args(@NonNull String requestKey, @DrawableRes int icon, @StringRes int title,
                              @NonNull String message, @StringRes int primary, @StringRes int secondary) {
        Bundle args = new Bundle();
        args.putString(ARG_KEY, requestKey);
        args.putInt(ARG_ICON, icon);
        args.putInt(ARG_TITLE, title);
        args.putString(ARG_MESSAGE, message);
        args.putInt(ARG_PRIMARY, primary);
        args.putInt(ARG_SECONDARY, secondary);
        return args;
    }

    @NonNull
    public static MessageSheetFragment newInstance(@NonNull Bundle args) {
        MessageSheetFragment fragment = new MessageSheetFragment();
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_message, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Bundle args = requireArguments();
        ((ImageView) view.findViewById(R.id.sheetIcon)).setImageResource(args.getInt(ARG_ICON));
        TextView title = view.findViewById(R.id.sheetTitle);
        title.setText(args.getInt(ARG_TITLE));
        ViewCompat.setAccessibilityHeading(title, true);
        ((TextView) view.findViewById(R.id.sheetMessage)).setText(args.getString(ARG_MESSAGE));
        Button primary = view.findViewById(R.id.sheetPrimary);
        primary.setText(args.getInt(ARG_PRIMARY));
        primary.setOnClickListener(v -> answer(true));
        Button secondary = view.findViewById(R.id.sheetSecondary);
        if (args.getInt(ARG_SECONDARY) == 0) {
            secondary.setVisibility(View.GONE);
        } else {
            secondary.setText(args.getInt(ARG_SECONDARY));
            secondary.setOnClickListener(v -> answer(false));
        }
    }

    @Override
    public void onCancel(@NonNull DialogInterface dialog) {
        super.onCancel(dialog);
        sendResult(false);
    }

    private void answer(boolean accepted) {
        dismiss();
        sendResult(accepted);
    }

    private void sendResult(boolean accepted) {
        Bundle result = new Bundle();
        result.putBoolean(RESULT_ACCEPTED, accepted);
        getParentFragmentManager().setFragmentResult(
                requireArguments().getString(ARG_KEY, ""), result);
    }
}
