package com.example.dailycontrol.data;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "tasks",
        foreignKeys = @ForeignKey(
                entity = Category.class,
                parentColumns = "id",
                childColumns = "categoryId",
                onDelete = ForeignKey.NO_ACTION // Удаляем категорию вручную через перенос дел
        ),
        indices = {@Index(value = {"categoryId"})})
public class Task {

    @PrimaryKey(autoGenerate = true)
    public long id;

    // переменные класса
    public String title;
    public String description;
    public long categoryId;
    public boolean isCompleted;
    public int type; // 1 = план, 2 = дедлайн, 3 = задача
    public long assignedDate;   // День привязки (дедлайн для 2, null для 3)
    public Long completedDate;  // День выполнения (null, если не выполнено)
    public long originalDate;   // Изначальный день (если был перенос)
    public boolean autoMove;    // Флаг автопереноса (для Плана)
    public boolean isArchived;  // Пометка архивности

    // конструктор класса для создания нового объекта класса
    public Task(String title, String description, long categoryId, int type,
                long assignedDate, boolean autoMove) {
        this.title = title;
        this.description = description;
        this.categoryId = categoryId;
        this.type = type;
        this.assignedDate = assignedDate;
        this.autoMove = autoMove;
        this.isCompleted = false;
        this.isArchived = false;
        // Автоопределение для установки originalDate
        if (type == 1) {
            // Для Плана оригинальная дата равна дате привязки
            this.originalDate = assignedDate;
        } else {
            // Для Дедлайна и Задачи оригинальная дата не нужна (обнуляем)
            this.originalDate = 0L;
        }
    }
}