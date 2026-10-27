package com.example.dailycontrol.adapters;

import android.content.res.ColorStateList;
import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.dailycontrol.R;
import com.example.dailycontrol.data.Task;

import java.util.ArrayList;
import java.util.List;

// Для оптимизованной отрисовки длинного списка на основном экране "Задачи"
public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.TaskViewHolder> {

    private List<TaskItem> items = new ArrayList<>();
    private final OnTaskClickListener listener;

    // Интерфейс (должен совпадать с методами во фрагменте)
    public interface OnTaskClickListener {
        void onTaskClick(Task task);
        void onCheckboxClick(Task task); // <--- БЕЗ int position!
    }

    // Класс-обертка для цвета категории
    public static class TaskItem {
        public final Task task;
        public final String catName;
        public final int catColor;

        public TaskItem(Task task, String catName, int catColor) {
            this.task = task;
            this.catName = catName;
            this.catColor = catColor;
        }
    }

    public TaskAdapter(OnTaskClickListener listener) {
        this.listener = listener;
    }

    public void setItems(List<TaskItem> newItems) {
        this.items = newItems;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_task, parent, false);
        return new TaskViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        TaskItem item = items.get(position);
        Task task = item.task;

        // 1. Устанавливаем текст
        holder.tvTitle.setText(task.title);
        holder.tvCategory.setText(item.catName);
        holder.tvCategory.setTextColor(item.catColor);

        // 2. Визуальное изменение (выполнено / не выполнено)
        if (task.isCompleted) {
            // Если выполнено:
            holder.ivCheckbox.setImageResource(R.drawable.ic_check_circle);

            // Делаем галочку и текст полупрозрачными (как в Обзоре дня)
            int colorOnSurfaceVariant = ContextCompat.getColor(holder.itemView.getContext(), R.color.gray_medium); // или используйте нужный цвет
            holder.ivCheckbox.setImageTintList(ColorStateList.valueOf(colorOnSurfaceVariant));
            holder.tvTitle.setTextColor(colorOnSurfaceVariant);

            // Зачеркиваем текст
            holder.tvTitle.setPaintFlags(holder.tvTitle.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        } else {
            // Если не выполнено:
            holder.ivCheckbox.setImageResource(R.drawable.ic_checkbox_outline);

            int colorOnSurface = ContextCompat.getColor(holder.itemView.getContext(), R.color.black); // или ?attr/colorOnSurface
            holder.ivCheckbox.setImageTintList(ColorStateList.valueOf(colorOnSurface));
            holder.tvTitle.setTextColor(colorOnSurface);

            // Убираем зачеркивание
            holder.tvTitle.setPaintFlags(holder.tvTitle.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
        }

        if (holder.itemView instanceof com.google.android.material.card.MaterialCardView) {
            com.google.android.material.card.MaterialCardView cardView = (com.google.android.material.card.MaterialCardView) holder.itemView;

            // Получаем цвета из темы
            android.util.TypedValue typedValue = new android.util.TypedValue();
            holder.itemView.getContext().getTheme().resolveAttribute(
                    task.isCompleted ? com.google.android.material.R.attr.colorSurfaceVariant : com.google.android.material.R.attr.colorSurface,
                    typedValue, true);

            int colorId = typedValue.resourceId;
            if (colorId != 0) {
                cardView.setCardBackgroundColor(ContextCompat.getColor(holder.itemView.getContext(), colorId));
            } else {
                cardView.setCardBackgroundColor(typedValue.data);
            }
        }

        // 3. Клики
        holder.itemView.setOnClickListener(v -> listener.onTaskClick(task));
        holder.ivCheckbox.setOnClickListener(v -> listener.onCheckboxClick(task));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class TaskViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvCategory;
        ImageView ivCheckbox;

        public TaskViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvTaskTitle);
            tvCategory = itemView.findViewById(R.id.tvCategory);
            ivCheckbox = itemView.findViewById(R.id.ivCheckbox);
        }
    }
}