package com.islamyolu.app.Rozet;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.islamyolu.app.R;
import com.islamyolu.app.Service.BadgeService;
import com.islamyolu.app.home.HomeFragment;
import com.islamyolu.app.sound.AppSound;
import com.islamyolu.app.sound.SoundManager;

/** Rozetler ekranı. */
public class RozetFragment extends Fragment {

    private static final String STATE_FILTER = "badgeFilter";
    private static final String TAG_SHEET = "badgeSheet";
    private static final int WIDE_DP = 600;
    private static final int NARROW_DP = 280;

    private BadgeShelf.Filter filter = BadgeShelf.Filter.ALL;
    private BadgeListAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_rozet, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SoundManager.from(requireContext()).play(AppSound.COMMON_BUTTON);
        if (savedInstanceState != null) {
            filter = BadgeShelf.Filter.valueOf(savedInstanceState.getString(STATE_FILTER, filter.name()));
        }
        adapter = new BadgeListAdapter(new BadgeService(requireContext()), filter, this::open, f -> filter = f);
        RecyclerView list = view.findViewById(R.id.badgeList);
        GridLayoutManager manager = new GridLayoutManager(requireContext(), 1);
        manager.setSpanSizeLookup(adapter.spans());
        list.setLayoutManager(manager);
        list.setAdapter(adapter);
        list.setItemAnimator(null);
        followWidth(list, manager);

        getChildFragmentManager().setFragmentResultListener(BadgeSheet.REQUEST_PLAY, getViewLifecycleOwner(),
                (key, result) -> play(BadgeGroup.valueOf(result.getString(BadgeSheet.RESULT_GROUP))));
    }

    /** Sütunlar pencerenin gerçek genişliğine göre belirlenir (tablet, bölünmüş ekran, katlama). */
    private void followWidth(RecyclerView list, GridLayoutManager manager) {
        int[] last = {-1};
        list.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            int width = Math.round((r - l) / v.getResources().getDisplayMetrics().density);
            int size = width >= WIDE_DP ? 2 : width < NARROW_DP ? 0 : 1;
            if (width > 0 && size != last[0]) {
                last[0] = size;
                v.post(() -> {
                    int span = size == 2 ? BadgeListAdapter.WIDE_SPAN : 1;
                    manager.setSpanCount(span);
                    adapter.setLayout(span, size == 0);
                });
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        // Oyundan dönünce yeni rozetler görünsün
        adapter.refresh();
    }

    private void open(BadgeType badge) {
        if (!getChildFragmentManager().isStateSaved()
                && getChildFragmentManager().findFragmentByTag(TAG_SHEET) == null) {
            SoundManager.from(requireContext()).play(AppSound.COMMON_BUTTON);
            BadgeSheet.newInstance(badge).show(getChildFragmentManager(), TAG_SHEET);
        }
    }

    private void play(BadgeGroup group) {
        NavController navController = NavHostFragment.findNavController(this);
        navController.navigate(R.id.nav_home, HomeFragment.openGame(group), new NavOptions.Builder()
                .setLaunchSingleTop(true)
                .setPopUpTo(navController.getGraph().getStartDestinationId(), false)
                .build());
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_FILTER, filter.name());
    }
}
