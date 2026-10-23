package com.example.dailycontrol.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import androidx.room.Delete;

import java.util.List;

@Dao
public interface TaskDao {

    // --- Базовые операции ---
    @Insert
    long insertTask(Task task);

    @Update
    void updateTask(Task task);

    @Delete
    void deleteTask(Task task);

    @Query("SELECT * FROM tasks WHERE id = :id")
    Task getTaskById(long id);

    // --- Для раздела «Задачи» и «Категории» (правило: только isArchived == false) ---
    // ФТ-6.1: активные (невыполненные) задачи типа 3, сортировка по алфавиту (ФТ-6.2)
    @Query("SELECT * FROM tasks WHERE type = 3 AND isCompleted = 0 AND isArchived = 0 ORDER BY title ASC")
    List<Task> getActiveTasks(); // Для вкладки "Задачи"

    // Выполненные незаархивированные дела (для отрисовки в «Обзоре дня», ФТ-4.6 п.4)
    @Query("SELECT * FROM tasks WHERE isCompleted = 1 AND isArchived = 0 ORDER BY title ASC")
    List<Task> getCompletedActiveTasks();

    @Query("SELECT * FROM tasks WHERE categoryId = :categoryId AND isArchived = 0 ORDER BY type ASC, assignedDate ASC")
    List<Task> getTasksForCategory(long categoryId); // Для экрана категории

    // --- Для раздела «Архив» ---
    @Query("SELECT * FROM tasks WHERE isArchived = 1 ORDER BY completedDate DESC")
    List<Task> getArchivedTasks();

    @Query("SELECT * FROM tasks WHERE categoryId = :categoryId AND isArchived = 1")
    List<Task> getArchivedTasksByCategory(long categoryId);

    // --- Для раздела «Обзор дня» ---
    @Query("SELECT * FROM tasks WHERE type = 1 AND assignedDate = :date AND isArchived = 0")
    List<Task> getPlansForDay(long date);

    // Дедлайны: активные (assignedDate >= date) ИЛИ просроченные невыполненные
    @Query("SELECT * FROM tasks WHERE type = 2 AND (assignedDate >= :date OR (isCompleted = 0 AND assignedDate < :date)) AND isArchived = 0")
    List<Task> getDeadlinesForDay(long date);

    // Выполненные (показываем ВСЕ, даже архивные, если выбран их день выполнения)
    @Query("SELECT * FROM tasks WHERE isCompleted = 1 AND completedDate = :date ORDER BY title ASC")
    List<Task> getCompletedForDay(long date);

    // Пометка выполненным: completedDate = день привязки (ФТ-1.1) или текущий день (ФТ-1.3)
    @Query("UPDATE tasks SET isCompleted = 1, completedDate = :completedDate WHERE id = :taskId")
    void completeTask(long taskId, long completedDate);

    // Снятие отметки выполнения (ФТ-2.9)
    @Query("UPDATE tasks SET isCompleted = 0, completedDate = NULL WHERE id = :taskId")
    void uncompleteTask(long taskId);

    // --- Логика переноса и архивации ---

    // Автоперенос планов
    @Query("UPDATE tasks SET assignedDate = :todayDate WHERE type = 1 AND autoMove = 1 AND isCompleted = 0 AND assignedDate < :todayDate")
    void autoMovePlans(long todayDate);

    // Перенос дел при удалении категории
    @Query("UPDATE tasks SET categoryId = :newCategoryId WHERE categoryId = :oldCategoryId")
    void moveTasksToDefaultCategory(long oldCategoryId, long newCategoryId);

    // Автоматическая пометка архивным (выполнено > 3 дней назад)
    @Query("UPDATE tasks SET isArchived = 1 WHERE isCompleted = 1 AND completedDate < :thresholdDate")
    void archiveOldTasks(long thresholdDate);
}