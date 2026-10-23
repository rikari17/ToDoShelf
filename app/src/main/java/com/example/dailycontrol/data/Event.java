package com.example.dailycontrol.data;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "events",
        foreignKeys = @ForeignKey(
                entity = Category.class,
                parentColumns = "id",
                childColumns = "categoryId",
                onDelete = ForeignKey.NO_ACTION
        ),
        indices = {@Index(value = {"categoryId"})})
public class Event {

    @PrimaryKey(autoGenerate = true)
    public long id;

    // переменные класса
    public String title;
    public String description;
    public long categoryId;
    public long eventDate;
    public boolean hasTime;       // Есть ли время
    public String startTime;      // "HH:mm" (null, если hasTime = false)
    public String endTime;        // "HH:mm" (null, если hasTime = false)
    public int recurrenceType;    // 0 = нет, 1 = ежедневно, 2 = еженедельно, 3 = ежемесячно

    // конструктор класса для создания нового объекта класса
    public Event(String title, String description, long categoryId, long eventDate,
                 boolean hasTime, String startTime, String endTime, int recurrenceType) {
        this.title = title;
        this.description = description;
        this.categoryId = categoryId;
        this.eventDate = eventDate;
        this.hasTime = hasTime;
        this.startTime = startTime;
        this.endTime = endTime;
        this.recurrenceType = recurrenceType;
    }
}