package com.example.dailycontrol;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.dailycontrol.adapters.TaskAdapter;
import com.example.dailycontrol.data.AppDatabase;
import com.example.dailycontrol.data.Category;
import com.example.dailycontrol.data.ColorPair;
import com.example.dailycontrol.data.Task;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class TasksFragment extends Fragment implements TaskAdapter.OnTaskClickListener {

    private RecyclerView recyclerView;
    private TextView tvEmptyState;
    private TaskAdapter adapter;
    private AppDatabase db;
    private Executor executor;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_tasks, container, false);

        // Инициализация БД и потока
        db = AppDatabase.getInstance(requireContext());
        executor = Executors.newSingleThreadExecutor();

        // Инициализация UI элементов
        recyclerView = view.findViewById(R.id.recyclerViewTasks);
        tvEmptyState = view.findViewById(R.id.tvEmptyState);

        // Настройка RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new TaskAdapter(this);
        recyclerView.setAdapter(adapter);

        // Слушаем сигнал обновления от нижней шторки
        getParentFragmentManager().setFragmentResultListener("REQUEST_REFRESH", getViewLifecycleOwner(), (requestKey, result) -> {
            loadTasks(); // Мгновенно перезагружаем список задач
        });

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        // Перезагружаем задачи при каждом возвращении на экран
        // (например, после создания или редактирования задачи)
        loadTasks();
    }

    private void loadTasks() {
        executor.execute(() -> {
            // 1. Запрашиваем ВСЕ неархивные задачи типа 3 (и выполненные, и нет)
            List<Task> tasks = db.taskDao().getNonArchivedTasks();

            // 2. Собираем информацию о категориях заранее (чтобы не тормозить UI)
            List<TaskAdapter.TaskItem> items = new ArrayList<>();
            for (Task task : tasks) {
                Category category = db.categoryDao().getCategoryById(task.categoryId);
                String catName = (category != null) ? category.name : "Без категории";
                int catColor = Color.parseColor("#757575"); // Дефолтный серый

                if (category != null) {
                    ColorPair cp = db.colorPairDao().getColorPairById(category.colorPairId);
                    if (cp != null) {
                        try {
                            catColor = Color.parseColor(cp.colorDark);
                        } catch (IllegalArgumentException ignored) {
                            // Если HEX некорректный — оставляем серый
                        }
                    }
                }
                items.add(new TaskAdapter.TaskItem(task, catName, catColor));
            }

            // 3. Передаем данные в UI-поток для отрисовки
            if (!isAdded()) return;
            requireActivity().runOnUiThread(() -> {
                if (!isAdded()) return;

                adapter.setItems(items);

                // Показываем заглушку, если задач нет
                if (items.isEmpty()) {
                    tvEmptyState.setVisibility(View.VISIBLE);
                    recyclerView.setVisibility(View.GONE);
                } else {
                    tvEmptyState.setVisibility(View.GONE);
                    recyclerView.setVisibility(View.VISIBLE);
                }
            });
        });
    }

    @Override
    public void onTaskClick(Task task) {
        // Промежуточный экран с информацией о задаче перед редактированием
        ItemDetailsBottomSheetFragment sheet =
                ItemDetailsBottomSheetFragment.newInstance(task.id, false);
        sheet.show(getParentFragmentManager(), "ItemDetailsBottomSheet");
    }

    @Override
    public void onCheckboxClick(Task task) {
        executor.execute(() -> {
            if (!task.isCompleted) {
                // Выполняем задачу: ставим сегодняшнюю полночь как дату выполнения
                Calendar today = Calendar.getInstance();
                today.set(Calendar.HOUR_OF_DAY, 0);
                today.set(Calendar.MINUTE, 0);
                today.set(Calendar.SECOND, 0);
                today.set(Calendar.MILLISECOND, 0);

                db.taskDao().completeTask(task.id, today.getTimeInMillis());
            } else {
                // Снимаем галочку выполнения
                db.taskDao().uncompleteTask(task.id);
            }

            // Перезагружаем список, чтобы визуально применились изменения (зачеркивание)
            loadTasks();
        });
    }
}