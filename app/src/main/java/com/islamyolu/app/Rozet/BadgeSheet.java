package com.islamyolu.app.Rozet;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.islamyolu.app.R;
import com.islamyolu.app.Service.BadgeService;
import com.islamyolu.app.Utils.ImageSharer;
import com.islamyolu.app.home.ContestGame;
import com.islamyolu.app.ui.ExpandedSheetFragment;

/** Rozetin hedefi ve durumu; kazanılan paylaşılır, kazanılmayandan yarışmaya gidilir. */
public class BadgeSheet extends ExpandedSheetFragment {

    static final String REQUEST_PLAY = "badgePlay";
    static final String RESULT_GROUP = "group";
    private static final String ARG_BADGE = "badge";

    @NonNull
    static BadgeSheet newInstance(@NonNull BadgeType badge) {
        Bundle args = new Bundle();
        args.putString(ARG_BADGE, badge.name());
        BadgeSheet sheet = new BadgeSheet();
        sheet.setArguments(args);
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_badge, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Context context = requireContext();
        BadgeType badge = BadgeType.valueOf(requireArguments().getString(ARG_BADGE));
        BadgeService service = new BadgeService(context);
        boolean earned = service.isEarned(badge);
        ((ImageView) view.findViewById(R.id.badgeImage)).setImageDrawable(new BadgeDrawable(context, badge, earned));
        ((TextView) view.findViewById(R.id.badgeName)).setText(badge.fullName(context));
        ((TextView) view.findViewById(R.id.badgeGoal)).setText(badge.goal(context, earned));
        view.findViewById(R.id.badgeEarned).setVisibility(earned ? View.VISIBLE : View.GONE);

        view.findViewById(R.id.badgeJoins).setVisibility(badge.countsJoins() && !earned ? View.VISIBLE : View.GONE);
        int joins = Math.min(service.joins(badge.group), ContestGame.BADGE_JOINS);
        ((TextView) view.findViewById(R.id.badgeJoinsText)).setText(
                getString(R.string.badge_section_count, joins, ContestGame.BADGE_JOINS));
        LinearProgressIndicator progress = view.findViewById(R.id.badgeJoinsProgress);
        progress.setMax(ContestGame.BADGE_JOINS);
        progress.setProgressCompat(joins, false);

        MaterialButton play = view.findViewById(R.id.badgePlay);
        play.setVisibility(earned ? View.GONE : View.VISIBLE);
        play.setOnClickListener(v -> {
            Bundle result = new Bundle();
            result.putString(RESULT_GROUP, badge.group.name());
            getParentFragmentManager().setFragmentResult(REQUEST_PLAY, result);
            dismissAllowingStateLoss();
        });
        MaterialButton share = view.findViewById(R.id.badgeShare);
        share.setVisibility(earned ? View.VISIBLE : View.GONE);
        share.setOnClickListener(v -> share(badge));
    }

    private void share(BadgeType badge) {
        Context context = requireContext();
        View card = getLayoutInflater().inflate(R.layout.view_badge_share, null);
        ((ImageView) card.findViewById(R.id.badgeImage)).setImageDrawable(new BadgeDrawable(context, badge, true));
        ((TextView) card.findViewById(R.id.badgeName)).setText(badge.fullName(context));
        ((TextView) card.findViewById(R.id.badgeGoal)).setText(badge.goal(context, true));
        ImageSharer.share(context, card);
    }
}
