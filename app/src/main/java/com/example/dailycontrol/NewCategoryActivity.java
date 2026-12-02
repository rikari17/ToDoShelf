package com.example.dailycontrol;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.dailycontrol.data.AppDatabase;
import com.example.dailycontrol.data.Category;
import com.example.dailycontrol.data.ColorPair;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.List;

public class NewCategoryActivity extends AppCompatActivity {

    private EditText etName;
    private EditText etDescription;
    private View viewColorPreview;
    private MaterialCardView cardColorPicker;
    private MaterialButton btnSave;
    private MaterialButton btnCancel;
    private MaterialButton btnDelete;
    private TextView tvTitle;

    private AppDatabase db;
    private Executor executor;

    private long categoryId = -1;
    private boolean isEditMode = false;
    private long selectedColorPairId = 1; // Дефолтное значение

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_new_category);

        db = AppDatabase.getInstance(this);
        executor = Executors.newSingleThreadExecutor();

        // Инициализация UI
        etName = findViewById(R.id.etName);
        etDescription = findViewById(R.id.etDescription);
        viewColorPreview = findViewById(R.id.viewColorPreview);
        btnSave = findViewById(R.id.btnSave);
        btnCancel = findViewById(R.id.btnCancel);
        btnDelete = findViewById(R.id.btnDelete);
        tvTitle = findViewById(R.id.tvTitle);
        ImageView btnBack = findViewById(R.id.btnBack);

        // Проверка режима
        categoryId = getIntent().getLongExtra("CATEGORY_ID", -1);
        isEditMode = (categoryId != -1);

        if (isEditMode) {
            tvTitle.setText("Редактировать категорию");
            btnDelete.setVisibility(View.VISIBLE);
            loadCategoryData();
        } else {
            // При создании загружаем первый доступный цвет как дефолтный
            loadDefaultColor();
        }

        // Навигация и отмена
        btnBack.setOnClickListener(v -> finish());
        btnCancel.setOnClickListener(v -> finish());

        // Открытие выбора цвета
        viewColorPreview.setOnClickListener(v -> {
            ColorPickerBottomSheetFragment colorPicker = new ColorPickerBottomSheetFragment();
            colorPicker.show(getSupportFragmentManager(), "ColorPicker");
        });

        // Слушаем результат выбора цвета
        getSupportFragmentManager().setFragmentResultListener("COLOR_PICKED", this, (requestKey, result) -> {
            selectedColorPairId = result.getLong("colorPairId");
            updateColorPreview(selectedColorPairId);
        });

        // Сохранение
        btnSave.setOnClickListener(v -> saveCategory());

        // Удаление
        btnDelete.setOnClickListener(v -> showDeleteConfirmationDialog());
    }

    private void loadDefaultColor() {
        executor.execute(() -> {
            ColorPair firstColor = db.colorPairDao().getColorPairById(1); // Или любой другой дефолтный ID
            if (firstColor != null) {
                selectedColorPairId = firstColor.id;
                runOnUiThread(() -> updateColorPreview(selectedColorPairId));
            }
        });
    }

    private void loadCategoryData() {
        executor.execute(() -> {
            Category category = db.categoryDao().getCategoryById(categoryId);
            if (category == null) {
                runOnUiThread(this::finish);
                return;
            }

            ColorPair colorPair = db.colorPairDao().getColorPairById(category.colorPairId);
            final String name = category.name;
            final String desc = category.description != null ? category.description : "";
            final long colorId = category.colorPairId;
            final String colorHex = (colorPair != null) ? colorPair.colorDark : "#757575";

            runOnUiThread(() -> {
                etName.setText(name);
                etDescription.setText(desc);
                selectedColorPairId = colorId;
                updateColorPreviewWithHex(colorHex);
            });
        });
    }

    private void updateColorPreview(long colorPairId) {
        executor.execute(() -> {
            ColorPair colorPair = db.colorPairDao().getColorPairById(colorPairId);
            if (colorPair != null) {
                runOnUiThread(() -> updateColorPreviewWithHex(colorPair.colorDark));
            }
        });
    }

    private void updateColorPreviewWithHex(String colorHex) {
        int colorInt;
        try {
            colorInt = Color.parseColor(colorHex);
        } catch (IllegalArgumentException e) {
            colorInt = Color.parseColor("#757575"); // дефолт при битом HEX
        }

        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setCornerRadius(8 * getResources().getDisplayMetrics().density);
        drawable.setColor(colorInt);
        viewColorPreview.setBackground(drawable);
    }

    private void saveCategory() {
        String name = etName.getText().toString().trim();
        String description = etDescription.getText().toString().trim();

        if (TextUtils.isEmpty(name)) {
            Toast.makeText(this, "Введите название категории", Toast.LENGTH_SHORT).show();
            return;
        }

        executor.execute(() -> {
            boolean exists = db.categoryDao().isCategoryNameExists(name, isEditMode ? categoryId : 0);
            if (exists) {
                runOnUiThread(() -> Toast.makeText(this, "Категория с таким именем уже существует", Toast.LENGTH_SHORT).show());
                return;
            }

            long resultId = categoryId; // По умолчанию ID текущей (для режима редактирования)

            if (isEditMode) {
                Category existing = db.categoryDao().getCategoryById(categoryId);
                if (existing != null) {
                    existing.name = name;
                    existing.description = description;
                    existing.colorPairId = selectedColorPairId;
                    db.categoryDao().updateCategory(existing);
                }
            } else {
                Category newCategory = new Category(name, description, selectedColorPairId);
                resultId = db.categoryDao().insertCategory(newCategory); // insert возвращает сгенерированный ID!
            }

            final long finalResultId = resultId;
            runOnUiThread(() -> {
                Toast.makeText(this, isEditMode ? "Категория обновлена" : "Категория создана", Toast.LENGTH_SHORT).show();

                // Возвращаем результат
                Intent resultIntent = new Intent();
                resultIntent.putExtra("NEW_CATEGORY_ID", finalResultId);
                setResult(RESULT_OK, resultIntent);
                finish();
            });
        });
    }

    private void showDeleteConfirmationDialog() {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Удалить категорию?")
                .setMessage("Задачи и события с этой категорией будут перемещены в «Без категории». Действие необратимо.")
                .setPositiveButton("Удалить", (dialog, which) -> deleteCategoryFromDb())
                .setNegativeButton("Отмена", (dialog, which) -> dialog.dismiss())
                .setCancelable(true)
                .show();
    }

    private void deleteCategoryFromDb() {
        executor.execute(() -> {
            // 1. Сбрасываем categoryId на 1 у всех задач с этой категорией
            List<com.example.dailycontrol.data.Task> tasks = db.taskDao().getTasksByCategoryId(categoryId);
            for (com.example.dailycontrol.data.Task task : tasks) {
                task.categoryId = 1;
                db.taskDao().updateTask(task);
            }

            // 2. Сбрасываем categoryId на 1 у всех событий с этой категорией
            List<com.example.dailycontrol.data.Event> events = db.eventDao().getEventsByCategoryId(categoryId);
            for (com.example.dailycontrol.data.Event event : events) {
                event.categoryId = 1;
                db.eventDao().updateEvent(event);
            }

            // 3. Удаляем саму категорию
            Category categoryToDelete = db.categoryDao().getCategoryById(categoryId);
            if (categoryToDelete != null) {
                db.categoryDao().deleteCategory(categoryToDelete);
            }

            runOnUiThread(() -> {
                Toast.makeText(this, "Категория удалена", Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }
}