package com.example.dailycontrol.adapters;

import android.content.res.ColorStateList;
import android.graphics.Paint;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.dailycontrol.R;
import com.example.dailycontrol.data.Category;
import com.example.dailycontrol.data.ColorPair;
import com.example.dailycontrol.data.Task;
import com.google.android.material.card.MaterialCardView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ArchiveAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_PLAN = 0;
    private static final int TYPE_DEADLINE = 1;
    private static final int TYPE_TASK = 2;
    private static final int TYPE_DIVIDER = 3;

    private List<Item> items = new ArrayList<>();
    private OnTaskClickListener listener;

    public interface OnTaskClickListener {
        void onTaskClick(Task task);
        void onTaskToggle(Task task);
    }

    public ArchiveAdapter(OnTaskClickListener listener) {
        this.listener = listener;
    }

    public void setItems(List<Item> items) {
        this.items = items;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());

        if (viewType == TYPE_DIVIDER) {
            return new DividerViewHolder(inflater.inflate(R.layout.item_archive_section_divider, parent, false));
        }

        int layoutRes = (viewType == TYPE_DEADLINE) ? R.layout.item_deadline : R.layout.item_plan;
        return new TaskViewHolder(inflater.inflate(layoutRes, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Item item = items.get(position);

        if (item.isDivider) {
            return; // Divider не требует биндинга
        }

        TaskViewHolder taskHolder = (TaskViewHolder) holder;
        Task task = item.task;

        if (item.layoutRes == R.layout.item_deadline) {
            taskHolder.tvTitle.setText(task.title);
            taskHolder.tvCategory.setText(item.catName);
            taskHolder.tvCategory.setTextColor(item.catColor);

            SimpleDateFormat sdf = new SimpleDateFormat("dd.MM", new Locale("ru"));
            String dateStr = sdf.format(new Date(task.assignedDate));
            taskHolder.tvDate.setText("до " + dateStr);
            taskHolder.tvDate.setTextColor(ContextCompat.getColor(taskHolder.tvDate.getContext(), R.color.gray_medium));

            applyCompletedStyle(taskHolder, task.isCompleted);

            taskHolder.ivCheck.setOnClickListener(v -> {
                if (listener != null) listener.onTaskToggle(task);
            });
            taskHolder.itemView.setOnClickListener(v -> {
                if (listener != null) listener.onTaskClick(task);
            });
        } else {
            // План или задача
            taskHolder.tvTitle.setText(task.title);
            taskHolder.tvCategory.setText(item.catName);
            taskHolder.tvCategory.setTextColor(item.catColor);

            if (task.autoMove && task.originalDate != 0) {
                SimpleDateFormat sdf = new SimpleDateFormat("dd.MM", new Locale("ru"));
                taskHolder.tvDate.setText(sdf.format(new Date(task.originalDate)));
                taskHolder.tvDate.setVisibility(View.VISIBLE);
            } else {
                taskHolder.tvDate.setVisibility(View.GONE);
            }

            applyCompletedStyle(taskHolder, task.isCompleted);

            taskHolder.ivCheck.setOnClickListener(v -> {
                if (listener != null) listener.onTaskToggle(task);
            });
            taskHolder.itemView.setOnClickListener(v -> {
                if (listener != null) listener.onTaskClick(task);
            });
        }
    }

    @Override
    public int getItemViewType(int position) {
        Item item = items.get(position);
        if (item.isDivider) return TYPE_DIVIDER;
        if (item.layoutRes == R.layout.item_deadline) return TYPE_DEADLINE;
        if (item.task.type == 3) return TYPE_TASK;
        return TYPE_PLAN;
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private void applyCompletedStyle(TaskViewHolder holder, boolean completed) {
        int colorSurface = resolveColor(holder.itemView.getContext(), com.google.android.material.R.attr.colorSurface);
        int colorSurfaceVariant = resolveColor(holder.itemView.getContext(), com.google.android.material.R.attr.colorSurfaceVariant);
        int colorOnSurface = resolveColor(holder.itemView.getContext(), com.google.android.material.R.attr.colorOnSurface);
        int colorOnSurfaceVariant = resolveColor(holder.itemView.getContext(), com.google.android.material.R.attr.colorOnSurfaceVariant);

        if (holder.itemView instanceof MaterialCardView) {
            ((MaterialCardView) holder.itemView).setCardBackgroundColor(completed ? colorSurfaceVariant : colorSurface);
        }

        if (completed) {
            holder.ivCheck.setImageResource(R.drawable.ic_check_circle);
            holder.ivCheck.setImageTintList(ColorStateList.valueOf(colorOnSurfaceVariant));
            holder.tvTitle.setTextColor(colorOnSurfaceVariant);
            holder.tvTitle.setPaintFlags(holder.tvTitle.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        } else {
            holder.ivCheck.setImageResource(R.drawable.ic_checkbox_outline);
            holder.ivCheck.setImageTintList(ColorStateList.valueOf(colorOnSurfaceVariant));
            holder.tvTitle.setTextColor(colorOnSurface);
            holder.tvTitle.setPaintFlags(holder.tvTitle.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
        }
    }

    private int resolveColor(android.content.Context context, int attrRes) {
        TypedValue value = new TypedValue();
        context.getTheme().resolveAttribute(attrRes, value, true);
        if (value.resourceId != 0) {
            return ContextCompat.getColor(context, value.resourceId);
        }
        return value.data;
    }

    static class TaskViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle;
        TextView tvCategory;
        TextView tvDate;
        ImageView ivCheck;

        TaskViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvPlanTitle);
            if (tvTitle == null) tvTitle = itemView.findViewById(R.id.tvDeadlineTitle);

            tvCategory = itemView.findViewById(R.id.tvCategory);
            tvDate = itemView.findViewById(R.id.tvPlanDate);
            if (tvDate == null) tvDate = itemView.findViewById(R.id.tvDeadlineDate);

            ivCheck = itemView.findViewById(R.id.ivCheckbox);
        }
    }

    static class DividerViewHolder extends RecyclerView.ViewHolder {
        DividerViewHolder(@NonNull View itemView) {
            super(itemView);
        }
    }

    public static class Item {
        public final Task task;
        public final String catName;
        public final int catColor;
        public final int layoutRes;
        public final boolean isDivider;

        public Item(Task task, String catName, int catColor, int layoutRes) {
            this.task = task;
            this.catName = catName;
            this.catColor = catColor;
            this.layoutRes = layoutRes;
            this.isDivider = false;
        }

        public Item(boolean isDivider) {
            this.task = null;
            this.catName = null;
            this.catColor = 0;
            this.layoutRes = 0;
            this.isDivider = true;
        }
    }
}