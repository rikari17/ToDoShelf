package com.example.dailycontrol;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.View;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.dailycontrol.adapters.ArchiveAdapter;
import com.example.dailycontrol.data.AppDatabase;
import com.example.dailycontrol.data.Category;
import com.example.dailycontrol.data.ColorPair;
import com.example.dailycontrol.data.Task;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class ArchiveActivity extends AppCompatActivity implements ArchiveAdapter.OnTaskClickListener {

    private AppDatabase db;
    private Executor executor;

    private RecyclerView recyclerView;
    private ArchiveAdapter adapter;
    private TextView tvCategoryFilter;
    private MaterialCardView cardCategoryFilter;

    private long selectedCategoryId = 0; // 0 = Все категории
    private List<Category> allCategories;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_archive);

        db = AppDatabase.getInstance(this);
        executor = Executors.newSingleThreadExecutor();

        recyclerView = findViewById(R.id.recyclerViewArchive);
        tvCategoryFilter = findViewById(R.id.tvCategoryFilter);
        cardCategoryFilter = findViewById(R.id.cardCategoryFilter);
        ImageView btnBack = findViewById(R.id.btnBack);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ArchiveAdapter(this);
        recyclerView.setAdapter(adapter);

        btnBack.setOnClickListener(v -> finish());

        cardCategoryFilter.setOnClickListener(v -> showCategoryFilterMenu(v));

        loadCategoriesAndTasks();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadCategoriesAndTasks();
    }

    private void showCategoryFilterMenu(View v) {
        PopupMenu popupMenu = new PopupMenu(this, v);
        popupMenu.getMenu().add(Menu.NONE, 0, 0, "Все категории");

        for (Category category : allCategories) {
            popupMenu.getMenu().add(Menu.NONE, (int) category.id, Menu.NONE, category.name);
        }

        popupMenu.setOnMenuItemClickListener(item -> {
            selectedCategoryId = item.getItemId();
            tvCategoryFilter.setText(item.getTitle());
            loadArchivedTasks();
            return true;
        });

        popupMenu.show();
    }

    private void loadCategoriesAndTasks() {
        executor.execute(() -> {
            allCategories = db.categoryDao().getAllCategories();
            loadArchivedTasks();
        });
    }

    private void loadArchivedTasks() {
        executor.execute(() -> {
            List<Task> archivedTasks;
            if (selectedCategoryId == 0) {
                archivedTasks = db.taskDao().getArchivedTasks();
            } else {
                archivedTasks = db.taskDao().getArchivedTasksByCategory(selectedCategoryId);
            }

            List<ArchiveAdapter.Item> items = new ArrayList<>();

            // Планы (type=1)
            List<ArchiveAdapter.Item> planItems = new ArrayList<>();
            for (Task task : archivedTasks) {
                if (task.type == 1) {
                    planItems.add(buildItem(task, R.layout.item_plan));
                }
            }
            planItems.sort((i1, i2) -> Long.compare(i1.task.assignedDate, i2.task.assignedDate));
            if (!planItems.isEmpty()) {
                items.addAll(planItems);
                items.add(new ArchiveAdapter.Item(true)); // Divider
            }

            // Дедлайны (type=2)
            List<ArchiveAdapter.Item> deadlineItems = new ArrayList<>();
            for (Task task : archivedTasks) {
                if (task.type == 2) {
                    deadlineItems.add(buildItem(task, R.layout.item_deadline));
                }
            }
            deadlineItems.sort((i1, i2) -> Long.compare(i1.task.assignedDate, i2.task.assignedDate));
            if (!deadlineItems.isEmpty()) {
                if (!items.isEmpty()) items.add(new ArchiveAdapter.Item(true)); // Divider
                items.addAll(deadlineItems);
                items.add(new ArchiveAdapter.Item(true)); // Divider
            }

            // Задачи (type=3)
            List<ArchiveAdapter.Item> taskItems = new ArrayList<>();
            for (Task task : archivedTasks) {
                if (task.type == 3) {
                    taskItems.add(buildItem(task, R.layout.item_plan));
                }
            }
            taskItems.sort((i1, i2) -> i1.task.title.compareToIgnoreCase(i2.task.title));
            if (!taskItems.isEmpty()) {
                if (!items.isEmpty()) items.add(new ArchiveAdapter.Item(true)); // Divider
                items.addAll(taskItems);
            }

            // Убираем последний divider, если он есть
            if (!items.isEmpty() && items.get(items.size() - 1).isDivider) {
                items.remove(items.size() - 1);
            }

            runOnUiThread(() -> adapter.setItems(items));
        });
    }

    private ArchiveAdapter.Item buildItem(Task task, int layoutRes) {
        Category category = db.categoryDao().getCategoryById(task.categoryId);
        String catName = (category != null) ? category.name : "Без категории";
        int catColor = android.graphics.Color.parseColor("#757575");

        if (category != null) {
            ColorPair cp = db.colorPairDao().getColorPairById(category.colorPairId);
            if (cp != null) {
                try {
                    catColor = android.graphics.Color.parseColor(cp.colorDark);
                } catch (IllegalArgumentException ignored) {}
            }
        }

        return new ArchiveAdapter.Item(task, catName, catColor, layoutRes);
    }

    @Override
    public void onTaskClick(Task task) {
        ItemDetailsBottomSheetFragment sheet =
                ItemDetailsBottomSheetFragment.newInstance(task.id, false);
        sheet.show(getSupportFragmentManager(), "ItemDetailsBottomSheet");
    }

    @Override
    public void onTaskToggle(Task task) {
        executor.execute(() -> {
            long now = System.currentTimeMillis();
            Calendar today = Calendar.getInstance();
            today.set(Calendar.HOUR_OF_DAY, 0);
            today.set(Calendar.MINUTE, 0);
            today.set(Calendar.SECOND, 0);
            today.set(Calendar.MILLISECOND, 0);

            if (!task.isCompleted) {
                db.taskDao().completeTask(task.id, today.getTimeInMillis());
            } else {
                db.taskDao().uncompleteTask(task.id);
            }

            runOnUiThread(() -> loadArchivedTasks());
        });
    }
}