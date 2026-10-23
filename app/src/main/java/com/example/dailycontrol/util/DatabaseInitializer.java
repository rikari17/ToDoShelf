package com.example.dailycontrol.util;

import android.content.Context;
import com.example.dailycontrol.data.AppDatabase;
import com.example.dailycontrol.data.Category;
import com.example.dailycontrol.data.ColorPair;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.example.dailycontrol.data.Event;
import com.example.dailycontrol.data.Task;
import java.util.Calendar;

public class DatabaseInitializer {

    private static final ExecutorService executor = Executors.newSingleThreadExecutor();

    public static void initialize(Context context) {
        AppDatabase db = AppDatabase.getInstance(context);

        executor.execute(() -> {
            if (db.colorPairDao().getAllColorPairs().isEmpty()) {
                insertColorPairs(db);
            }
            if (db.categoryDao().getCategoryById(1) == null) {
                insertDefaultCategory(db);
            }

        });
    }

    private static void insertColorPairs(AppDatabase db) {
        // Формат: (ID, Темный цвет для текста/рамок, Светлый цвет для фона)
        // В тёмной теме они просто поменяются местами (фон станет темным, текст светлым)
        List<ColorPair> pairs = Arrays.asList(
                new ColorPair(1,  "#FFD5D5", "#C00000"), // 1. Красный
                new ColorPair(2,  "#FCE4EC", "#C2185B"), // 2. Розовый
                new ColorPair(3,  "#F3E5F5", "#6A1B9A"), // 3. Фиолетовый
                new ColorPair(4,  "#E8EAF6", "#303F9F"), // 4. Индиго
                new ColorPair(5,  "#E3F2FD", "#1565C0"), // 5. Синий
                new ColorPair(6,  "#E0F2F1", "#00695C"), // 6. Бирюзовый
                new ColorPair(7,  "#E8F5E9", "#2E7D32"), // 7. Зеленый
                new ColorPair(8,  "#F9FBE7", "#9E9D24"), // 8. Оливковый
                new ColorPair(9,  "#FFF3E0", "#EF6C00"), // 9. Оранжевый
                new ColorPair(10, "#ECEFF1", "#37474F")  // 10. Серо-синий
        );
        db.colorPairDao().insertAll(pairs);
    }

    private static void insertDefaultCategory(AppDatabase db) {
        // "Без категории" будет использовать 10-ю пару (серую)
        // Создаем категорию и жестко задаем ей id = 1
        Category defaultCategory = new Category(1, "Без категории", "", 10);
        db.categoryDao().insertCategory(defaultCategory);
    }
}