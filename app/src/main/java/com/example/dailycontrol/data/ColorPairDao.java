package com.example.dailycontrol.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface ColorPairDao {

    @Insert
    void insertAll(List<ColorPair> colorPairs);

    // Получить все 10 пар для экрана выбора цвета категории
    @Query("SELECT * FROM color_pairs ORDER BY id ASC")
    List<ColorPair> getAllColorPairs();

    // Получить конкретную пару по ID (чтобы узнать, какой цвет показать в текущей теме)
    @Query("SELECT * FROM color_pairs WHERE id = :id")
    ColorPair getColorPairById(long id);
}