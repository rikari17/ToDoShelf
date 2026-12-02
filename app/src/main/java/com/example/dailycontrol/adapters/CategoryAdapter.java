package com.example.dailycontrol.adapters;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.dailycontrol.R;
import com.example.dailycontrol.data.Category;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.CategoryViewHolder> {

    private List<CategoryItem> items = new ArrayList<>();
    private OnCategoryClickListener listener;

    public interface OnCategoryClickListener {
        void onCategoryClick(Category category);
        void onNewCategoryClick();
    }

    public CategoryAdapter(OnCategoryClickListener listener) {
        this.listener = listener;
    }

    public void setItems(List<CategoryItem> items) {
        this.items = items;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CategoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_category, parent, false);
        return new CategoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CategoryViewHolder holder, int position) {
        CategoryItem item = items.get(position);

        if (item.isNewCategoryButton) {
            // Карточка "Новая категория"
            holder.ivIcon.setVisibility(View.VISIBLE);
            holder.tvCategoryName.setText("Новая категория");
            // Цвета карточки и текста уже из XML (theme-атрибуты) — не трогаем

            holder.itemView.setOnClickListener(v -> {
                if (listener != null) listener.onNewCategoryClick();
            });
        } else {
            // Обычная карточка категории
            holder.ivIcon.setVisibility(View.GONE);
            holder.tvCategoryName.setText(item.category.name);

            int darkColor = parseColor(item.colorDark, Color.parseColor("#757575"));
            int lightColor = parseColor(item.colorLight, Color.parseColor("#E0E0E0"));

            holder.cardCategory.setStrokeColor(darkColor);       // тёмный контур
            holder.cardCategory.setCardBackgroundColor(lightColor); // светлый фон
            holder.tvCategoryName.setTextColor(darkColor);       // название основным цветом категории

            holder.itemView.setOnClickListener(v -> {
                if (listener != null && item.category != null) {
                    listener.onCategoryClick(item.category);
                }
            });
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    // Безопасный парсинг HEX-строки в int с fallback
    private int parseColor(String hex, int fallback) {
        if (hex == null || hex.isEmpty()) return fallback;
        try {
            return Color.parseColor(hex);
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    static class CategoryViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView cardCategory;
        TextView tvCategoryName;
        ImageView ivIcon;

        CategoryViewHolder(@NonNull View itemView) {
            super(itemView);
            cardCategory = itemView.findViewById(R.id.cardCategory);
            tvCategoryName = itemView.findViewById(R.id.tvCategoryName);
            ivIcon = itemView.findViewById(R.id.ivIcon);
        }
    }

    public static class CategoryItem {
        public final Category category;
        public final boolean isNewCategoryButton;
        public final String colorLight;
        public final String colorDark;

        public CategoryItem(Category category, boolean isNewCategoryButton, String colorLight, String colorDark) {
            this.category = category;
            this.isNewCategoryButton = isNewCategoryButton;
            this.colorLight = colorLight;
            this.colorDark = colorDark;
        }
    }
}