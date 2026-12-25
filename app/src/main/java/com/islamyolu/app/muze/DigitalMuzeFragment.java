package com.islamyolu.app.muze;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.islamyolu.app.R;
import com.islamyolu.app.sound.AppSound;
import com.islamyolu.app.sound.SoundManager;
import com.islamyolu.app.ui.GridColumns;

/** Dijital müze: mukaddes emanetlerin listesi. */
public class DigitalMuzeFragment extends Fragment {

    private static final int MIN_TWO_COLUMN_DP = 280;
    private static final int THREE_COLUMN_DP = 560;
    private static final int FOUR_COLUMN_DP = 720;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_muze, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        RecyclerView list = view.findViewById(R.id.museumList);
        DigitalMuzeAdapter adapter = new DigitalMuzeAdapter(this::open);
        GridLayoutManager manager = new GridLayoutManager(requireContext(), 2);
        manager.setSpanSizeLookup(adapter.spans());
        list.setLayoutManager(manager);
        list.setAdapter(adapter);
        list.setItemAnimator(null);
        GridColumns.follow(list, manager, DigitalMuzeFragment::columns, adapter::setColumns);
    }

    private static int columns(int widthDp) {
        return widthDp >= FOUR_COLUMN_DP ? 4 : widthDp >= THREE_COLUMN_DP ? 3 : widthDp >= MIN_TWO_COLUMN_DP ? 2 : 1;
    }

    private void open(MuseumExhibit exhibit) {
        SoundManager.from(requireContext()).play(AppSound.COMMON_BUTTON);
        startActivity(MuzeDetailActivity.intent(requireContext(), exhibit));
    }
}
