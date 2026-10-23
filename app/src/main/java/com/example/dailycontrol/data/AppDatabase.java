package com.example.dailycontrol.data;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(entities = {
        ColorPair.class,       // 1
        Category.class,        // 2
        Task.class,            // 3
        Event.class,           // 4
        EventException.class   // 5
}, version = 5, exportSchema = false) // Версия 5!
public abstract class AppDatabase extends RoomDatabase {
    private static volatile AppDatabase INSTANCE;

    public abstract ColorPairDao colorPairDao();
    public abstract CategoryDao categoryDao();
    public abstract TaskDao taskDao();
    public abstract EventDao eventDao();
    public abstract EventExceptionDao eventExceptionDao();

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                                    AppDatabase.class, "daily_control_db")
                            .fallbackToDestructiveMigration() // удалит старую БД при обновлении версии
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}