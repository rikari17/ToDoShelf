package com.example.dailycontrol.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "color_pairs")
public class ColorPair {

    @PrimaryKey
    public long id; // От 1 до 10

    public String colorLight; // HEX-цвет для светлой темы (более темный цвет)
    public String colorDark;  // HEX-цвет для тёмной темы (более светлый цвет)

    public ColorPair(long id, String colorLight, String colorDark) {
        this.id = id;
        this.colorLight = colorLight;
        this.colorDark = colorDark;
    }
}