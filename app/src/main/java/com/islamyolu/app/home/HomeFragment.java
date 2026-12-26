package com.islamyolu.app.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;

import com.islamyolu.app.R;
import com.islamyolu.app.Rozet.BadgeGroup;
import com.islamyolu.app.Service.NetworkServiceUtil;
import com.islamyolu.app.databinding.FragmentHomeBinding;
import com.islamyolu.app.points.PointsService;
import com.islamyolu.app.preferences.AppPreferences;
import com.islamyolu.app.preferences.GamePreferences;
import com.islamyolu.app.sound.AppSound;
import com.islamyolu.app.sound.SoundManager;
import com.islamyolu.app.ui.GridColumns;
import com.islamyolu.app.ui.MessageSheetFragment;

/** Yarışma menüsü. */
public class HomeFragment extends Fragment {

    private static final String REQUEST_NETWORK = "contestNetwork";
    private static final String STATE_PENDING = "contestPending";
    private static final String TAG_SHEET = "contestSheet";
    private static final String ARG_OPEN = "openGame";
    private static final int MIN_TWO_COLUMN_DP = 280;
    private static final int WIDE_DP = 600;

    private FragmentHomeBinding binding;
    private ContestAdapter adapter;
    /** İnternet olmadığı için açılamayan oyun; "Yeniden dene" bununla sürer */
    @Nullable
    private ContestGame pending;

    /** Menüyle birlikte bu yarışmayı da açan bağımsız değişkenler */
    @NonNull
    public static Bundle openGame(@NonNull BadgeGroup group) {
        Bundle args = new Bundle();
        args.putString(ARG_OPEN, group.name());
        return args;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SoundManager.from(requireContext()).play(AppSound.COMMON_BUTTON);
        String saved = savedInstanceState != null ? savedInstanceState.getString(STATE_PENDING) : null;
        pending = saved != null ? ContestGame.valueOf(saved) : pending;

        GamePreferences prefs = AppPreferences.from(requireContext()).game();
        adapter = new ContestAdapter(game -> prefs.getJoinCount(game.countKey), this::play);
        GridLayoutManager manager = new GridLayoutManager(requireContext(), 2);
        manager.setSpanSizeLookup(adapter.spans(2));
        binding.contestList.setLayoutManager(manager);
        binding.contestList.setAdapter(adapter);
        // Yenilenen kart yanıp sönmesin
        binding.contestList.setItemAnimator(null);
        GridColumns.follow(binding.contestList, manager,
                width -> width >= WIDE_DP ? 4 : width >= MIN_TWO_COLUMN_DP ? 2 : 1,
                columns -> manager.setSpanSizeLookup(adapter.spans(columns)));

        PointsService points = PointsService.from(requireContext());
        points.observeBalance().observe(getViewLifecycleOwner(),
                balance -> adapter.setPoints(balance != null ? balance : points.balance()));

        getChildFragmentManager().setFragmentResultListener(REQUEST_NETWORK, getViewLifecycleOwner(),
                (key, result) -> {
                    ContestGame game = pending;
                    pending = null;
                    if (game != null && result.getBoolean(MessageSheetFragment.RESULT_ACCEPTED)) {
                        // Kapanan pencerenin yerine yenisi açılabilsin
                        binding.getRoot().post(() -> {
                            if (binding != null) {
                                play(game);
                            }
                        });
                    }
                });
    }

    @Override
    public void onResume() {
        super.onResume();
        adapter.refreshJoins();
        openRequested();
    }

    /** Rozetten gelindiyse yarışma bir kez açılır; oyundan dönünce yinelenmez. */
    private void openRequested() {
        String game = getArguments() != null ? getArguments().getString(ARG_OPEN) : null;
        if (game != null) {
            getArguments().remove(ARG_OPEN);
            play(ContestGame.of(BadgeGroup.valueOf(game)));
        }
    }

    private void play(ContestGame game) {
        if (!NetworkServiceUtil.isConnected(requireContext())) {
            pending = game;
            show(MessageSheetFragment.newInstance(MessageSheetFragment.args(REQUEST_NETWORK,
                    R.drawable.baseline_wifi_off_24, R.string.contest_offline_title,
                    getString(R.string.contest_offline_message), R.string.game_retry,
                    R.string.location_off_decline)));
        } else if (game.category != null) {
            SoundManager.from(requireContext()).play(AppSound.COMMON_BUTTON);
            show(ContestSettingsSheet.newInstance(game));
        } else {
            ContestLauncher.start(requireContext(), game);
        }
    }

    private void show(DialogFragment sheet) {
        Fragment open = getChildFragmentManager().findFragmentByTag(TAG_SHEET);
        if (!getChildFragmentManager().isStateSaved() && (open == null || open.isRemoving())) {
            sheet.show(getChildFragmentManager(), TAG_SHEET);
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (pending != null) {
            outState.putString(STATE_PENDING, pending.name());
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
