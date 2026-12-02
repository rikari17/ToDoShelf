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

    @Query("SELECT * FROM tasks")
    List<Task> getAllTasks();

    @Query("SELECT * FROM tasks WHERE categoryId = :categoryId")
    List<Task> getTasksByCategoryId(long categoryId);

    @Query("SELECT * FROM tasks WHERE categoryId = :categoryId AND isArchived = 0")
    List<Task> getNonArchivedTasksByCategoryId(long categoryId);

    // --- Для раздела «Обзор дня» ---

    // Выполненные за конкретный день (правило 1): открытый день = completedDate.
    // Архивность не участвует.
    // Все типы (1 — план, 2 — дедлайн, 3 — задача), архивность не участвует.
    @Query("SELECT * FROM tasks WHERE isCompleted = 1 AND completedDate = :date ORDER BY title ASC")
    List<Task> getCompletedForDay(long date);

    // Планы на день — без учёта архивности
    @Query("SELECT * FROM tasks WHERE type = 1 AND assignedDate = :date ORDER BY title ASC")
    List<Task> getPlansForDay(long date);

    // Дедлайны: активные (assignedDate >= date) ИЛИ просроченные невыполненные
    // Дедлайны для «Обзора дня» (правила 2 и 3), только невыполненные.
    // Архивность не участвует.
    @Query("SELECT * FROM tasks WHERE type = 2 AND isCompleted = 0 AND (" +
            "  (assignedDate >= :today AND :date <= assignedDate) OR " +
            "  (assignedDate <  :today)" +
            ") ORDER BY assignedDate ASC, title ASC")
    List<Task> getDeadlinesForDay(long date, long today);

    // Пометка выполненным: completedDate = день привязки (ФТ-1.1) или текущий день (ФТ-1.3)
    @Query("UPDATE tasks SET isCompleted = 1, completedDate = :completedDate WHERE id = :taskId")
    void completeTask(long taskId, long completedDate);

    // Снятие отметки выполнения
    @Query("UPDATE tasks SET isCompleted = 0, completedDate = NULL, isArchived = 0 WHERE id = :taskId")
    void uncompleteTask(long taskId);


    // --- Для отображения Задач (тип 3) ---
    // ФТ-6.1: активные (невыполненные) задачи типа 3, сортировка по алфавиту (ФТ-6.2)
    // Для вкладки «Задачи»: все неархивные задачи типа 3 (и выполненные, и нет), по алфавиту
    @Query("SELECT * FROM tasks WHERE type = 3 AND isArchived = 0 ORDER BY title ASC")
    List<Task> getNonArchivedTasks();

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


    // --- Логика переноса и архивации ---

    // Автоперенос планов
    @Query("UPDATE tasks SET assignedDate = :todayDate WHERE type = 1 AND autoMove = 1 AND isCompleted = 0 AND assignedDate < :todayDate")
    void autoMovePlans(long todayDate);

    // Перенос дел при удалении категории
    @Query("UPDATE tasks SET categoryId = :newCategoryId WHERE categoryId = :oldCategoryId")
    void moveTasksToDefaultCategory(long oldCategoryId, long newCategoryId);

    // Автоматическая пометка архивным (выполнено > 3 дней назад)
    @Query("UPDATE tasks SET isArchived = 1 WHERE isCompleted = 1 AND completedDate <= :thresholdDate")
    void archiveOldTasks(long thresholdDate);
}