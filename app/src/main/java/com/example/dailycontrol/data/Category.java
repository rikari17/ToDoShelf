package com.example.dailycontrol.data;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import androidx.room.Ignore;

@Entity(tableName = "categories",
        foreignKeys = @ForeignKey(
                entity = ColorPair.class,
                parentColumns = "id",
                childColumns = "colorPairId",
                onDelete = ForeignKey.NO_ACTION
        ),
        indices = {@Index(value = {"name"}, unique = true)}) // ФТ-3.7: Уникальность имени
public class Category {

    // autoGenerate=true: при вставке категории с id=0 Room сам генерирует rowid.
    // Важно: без autoGenerate Room вставляет rowid=0, а SQLite трактует это как
    // автогенерацию и всегда возвращает из @Insert id=1 — новая категория
    // перезаписывала "Без категории" и в списке ничего не появлялось.
    @PrimaryKey(autoGenerate = true)
    public long id; // id = 1 зарезервирован для "Без категории" (ФТ-3.5)

    public String name;
    public String description;
    public long colorPairId; // Ссылка на таблицу color_pairs

    // конструктор для создания новых категорий (id сгенерируется автоматически)
    public Category(String name, String description, long colorPairId) {
        this.name = name;
        this.description = description;
        this.colorPairId = colorPairId;
    }

    // конструктор для первой категории
    @Ignore
    public Category(long id, String name, String description, long colorPairId) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.colorPairId = colorPairId;
    }
}