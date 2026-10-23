package com.example.dailycontrol;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.dailycontrol.data.AppDatabase;
import com.example.dailycontrol.data.Category;
import com.example.dailycontrol.data.ColorPair;
import com.example.dailycontrol.data.Task;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class DayOverviewFragment extends Fragment {

    private LinearLayout weekDaysContainer;
    private LinearLayout eventsContainer;
    private TextView tvDate;
    private TextView tvTitle;
    private ImageView btnPrevWeek;
    private ImageView btnNextWeek;
    private Calendar selectedDate;

    // 🆕 ДОБАВЛЕНО: База данных и поток для запросов
    private AppDatabase db;
    private Executor executor;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_day_overview, container, false);

        // 🆕 Инициализация БД
        db = AppDatabase.getInstance(requireContext());
        executor = Executors.newSingleThreadExecutor();

        weekDaysContainer = view.findViewById(R.id.weekDaysContainer);
        eventsContainer = view.findViewById(R.id.eventsContainer);
        tvDate = view.findViewById(R.id.tvDate);
        tvTitle = view.findViewById(R.id.tvTitle);
        btnPrevWeek = view.findViewById(R.id.btnPrevWeek);
        btnNextWeek = view.findViewById(R.id.btnNextWeek);

        selectedDate = Calendar.getInstance();
        selectedDate.set(Calendar.HOUR_OF_DAY, 0);
        selectedDate.set(Calendar.MINUTE, 0);
        selectedDate.set(Calendar.SECOND, 0);
        selectedDate.set(Calendar.MILLISECOND, 0);
        tvTitle.setText("Обзор дня");

        btnPrevWeek.setOnClickListener(v -> {
            selectedDate.add(Calendar.DAY_OF_MONTH, -7);
            selectedDate.set(Calendar.HOUR_OF_DAY, 0);
            selectedDate.set(Calendar.MINUTE, 0);
            selectedDate.set(Calendar.SECOND, 0);
            selectedDate.set(Calendar.MILLISECOND, 0);
            drawWeekDays();
            updateDateDisplay();
            loadTasksForDay();
        });

        btnNextWeek.setOnClickListener(v -> {
            selectedDate.add(Calendar.DAY_OF_MONTH, 7);
            selectedDate.set(Calendar.HOUR_OF_DAY, 0);
            selectedDate.set(Calendar.MINUTE, 0);
            selectedDate.set(Calendar.SECOND, 0);
            selectedDate.set(Calendar.MILLISECOND, 0);
            drawWeekDays();
            updateDateDisplay();
            loadTasksForDay();
        });

        drawWeekDays();
        updateDateDisplay();

        // 🆕 Загружаем реальные задачи вместо тестовых
        loadTasksForDay();

        return view;
    }

    // 🆕 ВЫЗЫВАЕТСЯ ПРИ ВОЗВРАТЕ НА ЭКРАН (например, после сохранения/удаления задачи)
    @Override
    public void onResume() {
        super.onResume();
        loadTasksForDay();
    }

    private void drawWeekDays() {
        weekDaysContainer.removeAllViews();

        // Находим начало недели (понедельник)
        Calendar weekStart = (Calendar) selectedDate.clone();
        weekStart.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);

        // Создаем 7 дней
        for (int i = 0; i < 7; i++) {
            Calendar day = (Calendar) weekStart.clone();
            day.add(Calendar.DAY_OF_MONTH, i);

            // Контейнер для дня
            LinearLayout dayLayout = new LinearLayout(getContext());
            dayLayout.setOrientation(LinearLayout.VERTICAL);
            dayLayout.setGravity(android.view.Gravity.CENTER);

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            params.weight = 1;
            dayLayout.setLayoutParams(params);
            dayLayout.setPadding(4, 8, 4, 8);

            boolean isSelected = isSameDay(day, selectedDate);

            // Белый кружок для выбранного дня
            if (isSelected) {
                GradientDrawable background = new GradientDrawable();
                background.setColor(Color.WHITE);
                background.setCornerRadius(100);
                dayLayout.setBackground(background);
            }

            // Число
            TextView tvDayNumber = new TextView(getContext());
            tvDayNumber.setText(String.valueOf(day.get(Calendar.DAY_OF_MONTH)));
            tvDayNumber.setTextSize(18);
            tvDayNumber.setGravity(android.view.Gravity.CENTER);

            if (isSelected) {
                tvDayNumber.setTextColor(Color.BLACK);
                tvDayNumber.setTypeface(null, android.graphics.Typeface.BOLD);
            } else {
                tvDayNumber.setTextColor(Color.parseColor("#424242"));
            }

            // День недели
            TextView tvDayName = new TextView(getContext());
            String[] dayNames = {"пн", "вт", "ср", "чт", "пт", "сб", "вс"};
            tvDayName.setText(dayNames[i]);
            tvDayName.setTextSize(12);
            tvDayName.setGravity(android.view.Gravity.CENTER);

            if (isSelected) {
                tvDayName.setTextColor(Color.BLACK);
                tvDayName.setTypeface(null, android.graphics.Typeface.BOLD);
            } else {
                tvDayName.setTextColor(Color.parseColor("#424242"));
            }

            dayLayout.addView(tvDayNumber);
            dayLayout.addView(tvDayName);
            weekDaysContainer.addView(dayLayout);

            // Клик по дню
            dayLayout.setOnClickListener(v -> {
                selectedDate = (Calendar) day.clone();
                selectedDate.set(Calendar.HOUR_OF_DAY, 0);
                selectedDate.set(Calendar.MINUTE, 0);
                selectedDate.set(Calendar.SECOND, 0);
                selectedDate.set(Calendar.MILLISECOND, 0);
                drawWeekDays();
                updateDateDisplay();
                loadTasksForDay();
            });
        }
    }


    private void updateDateDisplay() {
        SimpleDateFormat dateFormat = new SimpleDateFormat("LLLL, yyyy", new Locale("ru"));
        String dateText = dateFormat.format(selectedDate.getTime());
        dateText = dateText.substring(0, 1).toUpperCase() + dateText.substring(1);
        tvDate.setText(dateText);
    }

    private boolean isSameDay(Calendar cal1, Calendar cal2) {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR);
    }

    // 🆕 ИСПРАВЛЕННЫЙ МЕТОД: Загрузка реальных задач из БД
    private void loadTasksForDay() {
        long dateInMillis = selectedDate.getTimeInMillis();

        executor.execute(() -> {
            // 1. Получаем задачи из БД
            List<Task> plans = db.taskDao().getPlansForDay(dateInMillis);
            List<Task> deadlines = db.taskDao().getDeadlinesForDay(dateInMillis);
            List<Task> completed = db.taskDao().getCompletedForDay(dateInMillis);

            // Объединяем в один список для отображения
            List<Task> allTasks = new ArrayList<>();
            allTasks.addAll(plans);
            allTasks.addAll(deadlines);
            allTasks.addAll(completed);

            requireActivity().runOnUiThread(() -> {
                // 🆕 ПЕРЕНЕСЕНО СЮДА: Очищаем контейнер прямо перед отрисовкой.
                // Это гарантированно предотвращает дублирование при наложении потоков.
                eventsContainer.removeAllViews();

                if (allTasks.isEmpty()) {
                    TextView emptyView = new TextView(getContext());
                    emptyView.setText("На этот день задач нет");
                    emptyView.setTextColor(ContextCompat.getColor(requireContext(), R.color.gray_medium));
                    emptyView.setTextSize(20);
                    emptyView.setGravity(Gravity.CENTER);
                    emptyView.setPadding(32, 32, 32, 32);

                    // 🆕 Просто отступ сверху 200dp
                    LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    );
                    params.topMargin = 100;
                    emptyView.setLayoutParams(params);

                    eventsContainer.addView(emptyView);
                    return;
                }

                for (Task task : allTasks) {
                    // Получаем данные категории для отображения
                    Category category = db.categoryDao().getCategoryById(task.categoryId);
                    String catName = (category != null) ? category.name : "Без категории";
                    int catColor = Color.parseColor("#757575"); // Дефолтный серый

                    if (category != null) {
                        ColorPair cp = db.colorPairDao().getColorPairById(category.colorPairId);
                        if (cp != null) {
                            catColor = Color.parseColor(cp.colorDark);
                        }
                    }

                    // 2. Отрисовываем карточку в зависимости от типа
                    if (task.type == 1) {
                        // ПЛАН
                        View card = LayoutInflater.from(getContext()).inflate(R.layout.item_plan, eventsContainer, false);
                        ((TextView) card.findViewById(R.id.tvPlanTitle)).setText(task.title);

                        TextView tvCat = card.findViewById(R.id.tvCategory);
                        tvCat.setText(catName);
                        tvCat.setTextColor(catColor);

                        card.setOnClickListener(v -> openEditTask(task.id));
                        eventsContainer.addView(card);

                    } else if (task.type == 2) {
                        // ДЕДЛАЙН
                        View card = LayoutInflater.from(getContext()).inflate(R.layout.item_deadline, eventsContainer, false);
                        ((TextView) card.findViewById(R.id.tvDeadlineTitle)).setText(task.title);

                        TextView tvCat = card.findViewById(R.id.tvCategory);
                        tvCat.setText(catName);
                        tvCat.setTextColor(catColor);

                        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM", new Locale("ru"));
                        String dateStr = sdf.format(new Date(task.assignedDate));
                        TextView tvDateDeadline = card.findViewById(R.id.tvDeadlineDate);
                        tvDateDeadline.setText("до " + dateStr);

                        if (task.assignedDate < System.currentTimeMillis() && !task.isCompleted) {
                            tvDateDeadline.setTextColor(ContextCompat.getColor(requireContext(), R.color.overdue_red));
                        } else {
                            tvDateDeadline.setTextColor(ContextCompat.getColor(requireContext(), R.color.gray_medium));
                        }

                        card.setOnClickListener(v -> openEditTask(task.id));
                        eventsContainer.addView(card);

                    } else if (task.isCompleted) {
                        // ВЫПОЛНЕННАЯ ЗАДАЧА
                        View card = LayoutInflater.from(getContext()).inflate(R.layout.item_plan, eventsContainer, false);

                        TextView tvTitleTask = card.findViewById(R.id.tvPlanTitle);
                        tvTitleTask.setText(task.title);
                        tvTitleTask.setPaintFlags(tvTitleTask.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);

                        TextView tvCat = card.findViewById(R.id.tvCategory);
                        tvCat.setText(catName);
                        tvCat.setTextColor(catColor);

                        ImageView ivCheck = card.findViewById(R.id.ivCheckbox);
                        ivCheck.setImageResource(R.drawable.ic_check_circle);

                        card.setOnClickListener(v -> openEditTask(task.id));
                        eventsContainer.addView(card);
                    }
                }
            });
        });
    }

    // 🆕 МЕТОД: Открытие экрана редактирования
    private void openEditTask(long taskId) {
        Intent intent = new Intent(requireContext(), NewTaskActivity.class);
        intent.putExtra("TASK_ID", taskId);
        startActivity(intent);
    }
}