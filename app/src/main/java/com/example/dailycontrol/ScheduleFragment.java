package com.example.dailycontrol;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import java.util.Calendar;
import android.util.TypedValue;
import androidx.core.content.ContextCompat;
import com.example.dailycontrol.data.AppDatabase;
import com.example.dailycontrol.data.Event;
import com.example.dailycontrol.data.Category;
import com.example.dailycontrol.data.ColorPair;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class ScheduleFragment extends Fragment {

    // Высота одного часа в dp
    private static final int HOUR_HEIGHT_DP = 100;
    private int hourHeightPx;

    private LinearLayout weekDaysContainer;
    private ImageView btnPrevWeek;
    private ImageView btnNextWeek;
    private Calendar selectedDate;

    private LinearLayout hoursColumn;
    private RelativeLayout daysGrid;
    private android.widget.FrameLayout eventsOverlay;

    private AppDatabase db;
    private Executor executor = Executors.newSingleThreadExecutor();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_schedule, container, false);

        db = AppDatabase.getInstance(requireContext());

        weekDaysContainer = view.findViewById(R.id.weekDaysContainer);
        btnPrevWeek = view.findViewById(R.id.btnPrevWeek);
        btnNextWeek = view.findViewById(R.id.btnNextWeek);

        hoursColumn = view.findViewById(R.id.hoursColumn);
        daysGrid = view.findViewById(R.id.daysGrid);
        eventsOverlay = view.findViewById(R.id.eventsOverlay);

        float scale = getResources().getDisplayMetrics().density;
        hourHeightPx = (int) (HOUR_HEIGHT_DP * scale + 0.5f);

        selectedDate = Calendar.getInstance();
        selectedDate.set(Calendar.HOUR_OF_DAY, 0);
        selectedDate.set(Calendar.MINUTE, 0);
        selectedDate.set(Calendar.SECOND, 0);
        selectedDate.set(Calendar.MILLISECOND, 0);

        btnPrevWeek.setOnClickListener(v -> {
            selectedDate.add(Calendar.DAY_OF_MONTH, -7);
            drawWeekDays();
            loadEventsForWeek();
        });

        btnNextWeek.setOnClickListener(v -> {
            selectedDate.add(Calendar.DAY_OF_MONTH, 7);
            drawWeekDays();
            loadEventsForWeek();
        });

        // Меняем заголовок на "Расписание"
        TextView tvTitle = view.findViewById(R.id.tvTitle);
        if (tvTitle != null) {
            tvTitle.setText("Расписание");
        }

        drawWeekDays();
        drawGrid();
        loadEventsForWeek();  // вызов загрузки данных
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadEventsForWeek();
    }

    private void drawWeekDays() {
        if (weekDaysContainer == null) return;
        weekDaysContainer.removeAllViews();

        int textColor = resolveColor(com.google.android.material.R.attr.colorOnSurfaceVariant);

        Calendar weekStart = (Calendar) selectedDate.clone();
        weekStart.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);

        for (int i = 0; i < 7; i++) {
            Calendar day = (Calendar) weekStart.clone();
            day.add(Calendar.DAY_OF_MONTH, i);

            LinearLayout dayLayout = new LinearLayout(getContext());
            dayLayout.setOrientation(LinearLayout.VERTICAL);
            dayLayout.setGravity(android.view.Gravity.CENTER);

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT);
            params.weight = 1;
            dayLayout.setLayoutParams(params);

            boolean isSelected = isSameDay(day, selectedDate);

            TextView tvDayNumber = new TextView(getContext());
            tvDayNumber.setText(String.valueOf(day.get(Calendar.DAY_OF_MONTH)));
            tvDayNumber.setTextSize(18);
            tvDayNumber.setGravity(android.view.Gravity.CENTER);
            tvDayNumber.setTextColor(isSelected ? Color.BLACK : textColor);
            if (isSelected) tvDayNumber.setTypeface(null, android.graphics.Typeface.BOLD);

            TextView tvDayName = new TextView(getContext());
            String[] dayNames = {"пн", "вт", "ср", "чт", "пт", "сб", "вс"};
            tvDayName.setText(dayNames[i]);
            tvDayName.setTextSize(12);
            tvDayName.setGravity(android.view.Gravity.CENTER);
            tvDayName.setTextColor(isSelected ? Color.BLACK : textColor);

            dayLayout.addView(tvDayNumber);
            dayLayout.addView(tvDayName);
            weekDaysContainer.addView(dayLayout);

            dayLayout.setOnClickListener(v -> {
                selectedDate = (Calendar) day.clone();
                drawWeekDays();
            });
        }
    }

    // Рисуем часы и горизонтальные линии
    private void drawGrid() {
        hoursColumn.removeAllViews();
        daysGrid.removeAllViews();
        int lineColor = resolveColor(com.google.android.material.R.attr.colorSurfaceVariant);

        // Искусственно задаем высоту сетки, чтобы вертикальные линии имели длину
        int totalHeight = 24 * hourHeightPx + (hourHeightPx / 2) + 24;
        ViewGroup.LayoutParams gridParams = daysGrid.getLayoutParams();
        gridParams.height = totalHeight;
        daysGrid.setLayoutParams(gridParams);

        // 1. Рисуем горизонтальные линии и часы
        for (int i = 0; i <= 24; i++) {

            // Пропускаем 0 и 24, чтобы скрыть верхнюю и нижнюю линии/цифры
            if (i != 0 && i != 24) {
                // Часы
                TextView tvHour = new TextView(getContext());
                tvHour.setText(String.valueOf(i));
                tvHour.setTextSize(12);
                tvHour.setTextColor(Color.GRAY);
                tvHour.setGravity(android.view.Gravity.TOP | android.view.Gravity.START);
                tvHour.setPadding(6, 0, 0, 0);

                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, hourHeightPx);
                tvHour.setLayoutParams(params);
                tvHour.setTranslationY(-20f); // Центрируем по линии
                hoursColumn.addView(tvHour);

                // Часовые линии
                View line = new View(getContext());
                RelativeLayout.LayoutParams lineParams = new RelativeLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, 3);
                lineParams.topMargin = i * hourHeightPx;
                line.setLayoutParams(lineParams);
                line.setBackgroundColor(lineColor);
                daysGrid.addView(line);
            }

            // 2. Нижняя замыкающая линия (для 24 часов) БЕЗ добавления TextView в hoursColumn
            if (i == 24) {
                // Цифра 24, но высотой в полчаса
                TextView tvHour = new TextView(getContext());
                tvHour.setText("24");
                tvHour.setTextSize(12);
                tvHour.setTextColor(Color.GRAY);
                tvHour.setGravity(android.view.Gravity.TOP | android.view.Gravity.START);
                tvHour.setPadding(6, 0, 0, 0);

                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, hourHeightPx / 2); // ПОЛОВИНА ВЫСОТЫ
                tvHour.setLayoutParams(params);
                tvHour.setTranslationY(-20f);
                hoursColumn.addView(tvHour);

                View line = new View(getContext());
                RelativeLayout.LayoutParams lineParams = new RelativeLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, 3);
                lineParams.topMargin = 24 * hourHeightPx;
                line.setLayoutParams(lineParams);
                line.setBackgroundColor(lineColor);
                daysGrid.addView(line);
            }

            // Линии на полчаса
            if (i < 24) {
                View halfLine = new View(getContext());
                RelativeLayout.LayoutParams halfParams = new RelativeLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, 1); // Тоньше (1px)
                halfParams.topMargin = (i * hourHeightPx) + (hourHeightPx / 2);
                halfLine.setLayoutParams(halfParams);
                halfLine.setBackgroundColor(lineColor);
                daysGrid.addView(halfLine);
            }

            // Важно: даже если мы скрыли линию на 0 и 24,
            // нам нужно оставить пустое место для колонки часов, чтобы она не схлопнулась.
            if (i == 0) {
                View emptySpace = new View(getContext());
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, hourHeightPx);
                emptySpace.setLayoutParams(params);
                hoursColumn.addView(emptySpace);
            }
        }

        // 2. Рисуем вертикальные линии (6 штук между днями)
        daysGrid.post(() -> {
            int totalWidth = daysGrid.getWidth();
            int outerMarginLeft = (int)(6 * getResources().getDisplayMetrics().density);
            int outerMarginRigth = (int)(26 * getResources().getDisplayMetrics().density);

            // Полезная ширина, из которой вычитаем отступы по бокам
            int usableWidth = totalWidth - (outerMarginRigth + outerMarginLeft);
            int columnWidth = usableWidth / 7;

            // Линии нужны между 1-м и 2-м днем, 2-м и 3-м ... 6-м и 7-м
            // (то есть от индекса 1 до 6)
            for (int i = 1; i < 7; i++) {
                View vLine = new View(getContext());
                RelativeLayout.LayoutParams vParams = new RelativeLayout.LayoutParams(
                        1, // Ширина линии 2px
                        RelativeLayout.LayoutParams.MATCH_PARENT // Высота на всю сетку
                );
                // Позиция по горизонтали: отступ + (ширина колонки * номер линии)
                vParams.leftMargin = outerMarginLeft + (i * columnWidth);

                vLine.setLayoutParams(vParams);
                vLine.setBackgroundColor(lineColor);
                daysGrid.addView(vLine);
            }
        });
    }

    // Загрузка из бд
    private void loadEventsForWeek() {
        // Определяем начало (понедельник) и конец (воскресенье) недели
        Calendar weekStart = (Calendar) selectedDate.clone();
        weekStart.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
        weekStart.set(Calendar.HOUR_OF_DAY, 0);
        weekStart.set(Calendar.MINUTE, 0);
        weekStart.set(Calendar.SECOND, 0);
        weekStart.set(Calendar.MILLISECOND, 0);

        long startOfWeek = weekStart.getTimeInMillis();

        executor.execute(() -> {
            // Берем ВСЕ события, которые начались до конца недели
            long endOfWeek = startOfWeek + (7 * 24 * 60 * 60 * 1000);
            List<Event> allEvents = db.eventDao().getEventsUpToDate(endOfWeek);

            // Очищаем старые события в UI потоке
            if (!isAdded()) return;
            requireActivity().runOnUiThread(() -> eventsOverlay.removeAllViews());

            // Проходим по каждому дню недели (от пн до вс)
            for (int dayIndex = 0; dayIndex < 7; dayIndex++) {
                Calendar currentDay = (Calendar) weekStart.clone();
                currentDay.add(Calendar.DAY_OF_MONTH, dayIndex);
                long currentDayMillis = currentDay.getTimeInMillis();

                // Ищем события для этого дня
                for (Event event : allEvents) {
                    // Проверяем, попадает ли событие на этот день (учитывая повторения)
                    if (isEventHappeningOn(event, currentDayMillis)) {
                        // Сразу отрисовываем в UI-потоке
                        final int finalDayIndex = dayIndex;
                        requireActivity().runOnUiThread(() -> {
                            drawEventOnGrid(event, finalDayIndex);
                        });
                    }
                }
            }
        });
    }

    private boolean isEventHappeningOn(Event event, long targetDateMillis) {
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
            case 3: return startCal.get(Calendar.DAY_OF_WEEK) == targetCal.get(Calendar.DAY_OF_WEEK); // Еженедельно
            case 4: return startCal.get(Calendar.DAY_OF_WEEK) == targetCal.get(Calendar.DAY_OF_WEEK) && (diffInDays / 7) % 2 == 0; // Раз в 2 недели
            default: return false;
        }
    }

    // Отрисовка блоков
    private void drawEventOnGrid(Event event, int dayColumn) {
        if (!event.hasTime || event.startTime == null || event.endTime == null) return;

        try {
            String[] startParts = event.startTime.split(":");
            String[] endParts = event.endTime.split(":");

            int startMinutes = Integer.parseInt(startParts[0]) * 60 + Integer.parseInt(startParts[1]);
            int endMinutes = Integer.parseInt(endParts[0]) * 60 + Integer.parseInt(endParts[1]);

            int topMargin = (int) ((startMinutes / 60f) * hourHeightPx);
            int height = (int) (((endMinutes - startMinutes) / 60f) * hourHeightPx);

            int totalWidth = daysGrid.getWidth();
            int outerMarginLeft = (int)(6 * getResources().getDisplayMetrics().density);
            int outerMarginRight = (int)(26 * getResources().getDisplayMetrics().density);
            int usableWidth = totalWidth - (outerMarginRight + outerMarginLeft);
            int columnWidth = usableWidth / 7;

            // Используем разметку для расписания
            View eventView = LayoutInflater.from(getContext()).inflate(R.layout.item_schedule_event, eventsOverlay, false);

            TextView tvTitle = eventView.findViewById(R.id.tvScheduleTitle);

            tvTitle.setText(event.title);

            // Загружаем цвета из БД
            executor.execute(() -> {
                Category category = db.categoryDao().getCategoryById(event.categoryId);
                int bgColor = Color.parseColor("#E0E0E0"); // дефолтный
                int strokeColor = Color.parseColor("#757575");

                if (category != null) {
                    ColorPair cp = db.colorPairDao().getColorPairById(category.colorPairId);
                    if (cp != null) {
                        try {
                            bgColor = Color.parseColor(cp.colorLight);
                            strokeColor = Color.parseColor(cp.colorDark);
                        } catch (IllegalArgumentException ignored) {}
                    }
                }

                final int finalBgColor = bgColor;
                final int finalStrokeColor = strokeColor;

                requireActivity().runOnUiThread(() -> {
                    // Создаем фон с обводкой и скруглением
                    GradientDrawable background = new GradientDrawable();
                    background.setColor(finalBgColor);
                    background.setStroke(3, finalStrokeColor); // Толщина контура
                    background.setCornerRadius(16f); // Скругление

                    // Ставим фон на всю карточку
                    eventView.setBackground(background);

                    // Задаем параметры положения
                    RelativeLayout.LayoutParams params = new RelativeLayout.LayoutParams(
                            columnWidth - 8, height); // -8 отступ справа
                    params.topMargin = topMargin;
                    params.leftMargin = outerMarginLeft + (dayColumn * columnWidth) + 2; // +2 отступ слева

                    eventView.setLayoutParams(params);
                    eventsOverlay.addView(eventView);
                });
            });

            eventView.setOnClickListener(v -> {
                android.content.Intent intent = new android.content.Intent(requireContext(), NewEventActivity.class);
                intent.putExtra("EVENT_ID", event.id);
                startActivity(intent);
            });

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private boolean isSameDay(Calendar cal1, Calendar cal2) {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR);
    }

    // Разрешает цвет по атрибуту текущей темы
    private int resolveColor(int attrRes) {
        android.util.TypedValue value = new android.util.TypedValue();
        requireContext().getTheme().resolveAttribute(attrRes, value, true);
        if (value.resourceId != 0) {
            return androidx.core.content.ContextCompat.getColor(requireContext(), value.resourceId);
        }
        return value.data;
    }
}