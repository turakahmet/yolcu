package com.islamyolu.app.main;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.islamyolu.app.R;
import com.islamyolu.app.preferences.AppPreferences;
import com.islamyolu.app.profile.Avatar;

import java.util.ArrayList;
import java.util.List;

/**
 * Profil resmi seçme penceresi (alttan açılır). Dokunulan resim yalnızca önizlemede görünür;
 * seçim "Kaydet" ile uygulanır, pencere kapatılırsa eski resim kalır.
 */
public class ProfilePictureDialogFragment extends BottomSheetDialogFragment {

    public interface ProfilePictureDialogListener {
        void onProfilePictureSelected(Avatar avatar);
    }

    private static final String STATE_SELECTED = "selected_avatar";
    /** Geniş pencerede satırda 6, dar pencerede (bölünmüş ekran) 3 resim: gruplar tam satır dolar */
    private static final int COLUMNS_WIDE = 6;
    private static final int COLUMNS_NARROW = 3;
    /** 6 sütunda her resim en az 48dp dokunma alanı kalsın diye gereken pencere genişliği */
    private static final int WIDE_MIN_WINDOW_DP = 328;

    private ProfilePictureDialogListener listener;
    private Avatar selected;
    private ImageView preview;

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        try {
            listener = (ProfilePictureDialogListener) context;
        } catch (ClassCastException e) {
            throw new ClassCastException(context + " must implement ProfilePictureDialogListener");
        }
    }

    @Override
    public int getTheme() {
        return R.style.ThemeOverlay_Yolcu_BottomSheet;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        BottomSheetDialog dialog = (BottomSheetDialog) super.onCreateDialog(savedInstanceState);
        // Yatay ekranda yarım açılıp "Kaydet" görünmez kalmasın
        dialog.getBehavior().setSkipCollapsed(true);
        dialog.getBehavior().setShouldRemoveExpandedCorners(false);
        dialog.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        return dialog;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.dialog_profile_picture, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        String name = savedInstanceState != null
                ? savedInstanceState.getString(STATE_SELECTED)
                : AppPreferences.from(requireContext()).user().getAvatarName(null);
        selected = Avatar.fromName(name);
        preview = view.findViewById(R.id.avatar_preview);
        preview.setImageResource(selected.getResId());

        int columns = getResources().getConfiguration().screenWidthDp >= WIDE_MIN_WINDOW_DP
                ? COLUMNS_WIDE : COLUMNS_NARROW;
        AvatarAdapter adapter = new AvatarAdapter();
        GridLayoutManager layoutManager = new GridLayoutManager(requireContext(), columns);
        layoutManager.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
            @Override
            public int getSpanSize(int position) {
                return adapter.isHeader(position) ? columns : 1;
            }
        });
        RecyclerView list = view.findViewById(R.id.avatar_list);
        list.setLayoutManager(layoutManager);
        list.setItemAnimator(null);
        list.setAdapter(adapter);

        view.findViewById(R.id.avatar_save).setOnClickListener(v -> {
            listener.onProfilePictureSelected(selected);
            dismiss();
        });
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (selected != null) {
            outState.putString(STATE_SELECTED, selected.name());
        }
    }

    /** Grup başlıkları ve resimler tek listede; başlık satırın tamamını kaplar. */
    private final class AvatarAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

        private static final int TYPE_HEADER = 0;
        private static final int TYPE_AVATAR = 1;

        /** {@link Avatar.Group} veya {@link Avatar} */
        private final List<Object> items = new ArrayList<>();

        AvatarAdapter() {
            for (Avatar.Group group : Avatar.Group.values()) {
                items.add(group);
                for (Avatar avatar : Avatar.values()) {
                    if (avatar.getGroup() == group) {
                        items.add(avatar);
                    }
                }
            }
        }

        boolean isHeader(int position) {
            return items.get(position) instanceof Avatar.Group;
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        @Override
        public int getItemViewType(int position) {
            return isHeader(position) ? TYPE_HEADER : TYPE_AVATAR;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            int layout = viewType == TYPE_HEADER ? R.layout.item_avatar_header : R.layout.item_avatar;
            View view = LayoutInflater.from(parent.getContext()).inflate(layout, parent, false);
            return new RecyclerView.ViewHolder(view) {
            };
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            if (isHeader(position)) {
                ((TextView) holder.itemView).setText(((Avatar.Group) items.get(position)).getTitleRes());
                return;
            }
            Avatar avatar = (Avatar) items.get(position);
            boolean isSelected = avatar == selected;
            View item = holder.itemView;
            ((ImageView) item.findViewById(R.id.avatar_image)).setImageResource(avatar.getResId());
            item.findViewById(R.id.avatar_ring).setVisibility(isSelected ? View.VISIBLE : View.INVISIBLE);
            item.findViewById(R.id.avatar_check).setVisibility(isSelected ? View.VISIBLE : View.INVISIBLE);
            item.setSelected(isSelected);
            item.setContentDescription(getString(avatar.getDescriptionRes()));
            item.setOnClickListener(v -> select(avatar));
        }

        private void select(Avatar avatar) {
            int old = items.indexOf(selected);
            selected = avatar;
            preview.setImageResource(avatar.getResId());
            notifyItemChanged(old);
            notifyItemChanged(items.indexOf(avatar));
        }
    }
}
