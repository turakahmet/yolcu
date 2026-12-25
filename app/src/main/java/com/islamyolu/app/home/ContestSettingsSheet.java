package com.islamyolu.app.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.islamyolu.app.R;
import com.islamyolu.app.preferences.AppPreferences;
import com.islamyolu.app.ui.ExpandedSheetFragment;

/** Konu yarışmasından önce süre ve seviye seçimi. */
public class ContestSettingsSheet extends ExpandedSheetFragment {

    private static final String ARG_GAME = "game";

    @NonNull
    static ContestSettingsSheet newInstance(@NonNull ContestGame game) {
        Bundle args = new Bundle();
        args.putString(ARG_GAME, game.name());
        ContestSettingsSheet sheet = new ContestSettingsSheet();
        sheet.setArguments(args);
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_contest_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        ContestGame game = ContestGame.valueOf(requireArguments().getString(ARG_GAME));
        ImageView image = view.findViewById(R.id.contestSettingsImage);
        Glide.with(this).load(game.image).into(image);
        ((TextView) view.findViewById(R.id.contestSettingsTitle)).setText(game.title);
        int left = ContestGame.joinsLeft(
                AppPreferences.from(requireContext()).game().getJoinCount(game.countKey));
        TextView badge = view.findViewById(R.id.contestSettingsBadge);
        badge.setText(left == 0 ? getString(R.string.contest_badge_earned)
                : getResources().getQuantityString(R.plurals.contest_badge_note, left, left));

        RadioGroup duration = view.findViewById(R.id.contestDuration);
        RadioGroup level = view.findViewById(R.id.contestLevel);
        view.findViewById(R.id.contestStart).setOnClickListener(v -> {
            int checked = duration.getCheckedRadioButtonId();
            int seconds = checked == R.id.contestDuration3 ? 180 : checked == R.id.contestDuration2 ? 120 : 60;
            int hard = level.getCheckedRadioButtonId() == R.id.contestLevelHard ? 1 : 0;
            v.setEnabled(false);
            ContestLauncher.startCategory(requireContext(), game, seconds, hard);
            dismissAllowingStateLoss();
        });
    }
}
