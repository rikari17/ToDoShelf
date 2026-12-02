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
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.dailycontrol.data.AppDatabase;
import com.example.dailycontrol.data.Category;
import com.example.dailycontrol.data.ColorPair;
import com.example.dailycontrol.data.Event;
import com.example.dailycontrol.data.EventException;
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

    // Разметки для отображения блоков
    private static final int LAYOUT_PLAN = R.layout.item_plan;
    private static final int LAYOUT_DEADLINE = R.layout.item_deadline;
    private static final int LAYOUT_EVENT_WITH_TIME = R.layout.item_event_with_time;
    private static final int LAYOUT_EVENT_WITHOUT_TIME = R.layout.item_event_without_time;

    private LinearLayout weekDaysContainer;
    private LinearLayout eventsContainer;
    private TextView tvDate;
    private TextView tvTitle;
    private ImageView btnPrevWeek;
    private ImageView btnNextWeek;
    private Calendar selectedDate;

    // База данных и поток для запросов
    private AppDatabase db;
    private Executor executor;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_day_overview, container, false);

        // Инициализация БД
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

        // Загружаем реальные задачи вместо тестовых
        loadTasksForDay();

        // Слушаем сигнал обновления от нижней шторки
        getParentFragmentManager().setFragmentResultListener("REQUEST_REFRESH", getViewLifecycleOwner(), (requestKey, result) -> {
            loadTasksForDay(); // Мгновенно перезагружаем список
        });

        return view;
    }

    // Вызывается при возврате на экран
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
            // 1. Обслуживание задач
            db.taskDao().autoMovePlans(todayMidnight);
            long threshold = todayMidnight - 3L * 24 * 60 * 60 * 1000;
            db.taskDao().archiveOldTasks(threshold);

            // 2. Запросы к БД
            List<Task> plans = db.taskDao().getPlansForDay(dateInMillis);
            List<Task> completedForDay = db.taskDao().getCompletedForDay(dateInMillis);
            List<Task> deadlines = db.taskDao().getDeadlinesForDay(dateInMillis, todayMidnight);

            // Запрашиваем события (все, что начались до этого дня включительно)
            List<Event> allEvents = db.eventDao().getEventsUpToDate(dateInMillis);

            List<SectionData> sections = new ArrayList<>();

            // ================= СОБЫТИЯ =================
            List<CardData> scheduleCards = new ArrayList<>();
            List<CardData> eventCards = new ArrayList<>();

            for (Event event : allEvents) {
                if (isEventHappeningOn(event, dateInMillis)) {
                    if (event.hasTime) {
                        scheduleCards.add(buildEventCard(event, LAYOUT_EVENT_WITH_TIME, dateInMillis));
                    } else {
                        eventCards.add(buildEventCard(event, LAYOUT_EVENT_WITHOUT_TIME, dateInMillis));
                    }
                }
            }

            // Сортировка: со временем — по времени начала, без времени — по алфавиту
            scheduleCards.sort((c1, c2) -> {
                String t1 = c1.event.startTime != null ? c1.event.startTime : "00:00";
                String t2 = c2.event.startTime != null ? c2.event.startTime : "00:00";
                return t1.compareTo(t2);
            });
            eventCards.sort((c1, c2) -> c1.event.title.compareToIgnoreCase(c2.event.title));

            // Объединяем расписание и обычные события в один блок
            List<CardData> allEventCards = new ArrayList<>();
            allEventCards.addAll(scheduleCards); // Сначала со временем
            allEventCards.addAll(eventCards);    // Потом без времени
            if (!allEventCards.isEmpty()) sections.add(new SectionData("События", allEventCards));

            // ================= ПЛАНЫ =================
            List<CardData> planCards = new ArrayList<>();
            for (Task task : plans) {
                if (!task.isCompleted) planCards.add(buildCard(task, LAYOUT_PLAN, dateInMillis));
            }
            if (!planCards.isEmpty()) sections.add(new SectionData("Планы", planCards));

            // ================= ВЫПОЛНЕННЫЕ =================
            List<CardData> completedCards = new ArrayList<>();
            for (Task task : completedForDay) {
                completedCards.add(buildCard(task, layoutForType(task), dateInMillis));
            }
            if (!completedCards.isEmpty()) sections.add(new SectionData("Выполненные", completedCards));

            // ================= ДЕДЛАЙНЫ =================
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
        for (int i = 0; i < sections.size(); i++) {
            SectionData section = sections.get(i);

            // 1. Отрисовка карточек текущей секции
            for (CardData data : section.cards) {
                eventsContainer.addView(buildCardView(data));
            }

            // 2. Линия разделитель, если это не последняя секция
            if (i < sections.size() - 1) {
                View divider = new View(getContext());
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        1 // Высота 1dp (можно использовать TypedValue для плотности пикселей)
                );

                // Отступы сверху и снизу для красоты (чтобы линии не липли к карточкам)
                params.setMargins(0, 0, 0, 12);
                divider.setLayoutParams(params);

                // Цвет линии берем из темы
                divider.setBackgroundColor(resolveColor(com.google.android.material.R.attr.colorOnSurfaceVariant));

                eventsContainer.addView(divider);
            }
        }

        // Финальный пустой отступ внизу после всех задач
        addBottomSpacer();
    }

    // Создает View одной карточки по разметке, соответствующей блоку (item_plan / item_deadline)
    private View buildCardView(CardData data) {

        // 1. Отрисовка события со временем (Расписание)
        if (data.layoutRes == LAYOUT_EVENT_WITH_TIME) {
            View card = LayoutInflater.from(getContext()).inflate(R.layout.item_event_with_time, eventsContainer, false);

            // Название
            ((TextView) card.findViewById(R.id.tvEventTitle)).setText(data.event.title);

            // Выводим время начала (tvStartTime) и окончания (tvEndTime)
            TextView tvStart = card.findViewById(R.id.tvStartTime);
            TextView tvEnd = card.findViewById(R.id.tvEndTime);

            tvStart.setText(data.event.startTime != null ? data.event.startTime : "");
            tvEnd.setText(data.event.endTime != null ? data.event.endTime : "");

            // Категория
            TextView tvCat = card.findViewById(R.id.tvCategory);
            tvCat.setText(data.catName);
            tvCat.setTextColor(data.catColor);

            card.setOnClickListener(v -> openEditEvent(data.event.id, data.displayDate));
            return card;
        }

        // 2. Отрисовка события без времени
        if (data.layoutRes == LAYOUT_EVENT_WITHOUT_TIME) {
            View card = LayoutInflater.from(getContext()).inflate(R.layout.item_event_without_time, eventsContainer, false);
            ((TextView) card.findViewById(R.id.tvEventTitle)).setText(data.event.title);

            TextView tvCat = card.findViewById(R.id.tvCategory);
            tvCat.setText(data.catName);
            tvCat.setTextColor(data.catColor);

            card.setOnClickListener(v -> openEditEvent(data.event.id, data.displayDate));
            return card;
        }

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

    // Открытие промежуточного экрана перед редактированием задачи
    private void openEditTask(long taskId) {
        ItemDetailsBottomSheetFragment sheet =
                ItemDetailsBottomSheetFragment.newInstance(taskId, false);
        sheet.show(getParentFragmentManager(), "ItemDetailsBottomSheet");
    }

    // Открытие промежуточного экрана перед редактированием события
    // 🆕 Передаём дату вхождения, чтобы шторка могла предложить "Удалить только это"
    private void openEditEvent(long eventId, long displayDate) {
        ItemDetailsBottomSheetFragment sheet =
                ItemDetailsBottomSheetFragment.newInstance(eventId, true, false, displayDate);
        sheet.show(getParentFragmentManager(), "ItemDetailsBottomSheet");
    }

    // Вспомогательные классы: данные карточки и секции, подготовленные в фоновом потоке
    private static class CardData {
        final Task task;   // для планов, дедлайнов, задач
        final Event event; // для событий
        final String catName;
        final int catColor;
        final int layoutRes;
        final long displayDate;

        // Конструктор для Задач
        CardData(Task task, String catName, int catColor, int layoutRes, long displayDate) {
            this.task = task;
            this.event = null;
            this.catName = catName;
            this.catColor = catColor;
            this.layoutRes = layoutRes;
            this.displayDate = displayDate;
        }

        // Конструктор для Событий
        CardData(Event event, String catName, int catColor, int layoutRes, long displayDate) {
            this.task = null;
            this.event = event;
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

    // Проверка, попадает ли событие на выбранный день (с учетом повторений и исключений)
    private boolean isEventHappeningOn(Event event, long targetDateMillis) {
        // 🆕 Сначала проверяем исключения — если эта дата в списке исключений, событие не показываем
        List<EventException> exceptions = db.eventExceptionDao().getExceptionsForEvent(event.id);
        for (EventException ex : exceptions) {
            if (ex.exceptionDate == targetDateMillis) return false;
        }

        if (event.recurrenceType == 0) return event.eventDate == targetDateMillis;

        Calendar startCal = Calendar.getInstance();
        startCal.setTimeInMillis(event.eventDate);

        Calendar targetCal = Calendar.getInstance();
        targetCal.setTimeInMillis(targetDateMillis);

        if (targetCal.before(startCal) && !isSameDay(startCal, targetCal)) return false;

        long diffInMillis = targetDateMillis - event.eventDate;
        long diffInDays = diffInMillis / (1000 * 60 * 60 * 24);

        switch (event.recurrenceType) {
            case 1: return true; // Каждый день
            case 2: return diffInDays % 2 == 0; // Через день
            case 3: return startCal.get(Calendar.DAY_OF_WEEK) == targetCal.get(Calendar.DAY_OF_WEEK); // Каждую неделю
            case 4: return startCal.get(Calendar.DAY_OF_WEEK) == targetCal.get(Calendar.DAY_OF_WEEK) && (diffInDays / 7) % 2 == 0; // Каждые две недели
            default: return false;
        }
    }

    // Собирает данные карточки события (цвет категории)
    private CardData buildEventCard(Event event, int layoutRes, long displayDate) {
        Category category = db.categoryDao().getCategoryById(event.categoryId);
        String catName = (category != null) ? category.name : "Без категории";
        int catColor = Color.parseColor("#757575");

        if (category != null) {
            ColorPair cp = db.colorPairDao().getColorPairById(category.colorPairId);
            if (cp != null) {
                try {
                    catColor = Color.parseColor(cp.colorDark);
                } catch (IllegalArgumentException ignored) {}
            }
        }
        return new CardData(event, catName, catColor, layoutRes, displayDate);
    }

    // Добавляет пустой отступ внизу, равный половине 50dp
    private void addBottomSpacer() {
        View spacer = new View(getContext());

        // 50dp — это ровно половина от HOUR_HEIGHT_DP (100dp) из ScheduleFragment
        int halfHourHeightPx = (int) (62 * getResources().getDisplayMetrics().density);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                halfHourHeightPx
        );
        spacer.setLayoutParams(params);
        eventsContainer.addView(spacer);
    }
}