package com.example.dailycontrol;

import android.content.Intent;
import android.graphics.Color;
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
import com.example.dailycontrol.data.Category;
import com.example.dailycontrol.data.ColorPair;
import com.example.dailycontrol.data.Event;
import com.example.dailycontrol.data.EventException;
import com.example.dailycontrol.data.Task;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class ItemDetailsBottomSheetFragment extends BottomSheetDialogFragment {

    private static final String ARG_ITEM_ID = "item_id";
    private static final String ARG_IS_EVENT = "is_event";
    private static final String ARG_IS_CATEGORY = "is_category";
    private static final String ARG_DISPLAY_DATE = "display_date";

    private final Executor executor = Executors.newSingleThreadExecutor();

    private long itemId;
    private boolean isEvent;
    private boolean isCategory;
    private long displayDate = -1L;
    private boolean isRecurringEvent = false; // 🆕 запоминаем при загрузке

    public static ItemDetailsBottomSheetFragment newInstance(long itemId, boolean isEvent, boolean isCategory, long displayDate) {
        ItemDetailsBottomSheetFragment fragment = new ItemDetailsBottomSheetFragment();
        Bundle args = new Bundle();
        args.putLong(ARG_ITEM_ID, itemId);
        args.putBoolean(ARG_IS_EVENT, isEvent);
        args.putBoolean(ARG_IS_CATEGORY, isCategory);
        args.putLong(ARG_DISPLAY_DATE, displayDate);
        fragment.setArguments(args);
        return fragment;
    }

    public static ItemDetailsBottomSheetFragment newInstance(long itemId, boolean isEvent, boolean isCategory) {
        return newInstance(itemId, isEvent, isCategory, -1L);
    }

    public static ItemDetailsBottomSheetFragment newInstance(long itemId, boolean isEvent) {
        return newInstance(itemId, isEvent, false, -1L);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_item_details_bottom_sheet, container, false);

        Bundle args = getArguments();
        itemId = args != null ? args.getLong(ARG_ITEM_ID, -1L) : -1L;
        isEvent = args != null && args.getBoolean(ARG_IS_EVENT, false);
        isCategory = args != null && args.getBoolean(ARG_IS_CATEGORY, false);
        displayDate = args != null ? args.getLong(ARG_DISPLAY_DATE, -1L) : -1L;

        TextView tvTitle = view.findViewById(R.id.tvSheetTitle);
        TextView tvCategory = view.findViewById(R.id.tvSheetCategory);
        TextView tvDescription = view.findViewById(R.id.tvSheetDescription);
        CardView btnEdit = view.findViewById(R.id.btn_edit);
        CardView btnDelete = view.findViewById(R.id.btn_delete);
        CardView btnOpen = view.findViewById(R.id.btn_open);

        if (isCategory && itemId == 1L) {
            btnDelete.setVisibility(View.GONE);
        }

        if (isCategory) {
            btnOpen.setVisibility(View.VISIBLE);
        }

        AppDatabase db = AppDatabase.getInstance(requireContext().getApplicationContext());
        executor.execute(() -> {
            String title = "";
            String description = "";
            String categoryName = "";
            int categoryColor = Color.parseColor("#757575");

            if (isCategory) {
                Category category = db.categoryDao().getCategoryById(itemId);
                if (category != null) {
                    title = category.name;
                    description = category.description;

                    ColorPair colorPair = db.colorPairDao().getColorPairById(category.colorPairId);
                    if (colorPair != null) {
                        try { categoryColor = Color.parseColor(colorPair.colorDark); }
                        catch (IllegalArgumentException ignored) {}
                    }
                }
            } else if (isEvent) {
                Event event = db.eventDao().getEventById(itemId);
                if (event != null) {
                    title = event.title;
                    description = event.description;
                    isRecurringEvent = (event.recurrenceType != 0); // 🆕 запоминаем

                    Category category = db.categoryDao().getCategoryById(event.categoryId);
                    if (category != null) {
                        categoryName = category.name;
                        ColorPair colorPair = db.colorPairDao().getColorPairById(category.colorPairId);
                        if (colorPair != null) {
                            try { categoryColor = Color.parseColor(colorPair.colorDark); }
                            catch (IllegalArgumentException ignored) {}
                        }
                    }
                }
            } else {
                Task task = db.taskDao().getTaskById(itemId);
                if (task != null) {
                    title = task.title;
                    description = task.description;

                    Category category = db.categoryDao().getCategoryById(task.categoryId);
                    if (category != null) {
                        categoryName = category.name;
                        ColorPair colorPair = db.colorPairDao().getColorPairById(category.colorPairId);
                        if (colorPair != null) {
                            try { categoryColor = Color.parseColor(colorPair.colorDark); }
                            catch (IllegalArgumentException ignored) {}
                        }
                    }
                }
            }

            final String finalTitle = TextUtils.isEmpty(title) ? "Без названия" : title;
            final String finalDescription = description == null ? "" : description;
            final String finalCategoryName = categoryName;
            final int finalCategoryColor = categoryColor;

            if (!isAdded()) return;
            requireActivity().runOnUiThread(() -> {
                if (!isAdded()) return;

                tvTitle.setText(finalTitle);

                if (TextUtils.isEmpty(finalCategoryName)) {
                    tvCategory.setVisibility(View.GONE);
                } else {
                    tvCategory.setVisibility(View.VISIBLE);
                    tvCategory.setText(finalCategoryName);
                    tvCategory.setTextColor(finalCategoryColor);
                }

                if (TextUtils.isEmpty(finalDescription)) {
                    tvDescription.setVisibility(View.GONE);
                } else {
                    tvDescription.setVisibility(View.VISIBLE);
                    tvDescription.setText(finalDescription);
                }
            });
        });

        btnEdit.setOnClickListener(v -> {
            Intent intent;
            if (isCategory) {
                intent = new Intent(requireContext(), NewCategoryActivity.class);
                intent.putExtra("CATEGORY_ID", itemId);
            } else {
                intent = new Intent(requireContext(),
                        isEvent ? NewEventActivity.class : NewTaskActivity.class);
                intent.putExtra(isEvent ? "EVENT_ID" : "TASK_ID", itemId);
            }
            startActivity(intent);
            getParentFragmentManager().setFragmentResult("REQUEST_REFRESH", new Bundle());
            dismiss();
        });

        btnOpen.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), CategoryOverviewActivity.class);
            intent.putExtra("CATEGORY_ID", itemId);
            startActivity(intent);
            dismiss();
        });

        btnDelete.setOnClickListener(v -> showDeleteConfirmationDialog());

        return view;
    }

    private void showDeleteConfirmationDialog() {
        if (isCategory && itemId == 1L) {
            Toast.makeText(requireContext(), "Категорию «Без категории» удалить нельзя", Toast.LENGTH_SHORT).show();
            return;
        }

        if (isCategory) {
            new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                    .setTitle("Удалить категорию?")
                    .setMessage("Задачи и события с этой категорией будут перемещены в «Без категории». Действие необратимо.")
                    .setPositiveButton("Удалить", (dialog, which) -> deleteCategory())
                    .setNegativeButton("Отмена", (dialog, which) -> dialog.dismiss())
                    .setCancelable(true)
                    .show();
        } else if (isEvent) {
            // 🆕 Используем поле isRecurringEvent вместо запроса к БД
            boolean hasDisplayDate = (displayDate != -1L);

            if (isRecurringEvent && hasDisplayDate) {
                new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                        .setTitle("Удалить событие?")
                        .setMessage("Что именно удалить?")
                        .setPositiveButton("Удалить только это", (dialog, which) -> deleteSingleOccurrence())
                        .setNeutralButton("Удалить все", (dialog, which) -> deleteAllEvents())
                        .setNegativeButton("Отмена", (dialog, which) -> dialog.dismiss())
                        .setCancelable(true)
                        .show();
            } else {
                new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                        .setTitle("Удалить событие?")
                        .setMessage("Событие будет удалено без возможности восстановления.")
                        .setPositiveButton("Удалить", (dialog, which) -> deleteAllEvents())
                        .setNegativeButton("Отмена", (dialog, which) -> dialog.dismiss())
                        .setCancelable(true)
                        .show();
            }
        } else {
            new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                    .setTitle("Удалить задачу?")
                    .setMessage("Задача будет удалена без возможности восстановления.")
                    .setPositiveButton("Удалить", (dialog, which) -> deleteTask())
                    .setNegativeButton("Отмена", (dialog, which) -> dialog.dismiss())
                    .setCancelable(true)
                    .show();
        }
    }

    private void deleteSingleOccurrence() {
        if (displayDate == -1L) return;

        AppDatabase db = AppDatabase.getInstance(requireContext().getApplicationContext());
        executor.execute(() -> {
            EventException exception = new EventException(itemId, displayDate);
            db.eventExceptionDao().insertException(exception);

            if (!isAdded()) return;
            requireActivity().runOnUiThread(() -> {
                Toast.makeText(requireContext(), "Это вхождение удалено", Toast.LENGTH_SHORT).show();
                getParentFragmentManager().setFragmentResult("REQUEST_REFRESH", new Bundle());
                dismiss();
            });
        });
    }

    private void deleteAllEvents() {
        AppDatabase db = AppDatabase.getInstance(requireContext().getApplicationContext());
        executor.execute(() -> {
            Event eventToDelete = db.eventDao().getEventById(itemId);
            if (eventToDelete != null) {
                db.eventDao().deleteEvent(eventToDelete);
            }

            if (!isAdded()) return;
            requireActivity().runOnUiThread(() -> {
                Toast.makeText(requireContext(), "Событие удалено", Toast.LENGTH_SHORT).show();
                getParentFragmentManager().setFragmentResult("REQUEST_REFRESH", new Bundle());
                dismiss();
            });
        });
    }

    private void deleteCategory() {
        if (itemId == 1L) return;

        AppDatabase db = AppDatabase.getInstance(requireContext().getApplicationContext());
        executor.execute(() -> {
            List<Task> tasks = db.taskDao().getTasksByCategoryId(itemId);
            for (Task task : tasks) {
                task.categoryId = 1;
                db.taskDao().updateTask(task);
            }

            List<Event> events = db.eventDao().getEventsByCategoryId(itemId);
            for (Event event : events) {
                event.categoryId = 1;
                db.eventDao().updateEvent(event);
            }

            Category categoryToDelete = db.categoryDao().getCategoryById(itemId);
            if (categoryToDelete != null) {
                db.categoryDao().deleteCategory(categoryToDelete);
            }

            if (!isAdded()) return;
            requireActivity().runOnUiThread(() -> {
                Toast.makeText(requireContext(), "Категория удалена", Toast.LENGTH_SHORT).show();
                getParentFragmentManager().setFragmentResult("REQUEST_REFRESH", new Bundle());
                dismiss();
            });
        });
    }

    private void deleteTask() {
        AppDatabase db = AppDatabase.getInstance(requireContext().getApplicationContext());
        executor.execute(() -> {
            Task taskToDelete = db.taskDao().getTaskById(itemId);
            if (taskToDelete != null) {
                db.taskDao().deleteTask(taskToDelete);
            }

            if (!isAdded()) return;
            requireActivity().runOnUiThread(() -> {
                Toast.makeText(requireContext(), "Задача удалена", Toast.LENGTH_SHORT).show();
                getParentFragmentManager().setFragmentResult("REQUEST_REFRESH", new Bundle());
                dismiss();
            });
        });
    }
}