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
import com.example.dailycontrol.data.EventException;
import com.example.dailycontrol.data.Category;
import com.example.dailycontrol.data.ColorPair;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import android.os.Handler;
import android.os.Looper;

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

    private Handler timeHandler = new Handler(android.os.Looper.getMainLooper());
    private Runnable updateTimeRunnable;

    private View currentTimeLine;
    private View currentTimeBall;
    private int currentTimeColor;
    private int ballSizePx;
    private android.widget.ScrollView scheduleScrollView;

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

        scheduleScrollView = view.findViewById(R.id.scheduleScrollView);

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
            updateCurrentTimeIndicator();
        });

        btnNextWeek.setOnClickListener(v -> {
            selectedDate.add(Calendar.DAY_OF_MONTH, 7);
            drawWeekDays();
            loadEventsForWeek();
            updateCurrentTimeIndicator();
        });

        // Меняем заголовок на "Расписание"
        TextView tvTitle = view.findViewById(R.id.tvTitle);
        if (tvTitle != null) {
            tvTitle.setText("Расписание");
        }

        drawWeekDays();
        drawGrid();
        loadEventsForWeek();  // вызов загрузки данных
        scheduleScrollView.post(this::scrollToCurrentTime);

        // Слушаем сигнал обновления от нижней шторки
        getParentFragmentManager().setFragmentResultListener("REQUEST_REFRESH", getViewLifecycleOwner(), (requestKey, result) -> {
            loadEventsForWeek(); // Мгновенно перезагружаем события для текущей недели
        });

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadEventsForWeek();
        startCurrentTimeUpdates();
    }

    @Override
    public void onPause() {
        super.onPause();
        stopCurrentTimeUpdates(); // Останавливаем, чтобы не тратить ресурсы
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

            setupCurrentTimeIndicator();
            updateCurrentTimeIndicator();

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

            // Очищаем старые события в UI потоке, но сохраняем линию и шарик времени
            if (!isAdded()) return;
            requireActivity().runOnUiThread(() -> {
                // Проходим с конца, чтобы безопасно удалять элементы из списка
                for (int i = eventsOverlay.getChildCount() - 1; i >= 0; i--) {
                    View child = eventsOverlay.getChildAt(i);
                    // Если это НЕ линия и НЕ шарик, удаляем (это старое событие)
                    if (!"CURRENT_TIME_LINE".equals(child.getTag()) &&
                            !"CURRENT_TIME_BALL".equals(child.getTag())) {
                        eventsOverlay.removeViewAt(i);
                    }
                }
            });

            // Проходим по каждому дню недели (от пн до вс)
            for (int dayIndex = 0; dayIndex < 7; dayIndex++) {
                Calendar currentDay = (Calendar) weekStart.clone();
                currentDay.add(Calendar.DAY_OF_MONTH, dayIndex);
                long currentDayMillis = currentDay.getTimeInMillis();

                // Ищем события для этого дня
                for (Event event : allEvents) {
                    // Проверяем, попадает ли событие на этот день (учитывая повторения и исключения)
                    if (isEventHappeningOn(event, currentDayMillis)) {
                        // 🆕 Передаём дату вхождения, чтобы шторка могла предложить "Удалить только это"
                        final int finalDayIndex = dayIndex;
                        final long finalEventDate = currentDayMillis;
                        requireActivity().runOnUiThread(() -> {
                            drawEventOnGrid(event, finalDayIndex, finalEventDate);
                        });
                    }
                }
            }
        });
    }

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
            case 3: return startCal.get(Calendar.DAY_OF_WEEK) == targetCal.get(Calendar.DAY_OF_WEEK); // Еженедельно
            case 4: return startCal.get(Calendar.DAY_OF_WEEK) == targetCal.get(Calendar.DAY_OF_WEEK) && (diffInDays / 7) % 2 == 0; // Раз в 2 недели
            default: return false;
        }
    }

    // 🆕 Отрисовка блоков — добавлен параметр eventDate (дата вхождения)
    private void drawEventOnGrid(Event event, int dayColumn, long eventDate) {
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

            // 🆕 Передаём дату вхождения в шторку, чтобы работал трёхкнопочный диалог
            eventView.setOnClickListener(v -> {
                ItemDetailsBottomSheetFragment sheet =
                        ItemDetailsBottomSheetFragment.newInstance(event.id, true, false, eventDate);
                sheet.show(getParentFragmentManager(), "ItemDetailsBottomSheet");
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

    // Инициализация видов линии и шарика (вызывать при отрисовке сетки)
    private void setupCurrentTimeIndicator() {
        // Очищаем предыдущие виды, если они есть (на случай перерисовки сетки)
        if (currentTimeLine != null && currentTimeLine.getParent() != null) {
            ((ViewGroup) currentTimeLine.getParent()).removeView(currentTimeLine);
        }
        if (currentTimeBall != null && currentTimeBall.getParent() != null) {
            ((ViewGroup) currentTimeBall.getParent()).removeView(currentTimeBall);
        }

        // Получаем цвет из темы (без хардкода)
        currentTimeColor = resolveColor(com.google.android.material.R.attr.colorOnPrimaryContainer);

        // Размер шарика в пикселях (12dp)
        ballSizePx = (int) (8 * getResources().getDisplayMetrics().density);

        // 1. Создаем линию
        currentTimeLine = new View(getContext());
        currentTimeLine.setTag("CURRENT_TIME_LINE");
        currentTimeLine.setBackgroundColor(currentTimeColor);
        // Используем FrameLayout.LayoutParams, так как добавляем в eventsOverlay
        android.widget.FrameLayout.LayoutParams lineParams = new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 3); // Ширина будет установлена динамически, высота 3px как у основных линий
        currentTimeLine.setLayoutParams(lineParams);
        currentTimeLine.setZ(100f);
        currentTimeLine.setOutlineProvider(null);
        eventsOverlay.addView(currentTimeLine);

        // 2. Создаем шарик
        currentTimeBall = new View(getContext());
        currentTimeBall.setTag("CURRENT_TIME_BALL");
        GradientDrawable ballDrawable = new GradientDrawable();
        ballDrawable.setShape(GradientDrawable.OVAL);
        ballDrawable.setColor(currentTimeColor);
        currentTimeBall.setBackground(ballDrawable);

        android.widget.FrameLayout.LayoutParams ballParams = new android.widget.FrameLayout.LayoutParams(ballSizePx, ballSizePx);
        currentTimeBall.setLayoutParams(ballParams);
        currentTimeBall.setZ(101f);
        currentTimeBall.setOutlineProvider(null);
        eventsOverlay.addView(currentTimeBall);
    }

    // Обновление позиции линии и шарика
    private void updateCurrentTimeIndicator() {
        if (currentTimeLine == null || currentTimeBall == null || getContext() == null || daysGrid.getWidth() == 0) return;

        Calendar now = Calendar.getInstance();

        // Определяем границы текущей отображаемой недели
        Calendar weekStart = (Calendar) selectedDate.clone();
        weekStart.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
        weekStart.set(Calendar.HOUR_OF_DAY, 0);
        weekStart.set(Calendar.MINUTE, 0);
        weekStart.set(Calendar.SECOND, 0);
        weekStart.set(Calendar.MILLISECOND, 0);

        Calendar weekEnd = (Calendar) weekStart.clone();
        weekEnd.add(Calendar.DAY_OF_MONTH, 7);

        // Если текущее время вне отображаемой недели, скрываем индикатор
        if (now.before(weekStart) || now.after(weekEnd)) {
            currentTimeLine.setVisibility(View.GONE);
            currentTimeBall.setVisibility(View.GONE);
            return;
        }

        currentTimeLine.setVisibility(View.VISIBLE);
        currentTimeBall.setVisibility(View.VISIBLE);

        // Рассчитываем позицию по Y (в минутах от начала суток)
        int currentMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        int topMargin = (int) ((currentMinutes / 60f) * hourHeightPx);

        // Обновляем линию: растягиваем на всю ширину родителя (MATCH_PARENT) без отступов
        android.widget.FrameLayout.LayoutParams lineParams = (android.widget.FrameLayout.LayoutParams) currentTimeLine.getLayoutParams();
        lineParams.width = ViewGroup.LayoutParams.MATCH_PARENT;
        lineParams.leftMargin = 0;
        lineParams.topMargin = topMargin;
        currentTimeLine.setLayoutParams(lineParams);

        // Вычисляем размеры и отступы сетки (точно так же, как в drawGrid и drawEventOnGrid)
        int totalWidth = daysGrid.getWidth();
        int outerMarginLeft = (int) (6 * getResources().getDisplayMetrics().density);
        int outerMarginRight = (int) (26 * getResources().getDisplayMetrics().density);
        int usableWidth = totalWidth - (outerMarginRight + outerMarginLeft);
        int columnWidth = usableWidth / 7;

        // Рассчитываем индекс текущего дня (0 = Пн, 1 = Вт, ..., 6 = Вс)
        int dayOfWeek = now.get(Calendar.DAY_OF_WEEK);
        int todayIndex = (dayOfWeek == Calendar.SUNDAY) ? 6 : dayOfWeek - Calendar.MONDAY;

        // Левая граница колонки текущего дня
        int dayLeftBoundary = outerMarginLeft + (todayIndex * columnWidth);

        // Обновляем шарик
        android.widget.FrameLayout.LayoutParams ballParams = (android.widget.FrameLayout.LayoutParams) currentTimeBall.getLayoutParams();
        // Центрируем шарик относительно левой границы колонки
        ballParams.leftMargin = dayLeftBoundary - (ballSizePx / 2);
        // Центрируем шарик по вертикали относительно линии (толщина линии 3px, +1 для визуальной компенсации)
        ballParams.topMargin = topMargin - (ballSizePx / 2) + 1;
        currentTimeBall.setLayoutParams(ballParams);

    }

    // Запуск периодического обновления
    private void startCurrentTimeUpdates() {
        stopCurrentTimeUpdates(); // На всякий случай очищаем предыдущий

        updateTimeRunnable = new Runnable() {
            @Override
            public void run() {
                if (!isAdded()) return;

                updateCurrentTimeIndicator();

                // Вычисляем задержку до начала СЛЕДУЮЩЕЙ минуты для идеальной синхронизации
                long nowMs = System.currentTimeMillis();
                long nextMinuteMs = ((nowMs / 60000) + 1) * 60000;
                long delay = nextMinuteMs - nowMs;

                timeHandler.postDelayed(this, delay);
            }
        };

        // Первый запуск сразу, чтобы не ждать минуту
        timeHandler.post(updateTimeRunnable);
    }

    // Перемещение экрана к текущему времени при открытии
    private void scrollToCurrentTime() {
        if (scheduleScrollView == null) return;

        Calendar now = Calendar.getInstance();

        // Границы текущей отображаемой недели
        Calendar weekStart = (Calendar) selectedDate.clone();
        weekStart.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
        weekStart.set(Calendar.HOUR_OF_DAY, 0);
        weekStart.set(Calendar.MINUTE, 0);
        weekStart.set(Calendar.SECOND, 0);
        weekStart.set(Calendar.MILLISECOND, 0);

        Calendar weekEnd = (Calendar) weekStart.clone();
        weekEnd.add(Calendar.DAY_OF_MONTH, 7);

        // Если вдруг открыли не текущую неделю — прыгаем на 8 утра (рабочий день)
        // чтобы не показывать пустую сетку сверху
        if (now.before(weekStart) || now.after(weekEnd)) {
            int morningY = (int) ((8 / 60f) * hourHeightPx * 60); // 8 часов
            scheduleScrollView.scrollTo(0, morningY);
            return;
        }

        // Y-координата линии текущего времени (та же формула, что и в updateCurrentTimeIndicator)
        int currentMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        int targetY = (int) ((currentMinutes / 60f) * hourHeightPx);

        // Отступ сверху: 1/4 высоты экрана, но с fallback на ~2 часа,
        // если ScrollView ещё не отмерил высоту (защита от getHeight()==0)
        int screenHeight = scheduleScrollView.getHeight();
        int offset = (screenHeight > 0) ? screenHeight / 4 : (int) (2 * hourHeightPx);
        int finalScrollY = Math.max(0, targetY - offset);

        scheduleScrollView.scrollTo(0, finalScrollY);
    }

    // Остановка обновлений
    private void stopCurrentTimeUpdates() {
        if (updateTimeRunnable != null) {
            timeHandler.removeCallbacks(updateTimeRunnable);
            updateTimeRunnable = null;
        }
    }
}