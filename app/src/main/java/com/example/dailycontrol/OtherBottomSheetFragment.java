package com.example.dailycontrol;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

public class OtherBottomSheetFragment extends BottomSheetDialogFragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_other_bottom_sheet, container, false);

        CardView btnCategories = view.findViewById(R.id.btn_categories);
        CardView btnArchive = view.findViewById(R.id.btn_archive);

        btnCategories.setOnClickListener(v -> {
            android.content.Intent intent = new android.content.Intent(requireContext(), CategoriesActivity.class);
            startActivity(intent);
            dismiss();
        });

        // обработчики нажатий
        btnArchive.setOnClickListener(v -> {
            android.content.Intent intent = new android.content.Intent(requireContext(), ArchiveActivity.class);
            startActivity(intent);
            dismiss();
        });

        return view;
    }
}