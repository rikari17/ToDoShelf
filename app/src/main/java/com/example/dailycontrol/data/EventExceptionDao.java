package com.example.dailycontrol.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface EventExceptionDao {

    @Insert
    long insertException(EventException exception);

    @Delete
    void deleteException(EventException exception);

    // Получить все даты-исключения для конкретного повторяющегося события
    @Query("SELECT * FROM exceptions WHERE eventId = :eventId")
    List<EventException> getExceptionsForEvent(long eventId);

    // Удалить все исключения при удалении самого события (на всякий случай, хотя CASCADE должен сработать)
    @Query("DELETE FROM exceptions WHERE eventId = :eventId")
    void deleteExceptionsForEvent(long eventId);
}