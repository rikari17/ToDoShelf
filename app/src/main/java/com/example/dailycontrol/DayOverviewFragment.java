package com.example.dailycontrol;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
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
import com.google.android.material.card.MaterialCardView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class DayOverviewFragment extends Fragment {

    // Разметки для отображения блоков: план -> item_plan, дедлайн -> item_deadline
    private static final int LAYOUT_PLAN = R.layout.item_plan;
    private static final int LAYOUT_DEADLINE = R.layout.item_deadline;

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

    // Загрузка реальных задач из БД и отрисовка согласно ФТ-4.6:
    // 1. Планы на выбранный день -> 2. Выполненные дела за выбранный день -> 3. Дедлайны
    private void loadTasksForDay() {
        final long dateInMillis = selectedDate.getTimeInMillis();
        final long todayMidnight = getTodayMidnight();

        executor.execute(() -> {
            // Обслуживание — от сегодня
            db.taskDao().autoMovePlans(todayMidnight);
            long threshold = todayMidnight - 3L * 24 * 60 * 60 * 1000;
            db.taskDao().archiveOldTasks(threshold);

            // Выборки — свои методы для обзора
            List<Task> plans          = db.taskDao().getPlansForDay(dateInMillis);
            List<Task> completedForDay = db.taskDao().getCompletedForDay(dateInMillis);
            List<Task> deadlines      = db.taskDao().getDeadlinesForDay(dateInMillis, todayMidnight);

            List<SectionData> sections = new ArrayList<>();

            // 1. Планы: только невыполненные (в выборке все планы дня; фильтр по isCompleted)
            List<CardData> planCards = new ArrayList<>();
            for (Task task : plans) {
                if (!task.isCompleted) planCards.add(buildCard(task, LAYOUT_PLAN, dateInMillis));
            }
            if (!planCards.isEmpty()) sections.add(new SectionData("Планы", planCards));

            // 2. Выполненные: правило 1 уже в SQL (completedDate = dateInMillis)
            List<CardData> completedCards = new ArrayList<>();
            for (Task task : completedForDay) {
                completedCards.add(buildCard(task, layoutForType(task), dateInMillis));
            }
            if (!completedCards.isEmpty()) sections.add(new SectionData("Выполненные", completedCards));

            // 3. Дедлайны: выборка уже даёт правила 2 и 3 (и только isCompleted = 0)
            List<CardData> deadlineCards = new ArrayList<>();
            for (Task task : deadlines) {
                deadlineCards.add(buildCard(task, LAYOUT_DEADLINE, dateInMillis));
            }
            if (!deadlineCards.isEmpty()) sections.add(new SectionData("Дедлайны", deadlineCards));

            if (!isAdded()) return;
            requireActivity().runOnUiThread(() -> {
                if (!isAdded()) return;
                renderSections(sections);
            });
        });
    }

    // Собирает данные карточки (цвет категории и разметка) — вызывается только в фоновом потоке
    private CardData buildCard(Task task, int layoutRes, long displayDate) {
        Category category = db.categoryDao().getCategoryById(task.categoryId);
        String catName = (category != null) ? category.name : "Без категории";
        int catColor = Color.parseColor("#757575"); // Дефолтный серый

        if (category != null) {
            ColorPair cp = db.colorPairDao().getColorPairById(category.colorPairId);
            if (cp != null) {
                try {
                    catColor = Color.parseColor(cp.colorDark);
                } catch (IllegalArgumentException ignored) {
                    // некорректный HEX — оставляем дефолтный серый
                }
            }
        }
        return new CardData(task, catName, catColor, layoutRes, displayDate);
    }

    // Разметка по типу дела: дедлайн -> item_deadline, план/задача -> item_plan
    private static int layoutForType(Task task) {
        return task.type == 2 ? LAYOUT_DEADLINE : LAYOUT_PLAN;
    }

    // Отрисовка секций в UI-потоке
    private void renderSections(List<SectionData> sections) {
        eventsContainer.removeAllViews();

        if (sections.isEmpty()) {
            TextView emptyView = new TextView(getContext());
            emptyView.setText("На этот день задач нет");
            emptyView.setTextColor(ContextCompat.getColor(requireContext(), R.color.gray_medium));
            emptyView.setTextSize(20);
            emptyView.setGravity(Gravity.CENTER);
            emptyView.setPadding(32, 32, 32, 32);

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            params.topMargin = 100;
            emptyView.setLayoutParams(params);

            eventsContainer.addView(emptyView);
            return;
        }

        // Заголовки разделов не отображаются — различие только во внутреннем порядке (ФТ-4.6)
        for (SectionData section : sections) {
            for (CardData data : section.cards) {
                eventsContainer.addView(buildCardView(data));
            }
        }
    }

    // Создает View одной карточки по разметке, соответствующей блоку (item_plan / item_deadline)
    private View buildCardView(CardData data) {
        Task task = data.task;

        // Отрисовка дедлайна — разметка item_deadline
        if (data.layoutRes == LAYOUT_DEADLINE) {
            View card = LayoutInflater.from(getContext()).inflate(R.layout.item_deadline, eventsContainer, false);
            ((TextView) card.findViewById(R.id.tvDeadlineTitle)).setText(task.title);

            TextView tvCat = card.findViewById(R.id.tvCategory);
            tvCat.setText(data.catName);
            tvCat.setTextColor(data.catColor);

            // День дедлайна справа в формате дд.мм; просроченный — красным (ФТ-1.2)
            SimpleDateFormat sdf = new SimpleDateFormat("dd.MM", new Locale("ru"));
            String dateStr = sdf.format(new Date(task.assignedDate));
            TextView tvDateDeadline = card.findViewById(R.id.tvDeadlineDate);
            tvDateDeadline.setText("до " + dateStr);

            boolean overdue = !task.isCompleted && task.assignedDate < getTodayMidnight();
            tvDateDeadline.setTextColor(ContextCompat.getColor(requireContext(),
                    overdue ? R.color.overdue_red : R.color.gray_medium));

            // Чекбокс слева: по клику задача отмечается/снимается с выполнения.
            ImageView ivCheck = card.findViewById(R.id.ivCheckbox);
            TextView tvDeadlineTitle = card.findViewById(R.id.tvDeadlineTitle);
            applyCompletedStyle(card, ivCheck, tvDeadlineTitle, task.isCompleted);

            ivCheck.setOnClickListener(v -> toggleCompletion(task, card, ivCheck, tvDeadlineTitle));
            card.setOnClickListener(v -> openEditTask(task.id));
            return card;
        }

        // ПЛАН / ЗАДАЧА (в т.ч. выполненные) — разметка item_plan
        View card = LayoutInflater.from(getContext()).inflate(R.layout.item_plan, eventsContainer, false);

        TextView tvTitleTask = card.findViewById(R.id.tvPlanTitle);
        tvTitleTask.setText(task.title);

        TextView tvCat = card.findViewById(R.id.tvCategory);
        tvCat.setText(data.catName);
        tvCat.setTextColor(data.catColor);

        TextView tvPlanDate = card.findViewById(R.id.tvPlanDate); // ID из вашей разметки item_plan.xml
        if (task.autoMove && task.originalDate != 0 && task.originalDate != data.displayDate) {
            // Если дата изначальной привязки отличается от сегодняшней — показываем её
            SimpleDateFormat sdf = new SimpleDateFormat("dd.MM", new Locale("ru"));
            tvPlanDate.setText(sdf.format(new Date(task.originalDate)));
            tvPlanDate.setVisibility(View.VISIBLE);
        } else {
            // Иначе скрываем
            tvPlanDate.setVisibility(View.GONE);
        }

        ImageView ivCheck = card.findViewById(R.id.ivCheckbox);

        // Чекбокс слева: по клику задача отмечается/снимается с выполнения.
        applyCompletedStyle(card, ivCheck, tvTitleTask, task.isCompleted);

        ivCheck.setOnClickListener(v -> toggleCompletion(task, card, ivCheck, tvTitleTask));
        card.setOnClickListener(v -> openEditTask(task.id));
        return card;
    }

    // Единое визуальное отображение выполненной задачи для дедлайна и плана:
    // - кружок ic_checkbox_outline меняется на ic_check_circle;
    // - фон карточки — ?attr/colorSurfaceVariant;
    // - цвет текста и кружочка слева — ?attr/colorOnSurfaceVariant.
    private void applyCompletedStyle(View card, ImageView ivCheck, TextView tvTitle, boolean completed) {
        // Фон выполненной карточки — ?attr/colorSurfaceVariant, обычной — ?attr/colorSurface
        if (card instanceof MaterialCardView) {
            ((MaterialCardView) card).setCardBackgroundColor(
                    resolveColor(completed ? com.google.android.material.R.attr.colorSurfaceVariant : com.google.android.material.R.attr.colorSurface));
        }

        if (completed) {
            ivCheck.setImageResource(R.drawable.ic_check_circle);
            ivCheck.setImageTintList(ColorStateList.valueOf(resolveColor(com.google.android.material.R.attr.colorOnSurfaceVariant)));
            tvTitle.setTextColor(resolveColor(com.google.android.material.R.attr.colorOnSurfaceVariant));
            tvTitle.setPaintFlags(tvTitle.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        } else {
            ivCheck.setImageResource(R.drawable.ic_checkbox_outline);
            ivCheck.setImageTintList(ColorStateList.valueOf(resolveColor(com.google.android.material.R.attr.colorOnSurfaceVariant)));
            tvTitle.setTextColor(resolveColor(com.google.android.material.R.attr.colorOnSurface));
            tvTitle.setPaintFlags(tvTitle.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
        }
    }

    // Разрешает цвет по атрибуту текущей темы (значение меняется вместе с темой)
    private int resolveColor(int attrRes) {
        TypedValue value = new TypedValue();
        requireContext().getTheme().resolveAttribute(attrRes, value, true);
        if (value.resourceId != 0) {
            return ContextCompat.getColor(requireContext(), value.resourceId);
        }
        return value.data;
    }

    // Переключение отметки «выполнено» по клику на кружок (ФТ-1.1 / ФТ-2.9):
    // повторный клик снимает отметку о выполнении
    private void toggleCompletion(Task task, View card, ImageView ivCheck, TextView tvTitle) {
        ivCheck.setEnabled(false); // защита от двойного тапа до перерисовки

        executor.execute(() -> {
            long now = System.currentTimeMillis();
            Calendar today = Calendar.getInstance();
            today.set(Calendar.HOUR_OF_DAY, 0);
            today.set(Calendar.MINUTE, 0);
            today.set(Calendar.SECOND, 0);
            today.set(Calendar.MILLISECOND, 0);

            if (!task.isCompleted) {
                // Пометка выполненным: completedDate = текущий день
                db.taskDao().completeTask(task.id, today.getTimeInMillis());
            } else {
                // Снятие отметки выполнения
                db.taskDao().uncompleteTask(task.id);
            }

            if (!isAdded()) return;
            requireActivity().runOnUiThread(() -> {
                if (!isAdded()) return;
                // Обновляем локальную копию и внешний вид карточки сразу
                task.isCompleted = !task.isCompleted;
                task.completedDate = task.isCompleted ? now : null;
                applyCompletedStyle(card, ivCheck, tvTitle, task.isCompleted);
                ivCheck.setEnabled(true);
                // Перезагружаем список: выполненные дела перемещаются в свою секцию
                loadTasksForDay();
            });
        });
    }

    // Открытие экрана редактирования
    private void openEditTask(long taskId) {
        Intent intent = new Intent(requireContext(), NewTaskActivity.class);
        intent.putExtra("TASK_ID", taskId);
        startActivity(intent);
    }

    // Вспомогательные классы: данные карточки и секции, подготовленные в фоновом потоке
    private static class CardData {
        final Task task;
        final String catName;
        final int catColor;
        final int layoutRes; // разметка блока: item_plan или item_deadline
        final long displayDate;  // отрисовываемый день

        CardData(Task task, String catName, int catColor, int layoutRes, long displayDate) {
            this.task = task;
            this.catName = catName;
            this.catColor = catColor;
            this.layoutRes = layoutRes;
            this.displayDate = displayDate;
        }
    }

    private static class SectionData {
        final String title;
        final List<CardData> cards;

        SectionData(String title, List<CardData> cards) {
            this.title = title;
            this.cards = cards;
        }
    }

    private long getTodayMidnight() {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }
}