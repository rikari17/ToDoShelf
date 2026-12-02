package com.example.dailycontrol;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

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

public class CategoryOverviewActivity extends AppCompatActivity {

    private static final int LAYOUT_PLAN = R.layout.item_plan;
    private static final int LAYOUT_DEADLINE = R.layout.item_deadline;
    private static final int LAYOUT_EVENT_WITH_TIME = R.layout.item_event_with_time;
    private static final int LAYOUT_EVENT_WITHOUT_TIME = R.layout.item_event_without_time;

    private long categoryId;
    private String categoryName;
    private int colorLight;
    private int colorDark;

    private AppDatabase db;
    private Executor executor;

    private LinearLayout eventsContainer;
    private TextView tvTitle;
    private TextView tvDescription;
    private TextView tvEmptyState;
    private View headerDivider;
    private MaterialCardView cardDescription;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_category_overview);

        db = AppDatabase.getInstance(this);
        executor = Executors.newSingleThreadExecutor();

        categoryId = getIntent().getLongExtra("CATEGORY_ID", -1);
        if (categoryId == -1) {
            finish();
            return;
        }

        eventsContainer = findViewById(R.id.eventsContainer);
        tvTitle = findViewById(R.id.tvTitle);
        tvDescription = findViewById(R.id.tvDescription);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        headerDivider = findViewById(R.id.headerDivider);
        cardDescription = findViewById(R.id.cardDescription);
        ImageView btnBack = findViewById(R.id.btnBack);

        btnBack.setOnClickListener(v -> finish());

        loadCategoryData();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadCategoryData();
    }

    private void loadCategoryData() {
        executor.execute(() -> {
            Category category = db.categoryDao().getCategoryById(categoryId);
            if (category == null) {
                runOnUiThread(this::finish);
                return;
            }

            categoryName = category.name;
            String description = category.description;

            ColorPair colorPair = db.colorPairDao().getColorPairById(category.colorPairId);
            colorLight = Color.parseColor("#E0E0E0");
            colorDark = Color.parseColor("#757575");
            if (colorPair != null) {
                try {
                    colorLight = Color.parseColor(colorPair.colorLight);
                    colorDark = Color.parseColor(colorPair.colorDark);
                } catch (IllegalArgumentException ignored) {}
            }

            // Обслуживание задач
            long todayMidnight = getTodayMidnight();
            db.taskDao().autoMovePlans(todayMidnight);
            long threshold = todayMidnight - 3L * 24 * 60 * 60 * 1000;
            db.taskDao().archiveOldTasks(threshold);

            // Загрузка данных
            List<Task> allTasks = db.taskDao().getNonArchivedTasksByCategoryId(categoryId);
            List<Event> allEvents = db.eventDao().getEventsByCategoryId(categoryId);

            List<SectionData> sections = new ArrayList<>();

            // Планы (type=1, не выполненные)
            List<CardData> planCards = new ArrayList<>();
            for (Task task : allTasks) {
                if (task.type == 1 && !task.isCompleted) {
                    planCards.add(buildCard(task, LAYOUT_PLAN, todayMidnight));
                }
            }
            planCards.sort((c1, c2) -> Long.compare(c1.task.assignedDate, c2.task.assignedDate));
            if (!planCards.isEmpty()) sections.add(new SectionData("Планы", planCards));

            // Дедлайны (type=2)
            List<CardData> deadlineCards = new ArrayList<>();
            for (Task task : allTasks) {
                if (task.type == 2) {
                    deadlineCards.add(buildCard(task, LAYOUT_DEADLINE, todayMidnight));
                }
            }
            deadlineCards.sort((c1, c2) -> Long.compare(c1.task.assignedDate, c2.task.assignedDate));
            if (!deadlineCards.isEmpty()) sections.add(new SectionData("Дедлайны", deadlineCards));

            // События со временем (расписание)
            List<CardData> scheduleCards = new ArrayList<>();
            List<CardData> eventCards = new ArrayList<>();

            for (Event event : allEvents) {
                long nextOccurrence = getNextOccurrence(event, todayMidnight);
                if (nextOccurrence != -1) {
                    if (event.hasTime) {
                        scheduleCards.add(buildEventCard(event, LAYOUT_EVENT_WITH_TIME, nextOccurrence));
                    } else {
                        eventCards.add(buildEventCard(event, LAYOUT_EVENT_WITHOUT_TIME, nextOccurrence));
                    }
                }
            }

            scheduleCards.sort((c1, c2) -> {
                String t1 = c1.event.startTime != null ? c1.event.startTime : "00:00";
                String t2 = c2.event.startTime != null ? c2.event.startTime : "00:00";
                return t1.compareTo(t2);
            });
            eventCards.sort((c1, c2) -> c1.event.title.compareToIgnoreCase(c2.event.title));

            if (!scheduleCards.isEmpty() || !eventCards.isEmpty()) {
                List<CardData> allEventCards = new ArrayList<>();
                allEventCards.addAll(scheduleCards);
                allEventCards.addAll(eventCards);
                sections.add(new SectionData("События", allEventCards));
            }

            // Задачи (type=3)
            List<CardData> taskCards = new ArrayList<>();
            for (Task task : allTasks) {
                if (task.type == 3) {
                    taskCards.add(buildCard(task, LAYOUT_PLAN, todayMidnight));
                }
            }
            taskCards.sort((c1, c2) -> c1.task.title.compareToIgnoreCase(c2.task.title));
            if (!taskCards.isEmpty()) sections.add(new SectionData("Задачи", taskCards));

            final String finalDescription = description;
            runOnUiThread(() -> {
                tvTitle.setText(categoryName);
                tvTitle.setTextColor(resolveColor(com.google.android.material.R.attr.colorOnSurface));

                // Фон заголовка и линия — цвета самой категории (из БД), это не тема
                findViewById(R.id.headerContainer).setBackgroundColor(colorLight);
                headerDivider.setBackgroundColor(colorDark);

                // Описание
                if (finalDescription != null && !finalDescription.isEmpty()) {
                    tvDescription.setText(finalDescription);
                    cardDescription.setVisibility(View.VISIBLE);
                } else {
                    cardDescription.setVisibility(View.GONE);
                }

                renderSections(sections);
            });
        });
    }

    private void renderSections(List<SectionData> sections) {
        eventsContainer.removeAllViews();

        if (sections.isEmpty()) {
            tvEmptyState.setVisibility(View.VISIBLE);
            return;
        }

        tvEmptyState.setVisibility(View.GONE);

        for (int i = 0; i < sections.size(); i++) {
            SectionData section = sections.get(i);

            for (CardData data : section.cards) {
                eventsContainer.addView(buildCardView(data));
            }

            if (i < sections.size() - 1) {
                View divider = new View(this);
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 1);
                params.setMargins(0, 0, 0, 12);
                divider.setLayoutParams(params);
                divider.setBackgroundColor(resolveColor(com.google.android.material.R.attr.colorOnSurfaceVariant));
                eventsContainer.addView(divider);
            }
        }

        addBottomSpacer();
    }

    private View buildCardView(CardData data) {
        if (data.layoutRes == LAYOUT_EVENT_WITH_TIME) {
            View card = LayoutInflater.from(this).inflate(R.layout.item_event_with_time, eventsContainer, false);
            ((TextView) card.findViewById(R.id.tvEventTitle)).setText(data.event.title);

            TextView tvStart = card.findViewById(R.id.tvStartTime);
            TextView tvEnd = card.findViewById(R.id.tvEndTime);
            tvStart.setText(data.event.startTime != null ? data.event.startTime : "");
            tvEnd.setText(data.event.endTime != null ? data.event.endTime : "");

            TextView tvCat = card.findViewById(R.id.tvCategory);
            tvCat.setText(data.catName);
            tvCat.setTextColor(data.catColor);

            card.setOnClickListener(v -> openEditEvent(data.event.id, data.displayDate));
            return card;
        }

        if (data.layoutRes == LAYOUT_EVENT_WITHOUT_TIME) {
            View card = LayoutInflater.from(this).inflate(R.layout.item_event_without_time, eventsContainer, false);
            ((TextView) card.findViewById(R.id.tvEventTitle)).setText(data.event.title);

            TextView tvCat = card.findViewById(R.id.tvCategory);
            tvCat.setText(data.catName);
            tvCat.setTextColor(data.catColor);

            card.setOnClickListener(v -> openEditEvent(data.event.id, data.displayDate));
            return card;
        }

        Task task = data.task;

        if (data.layoutRes == LAYOUT_DEADLINE) {
            View card = LayoutInflater.from(this).inflate(R.layout.item_deadline, eventsContainer, false);
            ((TextView) card.findViewById(R.id.tvDeadlineTitle)).setText(task.title);

            TextView tvCat = card.findViewById(R.id.tvCategory);
            tvCat.setText(data.catName);
            tvCat.setTextColor(data.catColor);

            SimpleDateFormat sdf = new SimpleDateFormat("dd.MM", new Locale("ru"));
            String dateStr = sdf.format(new Date(task.assignedDate));
            TextView tvDateDeadline = card.findViewById(R.id.tvDeadlineDate);
            tvDateDeadline.setText("до " + dateStr);

            boolean overdue = !task.isCompleted && task.assignedDate < getTodayMidnight();
            tvDateDeadline.setTextColor(ContextCompat.getColor(this,
                    overdue ? R.color.overdue_red : R.color.gray_medium));

            ImageView ivCheck = card.findViewById(R.id.ivCheckbox);
            TextView tvDeadlineTitle = card.findViewById(R.id.tvDeadlineTitle);
            applyCompletedStyle(card, ivCheck, tvDeadlineTitle, task.isCompleted);

            ivCheck.setOnClickListener(v -> toggleCompletion(task, card, ivCheck, tvDeadlineTitle));
            card.setOnClickListener(v -> openEditTask(task.id));
            return card;
        }

        // План или задача
        View card = LayoutInflater.from(this).inflate(R.layout.item_plan, eventsContainer, false);
        TextView tvTitleTask = card.findViewById(R.id.tvPlanTitle);
        tvTitleTask.setText(task.title);

        TextView tvCat = card.findViewById(R.id.tvCategory);
        tvCat.setText(data.catName);
        tvCat.setTextColor(data.catColor);

        TextView tvPlanDate = card.findViewById(R.id.tvPlanDate);
        if (task.autoMove && task.originalDate != 0 && task.originalDate != data.displayDate) {
            SimpleDateFormat sdf = new SimpleDateFormat("dd.MM", new Locale("ru"));
            tvPlanDate.setText(sdf.format(new Date(task.originalDate)));
            tvPlanDate.setVisibility(View.VISIBLE);
        } else {
            tvPlanDate.setVisibility(View.GONE);
        }

        ImageView ivCheck = card.findViewById(R.id.ivCheckbox);
        applyCompletedStyle(card, ivCheck, tvTitleTask, task.isCompleted);

        ivCheck.setOnClickListener(v -> toggleCompletion(task, card, ivCheck, tvTitleTask));
        card.setOnClickListener(v -> openEditTask(task.id));
        return card;
    }

    private void applyCompletedStyle(View card, ImageView ivCheck, TextView tvTitle, boolean completed) {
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

    private void toggleCompletion(Task task, View card, ImageView ivCheck, TextView tvTitle) {
        ivCheck.setEnabled(false);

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

            runOnUiThread(() -> {
                task.isCompleted = !task.isCompleted;
                task.completedDate = task.isCompleted ? now : null;
                applyCompletedStyle(card, ivCheck, tvTitle, task.isCompleted);
                ivCheck.setEnabled(true);
                loadCategoryData();
            });
        });
    }

    private void openEditTask(long taskId) {
        ItemDetailsBottomSheetFragment sheet =
                ItemDetailsBottomSheetFragment.newInstance(taskId, false);
        sheet.show(getSupportFragmentManager(), "ItemDetailsBottomSheet");
    }

    // 🆕 Двухаргументный: передаём дату вхождения, чтобы шторка могла предложить "Удалить только это"
    private void openEditEvent(long eventId, long displayDate) {
        ItemDetailsBottomSheetFragment sheet =
                ItemDetailsBottomSheetFragment.newInstance(eventId, true, false, displayDate);
        sheet.show(getSupportFragmentManager(), "ItemDetailsBottomSheet");
    }

    private CardData buildCard(Task task, int layoutRes, long displayDate) {
        return new CardData(task, categoryName, colorDark, layoutRes, displayDate);
    }

    private CardData buildEventCard(Event event, int layoutRes, long displayDate) {
        return new CardData(event, categoryName, colorDark, layoutRes, displayDate);
    }

    private long getNextOccurrence(Event event, long fromDate) {
        if (event.recurrenceType == 0) {
            return event.eventDate >= fromDate ? event.eventDate : -1;
        }

        List<EventException> exceptions = db.eventExceptionDao().getExceptionsForEvent(event.id);

        Calendar startCal = Calendar.getInstance();
        startCal.setTimeInMillis(event.eventDate);
        startCal.set(Calendar.HOUR_OF_DAY, 0);
        startCal.set(Calendar.MINUTE, 0);
        startCal.set(Calendar.SECOND, 0);
        startCal.set(Calendar.MILLISECOND, 0);

        Calendar fromCal = Calendar.getInstance();
        fromCal.setTimeInMillis(fromDate);

        if (startCal.after(fromCal)) {
            if (!isException(exceptions, event.eventDate)) {
                return event.eventDate;
            }
        }

        Calendar current = (Calendar) startCal.clone();
        long maxSearchDate = fromDate + 365L * 24 * 60 * 60 * 1000;

        while (current.getTimeInMillis() <= maxSearchDate) {
            long currentMillis = current.getTimeInMillis();
            if (currentMillis >= fromDate
                    && isEventHappeningOn(event, currentMillis)
                    && !isException(exceptions, currentMillis)) {
                return currentMillis;
            }
            current.add(Calendar.DAY_OF_MONTH, 1);
        }

        return -1;
    }

    private boolean isException(List<EventException> exceptions, long dateMillis) {
        for (EventException ex : exceptions) {
            if (ex.exceptionDate == dateMillis) return true;
        }
        return false;
    }

    private boolean isEventHappeningOn(Event event, long targetDateMillis) {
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
            case 1: return true;
            case 2: return diffInDays % 2 == 0;
            case 3: return startCal.get(Calendar.DAY_OF_WEEK) == targetCal.get(Calendar.DAY_OF_WEEK);
            case 4: return startCal.get(Calendar.DAY_OF_WEEK) == targetCal.get(Calendar.DAY_OF_WEEK) && (diffInDays / 7) % 2 == 0;
            default: return false;
        }
    }

    private boolean isSameDay(Calendar cal1, Calendar cal2) {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR);
    }

    private long getTodayMidnight() {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    private int resolveColor(int attrRes) {
        TypedValue value = new TypedValue();
        getTheme().resolveAttribute(attrRes, value, true);
        if (value.resourceId != 0) {
            return ContextCompat.getColor(this, value.resourceId);
        }
        return value.data;
    }

    private void addBottomSpacer() {
        View spacer = new View(this);
        int spacerHeight = (int) (62 * getResources().getDisplayMetrics().density);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, spacerHeight);
        spacer.setLayoutParams(params);
        eventsContainer.addView(spacer);
    }

    private static class CardData {
        final Task task;
        final Event event;
        final String catName;
        final int catColor;
        final int layoutRes;
        final long displayDate;

        CardData(Task task, String catName, int catColor, int layoutRes, long displayDate) {
            this.task = task;
            this.event = null;
            this.catName = catName;
            this.catColor = catColor;
            this.layoutRes = layoutRes;
            this.displayDate = displayDate;
        }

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
}