package com.example.dailycontrol.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import androidx.room.Delete;

import java.util.List;

@Dao
public interface EventDao {

    // --- Базовые операции ---
    @Insert
    long insertEvent(Event event);

    @Update
    void updateEvent(Event event);

    @Delete
    void deleteEvent(Event event);

    @Query("SELECT * FROM events WHERE id = :id")
    Event getEventById(long id);

    @Query("SELECT * FROM events WHERE categoryId = :categoryId")
    List<Event> getEventsByCategoryId(long categoryId);

    @Query("SELECT * FROM events")
    List<Event> getAllEvents();

    // --- Для раздела «Обзор дня» ---
    // Берем все события, которые начались в этот день или раньше (для повторений потом)
    @Query("SELECT * FROM events WHERE eventDate <= :date")
    List<Event> getEventsUpToDate(long date);

    // Все события на выбранный день
    @Query("SELECT * FROM events WHERE eventDate = :date ORDER BY startTime ASC")
    List<Event> getEventsForDay(long date);

    // --- Для раздела «Расписание» ---
    // Только события с временем (элементы расписания)
    @Query("SELECT * FROM events WHERE eventDate = :date AND hasTime = 1 ORDER BY startTime ASC")
    List<Event> getScheduledEventsForDay(long date);

    // --- Для экрана «Категория» ---
    @Query("SELECT * FROM events WHERE categoryId = :categoryId ORDER BY eventDate DESC")
    List<Event> getEventsForCategory(long categoryId);
}