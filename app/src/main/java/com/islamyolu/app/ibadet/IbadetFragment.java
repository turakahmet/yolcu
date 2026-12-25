package com.islamyolu.app.ibadet;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.islamyolu.app.ui.GridColumns;
import com.islamyolu.app.databinding.FragmentIbadetBinding;
import com.islamyolu.app.ibadet.content.IbadetContent;
import com.islamyolu.app.ibadet.content.IbadetRepository;
import com.islamyolu.app.sound.AppSound;
import com.islamyolu.app.sound.SoundManager;

/** İbadet bölümü: 40 Hadis ve konu kartları. Yazılar {@link IbadetRepository}'den gelir. */
public class IbadetFragment extends Fragment implements IbadetHomeAdapter.Listener {

    private FragmentIbadetBinding binding;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentIbadetBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SoundManager.from(requireContext()).play(AppSound.COMMON_BUTTON);

        IbadetHomeAdapter adapter = new IbadetHomeAdapter(this);
        // Ekran dönünce kaydırma konumu, içerik geldikten sonra geri yüklenir
        adapter.setStateRestorationPolicy(RecyclerView.Adapter.StateRestorationPolicy.PREVENT_WHEN_EMPTY);
        GridLayoutManager manager = new GridLayoutManager(requireContext(), 2);
        manager.setSpanSizeLookup(adapter.spans(2));
        binding.recyclerViewIbadet.setLayoutManager(manager);
        binding.recyclerViewIbadet.setAdapter(adapter);
        GridColumns.follow(binding.recyclerViewIbadet, manager,
                width -> width >= 600 ? 3 : 2,
                columns -> manager.setSpanSizeLookup(adapter.spans(columns)));

        IbadetRepository.observe(requireContext()).observe(getViewLifecycleOwner(), content -> {
            binding.loadingIbadetFragment.setVisibility(View.GONE);
            adapter.setContent(content);
        });
    }

    @Override
    public void onHadithsClick() {
        open(new Intent(requireContext(), KirkHadisActivity.class));
    }

    @Override
    public void onTopicClick(@NonNull IbadetContent.Topic topic) {
        open(IbadetTopicActivity.topicIntent(requireContext(), topic.id));
    }

    private void open(Intent intent) {
        SoundManager.from(requireContext()).play(AppSound.COMMON_BUTTON);
        startActivity(intent);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
