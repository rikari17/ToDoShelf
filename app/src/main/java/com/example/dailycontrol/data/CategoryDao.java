package com.example.dailycontrol.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface CategoryDao {

    // ON CONFLICT REPLACE: если в таблице уже есть строка-заглушка с id=1,
    // инициализация корректно заменит её настоящей категорией "Без категории"
    @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    long insertCategory(Category category);

    @Update
    void updateCategory(Category category);

    @Delete
    void deleteCategory(Category category);

    @Query("SELECT * FROM categories WHERE id = :id")
    Category getCategoryById(long id);

    // ФТ-3.8: Сортировка по алфавиту, но id=1 ("Без категории") всегда последняя.
    // CASE WHEN id = 1 THEN 1 ELSE 0 END ставит id=1 в конец сортировки.
    @Query("SELECT * FROM categories ORDER BY CASE WHEN id = 1 THEN 1 ELSE 0 END, name ASC")
    List<Category> getAllCategories();

    // ФТ-3.7: Проверка, существует ли уже категория с таким именем (исключая текущую при редактировании)
    @Query("SELECT EXISTS(SELECT 1 FROM categories WHERE name = :name AND id != :excludeId)")
    boolean isCategoryNameExists(String name, long excludeId);

    @Query("SELECT cp.colorDark FROM categories c " +
            "JOIN color_pairs cp ON c.colorPairId = cp.id " +
            "WHERE c.name = :categoryName LIMIT 1")
    String getColorDarkByName(String categoryName);
}