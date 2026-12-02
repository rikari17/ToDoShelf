package com.example.dailycontrol;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.dailycontrol.adapters.CategoryAdapter;
import com.example.dailycontrol.data.AppDatabase;
import com.example.dailycontrol.data.Category;
import com.example.dailycontrol.data.ColorPair;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class CategoriesActivity extends AppCompatActivity implements CategoryAdapter.OnCategoryClickListener {

    private RecyclerView recyclerView;
    private TextView tvEmptyState;
    private CategoryAdapter adapter;
    private AppDatabase db;
    private Executor executor;

    // Лаунчер для получения результата от NewCategoryActivity
    private final ActivityResultLauncher<Intent> createCategoryLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                // Перезагружаем список
                loadCategories();
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_categories);

        db = AppDatabase.getInstance(this);
        executor = Executors.newSingleThreadExecutor();

        recyclerView = findViewById(R.id.recyclerViewCategories);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        ImageView btnBack = findViewById(R.id.btnBack);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CategoryAdapter(this);
        recyclerView.setAdapter(adapter);

        btnBack.setOnClickListener(v -> finish());

        loadCategories();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadCategories();
    }

    private void loadCategories() {
        executor.execute(() -> {
            List<Category> categories = db.categoryDao().getAllCategories();
            List<CategoryAdapter.CategoryItem> items = new ArrayList<>();

            // Получаем цвета из темы один раз
            int defaultLightColor = getThemeColor(R.attr.colorActiveIndicator);
            int defaultDarkColor = getThemeColor(com.google.android.material.R.attr.colorOnSurfaceVariant);
            String defaultLightHex = String.format("#%06X", (0xFFFFFF & defaultLightColor));
            String defaultDarkHex = String.format("#%06X", (0xFFFFFF & defaultDarkColor));

            // Первая карточка — "Новая категория"
            items.add(new CategoryAdapter.CategoryItem(null, true, defaultLightHex, defaultDarkHex));

            // Остальные карточки — реальные категории
            for (Category category : categories) {
                String colorLight = defaultLightHex;
                String colorDark = defaultDarkHex;

                ColorPair colorPair = db.colorPairDao().getColorPairById(category.colorPairId);
                if (colorPair != null) {
                    colorLight = colorPair.colorLight;
                    colorDark = colorPair.colorDark;
                }

                items.add(new CategoryAdapter.CategoryItem(category, false, colorLight, colorDark));
            }

            runOnUiThread(() -> {
                adapter.setItems(items);

                if (items.size() <= 1) {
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
    public void onCategoryClick(Category category) {
        ItemDetailsBottomSheetFragment sheet =
                ItemDetailsBottomSheetFragment.newInstance(category.id, false, true);
        sheet.show(getSupportFragmentManager(), "CategoryDetails");
    }

    @Override
    public void onNewCategoryClick() {
        // ActivityResultLauncher вместо startActivity
        Intent intent = new Intent(this, NewCategoryActivity.class);
        createCategoryLauncher.launch(intent);
    }

    private int getThemeColor(int attr) {
        android.util.TypedValue typedValue = new android.util.TypedValue();
        getTheme().resolveAttribute(attr, typedValue, true);
        return typedValue.data;
    }
}