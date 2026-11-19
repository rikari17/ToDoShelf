package com.example.dailycontrol;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.dailycontrol.data.AppDatabase;
import com.example.dailycontrol.data.ColorPair;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.card.MaterialCardView;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class ColorPickerBottomSheetFragment extends BottomSheetDialogFragment {

    private AppDatabase db;
    private Executor executor;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_color_picker, container, false);

        db = AppDatabase.getInstance(requireContext());
        executor = Executors.newSingleThreadExecutor();

        RecyclerView recyclerView = view.findViewById(R.id.recyclerViewColors);
        recyclerView.setLayoutManager(new GridLayoutManager(getContext(), 3)); // Сетка 3 колонки

        executor.execute(() -> {
            List<ColorPair> allColorPairs = db.colorPairDao().getAllColorPairs();

            List<ColorPair> visibleColors = new ArrayList<>();
            for (ColorPair cp : allColorPairs) {
                if (cp.id != 10) {
                    visibleColors.add(cp);
                }
            }

            requireActivity().runOnUiThread(() -> {
                // Передаем в адаптер уже отфильтрованный список
                ColorAdapter adapter = new ColorAdapter(visibleColors);
                recyclerView.setAdapter(adapter);
            });
        });

        return view;
    }

    private class ColorAdapter extends RecyclerView.Adapter<ColorAdapter.ViewHolder> {
        private final List<ColorPair> colors;

        ColorAdapter(List<ColorPair> colors) {
            this.colors = colors;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_color_swatch, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            ColorPair colorPair = colors.get(position);

            // Устанавливаем темную версию цвета
            try {
                int parsedColor = Color.parseColor(colorPair.colorDark);
                holder.viewColor.setBackgroundColor(parsedColor);

                // Если это текущий выбранный цвет, добавить обводку
            } catch (IllegalArgumentException e) {
                holder.viewColor.setBackgroundColor(Color.GRAY);
            }

            holder.card.setOnClickListener(v -> {
                // Возвращаем результат родителю
                Bundle result = new Bundle();
                result.putLong("colorPairId", colorPair.id);
                getParentFragmentManager().setFragmentResult("COLOR_PICKED", result);
                dismiss();
            });
        }

        @Override
        public int getItemCount() {
            return colors.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            MaterialCardView card;
            View viewColor;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                card = itemView.findViewById(R.id.cardColorSwatch);
                viewColor = itemView.findViewById(R.id.viewColor);
            }
        }
    }
}