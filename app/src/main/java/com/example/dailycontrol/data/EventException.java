package com.example.dailycontrol.data;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "exceptions",
        foreignKeys = @ForeignKey(
                entity = Event.class,
                parentColumns = "id",
                childColumns = "eventId",
                onDelete = ForeignKey.CASCADE // Если событие удалили, его исключения тоже удалятся
        ),
        indices = {@Index(value = {"eventId"})})
public class EventException {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long eventId;      // ID события, которое отменяется
    public long exceptionDate; // Конкретная дата, когда событие НЕ должно произойти

    public EventException(long eventId, long exceptionDate) {
        this.eventId = eventId;
        this.exceptionDate = exceptionDate;
    }
}