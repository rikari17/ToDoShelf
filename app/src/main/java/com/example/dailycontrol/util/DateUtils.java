package com.example.dailycontrol.util;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Утилиты для работы с датами.
 * Все даты в проекте хранятся как long (миллисекунды с 1 января 1970).
 * Для сравнения дней используется нормализация — обрезка времени до полуночи.
 */
public class DateUtils {

    // Приватный конструктор — чтобы никто не создавал объекты этого класса
    private DateUtils() {}

    /**
     * Обрезает время, оставляет только дату (полночь).
     * Например: 10 сентября 14:35 → 10 сентября 00:00.
     * Это нужно, чтобы задачи одного дня имели одинаковый assignedDate,
     * независимо от времени их создания.
     */
    public static long normalizeToDate(long millis) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(millis);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    /**
     * Возвращает «сегодня» — нормализованную текущую дату.
     */
    public static long getToday() {
        return normalizeToDate(System.currentTimeMillis());
    }

    /**
     * Проверяет, попадают ли две метки времени в один день.
     */
    public static boolean isSameDay(long a, long b) {
        return normalizeToDate(a) == normalizeToDate(b);
    }

    /**
     * Прибавляет к дате указанное количество дней.
     * Можно передать отрицательное число, чтобы отнять дни.
     */
    public static long addDays(long date, int days) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(date);
        cal.add(Calendar.DAY_OF_MONTH, days);
        return cal.getTimeInMillis();
    }

    /**
     * Возвращает понедельник недели, в которой находится дата.
     * Нужно для верхней панели с датами.
     */
    public static long getStartOfWeek(long date) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(date);
        // В Calendar понедельник — это MONDAY, но getFirstDayOfWeek может отличаться
        // в зависимости от локали. Принудительно ставим понедельник.
        cal.setFirstDayOfWeek(Calendar.MONDAY);
        // Откатываемся к началу недели
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
        return normalizeToDate(cal.getTimeInMillis());
    }

    /**
     * Форматирует дату в строку вида «10 сентября».
     */
    public static String formatFull(long date) {
        SimpleDateFormat sdf = new SimpleDateFormat("d MMMM", new Locale("ru"));
        return sdf.format(new Date(date));
    }

    /**
     * Форматирует дату в короткую строку вида «10.09».
     */
    public static String formatShort(long date) {
        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM", Locale.getDefault());
        return sdf.format(new Date(date));
    }

    /**
     * Возвращает название дня недели — «Пн», «Вт» и т.д.
     */
    public static String getDayOfWeekShort(long date) {
        SimpleDateFormat sdf = new SimpleDateFormat("EE", new Locale("ru"));
        return sdf.format(new Date(date));
    }

    /**
     * Возвращает число месяца — «10», «11» и т.д.
     */
    public static String getDayOfMonth(long date) {
        SimpleDateFormat sdf = new SimpleDateFormat("d", Locale.getDefault());
        return sdf.format(new Date(date));
    }

    /**
     * Форматирует дату в название месяца с большой буквы — «Сентябрь».
     */
    public static String formatMonth(long date) {
        SimpleDateFormat sdf = new SimpleDateFormat("LLLL", new Locale("ru"));
        String month = sdf.format(new Date(date));

        // Защита от возможных null или пустых строк
        if (month.isEmpty()) {
            return "";
        }

        return month.substring(0, 1).toUpperCase() + month.substring(1);
    }
}