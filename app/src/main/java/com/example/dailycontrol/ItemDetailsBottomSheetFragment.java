package com.example.dailycontrol;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;

import com.example.dailycontrol.data.AppDatabase;
import com.example.dailycontrol.data.Event;
import com.example.dailycontrol.data.Task;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * Промежуточный экран с краткой информацией о задаче/событии.
 * Показывается перед переходом на экран редактирования.
 * Содержание: название, описание, кнопки «Редактировать» и «Удалить».
 */
public class ItemDetailsBottomSheetFragment extends BottomSheetDialogFragment {

    private static final String ARG_ITEM_ID = "item_id";
    private static final String ARG_IS_EVENT = "is_event";

    private final Executor executor = Executors.newSingleThreadExecutor();

    private long itemId;
    private boolean isEvent;

    public static ItemDetailsBottomSheetFragment newInstance(long itemId, boolean isEvent) {
        ItemDetailsBottomSheetFragment fragment = new ItemDetailsBottomSheetFragment();
        Bundle args = new Bundle();
        args.putLong(ARG_ITEM_ID, itemId);
        args.putBoolean(ARG_IS_EVENT, isEvent);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_item_details_bottom_sheet, container, false);

        Bundle args = getArguments();
        itemId = args != null ? args.getLong(ARG_ITEM_ID, -1L) : -1L;
        isEvent = args != null && args.getBoolean(ARG_IS_EVENT, false);

        TextView tvTitle = view.findViewById(R.id.tvSheetTitle);
        TextView tvCategory = view.findViewById(R.id.tvSheetCategory);
        TextView tvDescription = view.findViewById(R.id.tvSheetDescription);
        CardView btnEdit = view.findViewById(R.id.btn_edit);
        CardView btnDelete = view.findViewById(R.id.btn_delete);

        // Загружаем название и описание из БД в фоновом потоке
        AppDatabase db = AppDatabase.getInstance(requireContext().getApplicationContext());
        executor.execute(() -> {
            String title = "";
            String description = "";
            String categoryName = "";
            int categoryColor = android.graphics.Color.parseColor("#757575"); // Дефолтный серый
            if (isEvent) {
                Event event = db.eventDao().getEventById(itemId);
                if (event != null) {
                    title = event.title;
                    description = event.description;
                    com.example.dailycontrol.data.Category category = db.categoryDao().getCategoryById(event.categoryId);
                    if (category != null) {
                        categoryName = category.name;
                        com.example.dailycontrol.data.ColorPair cp = db.colorPairDao().getColorPairById(category.colorPairId);
                        if (cp != null) {
                            try {
                                categoryColor = android.graphics.Color.parseColor(cp.colorDark); // Темная версия
                            } catch (IllegalArgumentException ignored) {}
                        }
                    }
                }
            } else {
                Task task = db.taskDao().getTaskById(itemId);
                if (task != null) {
                    title = task.title;
                    description = task.description;
                    com.example.dailycontrol.data.Category category = db.categoryDao().getCategoryById(task.categoryId);
                    if (category != null) {
                        categoryName = category.name;
                        com.example.dailycontrol.data.ColorPair cp = db.colorPairDao().getColorPairById(category.colorPairId);
                        if (cp != null) {
                            try {
                                categoryColor = android.graphics.Color.parseColor(cp.colorDark); // Темная версия
                            } catch (IllegalArgumentException ignored) {}
                        }
                    }
                }
            }

            // === FINAL-КОПИИ ДЛЯ ПЕРЕДАЧИ В UI-ПОТОК ===
            final String finalTitle = TextUtils.isEmpty(title) ? "Без названия" : title;
            final String finalDescription = description == null ? "" : description;
            final String finalCategoryName = categoryName;
            final int finalCategoryColor = categoryColor;

            if (!isAdded()) return;
            requireActivity().runOnUiThread(() -> {
                if (!isAdded()) return;
                tvTitle.setText(finalTitle);

                // Обработка категории: показываем всегда, если имя не пустое
                if (TextUtils.isEmpty(finalCategoryName)) {
                    tvCategory.setVisibility(View.GONE);
                } else {
                    tvCategory.setVisibility(View.VISIBLE);
                    tvCategory.setText(finalCategoryName);
                    tvCategory.setTextColor(finalCategoryColor);
                }

                // Обработка описания
                if (TextUtils.isEmpty(finalDescription)) {
                    tvDescription.setVisibility(View.GONE);
                } else {
                    tvDescription.setVisibility(View.VISIBLE);
                    tvDescription.setText(finalDescription);
                }
            });
        });

        // Кнопка «Редактировать» — переход на экран редактирования
        btnEdit.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(),
                    isEvent ? NewEventActivity.class : NewTaskActivity.class);
            intent.putExtra(isEvent ? "EVENT_ID" : "TASK_ID", itemId);
            startActivity(intent);
            getParentFragmentManager().setFragmentResult("REQUEST_REFRESH", new Bundle());
            dismiss();
        });

        // Кнопка «Удалить» — подтверждение, как на экране редактирования
        btnDelete.setOnClickListener(v -> showDeleteConfirmationDialog());

        return view;
    }

    // Диалог подтверждения удаления (аналогично экрану редактирования)
    private void showDeleteConfirmationDialog() {
        new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle(isEvent ? "Удалить событие?" : "Удалить задачу?")
                .setMessage(isEvent
                        ? "Событие будет удалено без возможности восстановления."
                        : "Задача будет удалена без возможности восстановления.")
                .setPositiveButton("Удалить", (dialog, which) -> deleteFromDb())
                .setNegativeButton("Отмена", (dialog, which) -> dialog.dismiss())
                .setCancelable(true)
                .show();
    }

    // Непосредственное удаление из БД (в фоновом потоке)
    private void deleteFromDb() {
        AppDatabase db = AppDatabase.getInstance(requireContext().getApplicationContext());
        executor.execute(() -> {
            if (isEvent) {
                Event eventToDelete = db.eventDao().getEventById(itemId);
                if (eventToDelete != null) {
                    db.eventDao().deleteEvent(eventToDelete);
                }
            } else {
                Task taskToDelete = db.taskDao().getTaskById(itemId);
                if (taskToDelete != null) {
                    db.taskDao().deleteTask(taskToDelete);
                }
            }

            if (!isAdded()) return;
            requireActivity().runOnUiThread(() -> {
                if (!isAdded()) return;
                Toast.makeText(requireContext(),
                        isEvent ? "Событие удалено" : "Задача удалена",
                        Toast.LENGTH_SHORT).show();
                getParentFragmentManager().setFragmentResult("REQUEST_REFRESH", new Bundle());
                dismiss();
            });
        });
    }
}
