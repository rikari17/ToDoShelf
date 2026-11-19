package com.example.dailycontrol;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import android.content.Intent;
import android.app.DatePickerDialog;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Menu;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.dailycontrol.data.AppDatabase;
import com.example.dailycontrol.data.Category;
import com.example.dailycontrol.data.ColorPair;
import com.example.dailycontrol.data.Task;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class NewTaskActivity extends AppCompatActivity {

    private TextView tvCategory;
    private TextView tvDate; // 🆕 нужно, чтобы обновлять отображение даты после загрузки задачи из БД
    private AppDatabase db;
    private Executor executor;

    // Переменные для режима редактирования
    private long taskId = -1;
    private boolean isEditMode = false;

    private long selectedCategoryId = 1;  // ID выбранной категории (по умолчанию 1 = "Без категории")
    private int currentTaskType = 2; // переменная для хранения выбранного типа (1=Событие, 2=План, 3=Дедлайн), по умолчанию выбрана "Дата" (План)

    // перемнные для отображения в зависимости от переключателя –/Дата/Дедлайн
    private View cardDate;
    private View layoutAutoMove;
    private long selectedDate = getMidnightMillis(System.currentTimeMillis());  // По умолчанию сегодня
    private boolean isAutoMoveEnabled = false;
    private ImageView ivCheckboxAuto;

    // Поля ввода текста
    private EditText etTitle;
    private EditText etDescription;

    private MaterialButton btnDelete;  // скрытие кнопки Удалить

    // 🆕 Лаунчер для получения результата от экрана создания категории
    private final ActivityResultLauncher<Intent> createCategoryLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    long newCategoryId = result.getData().getLongExtra("NEW_CATEGORY_ID", -1);
                    if (newCategoryId != -1) {
                        // Автоматически выбираем новую категорию
                        selectCategoryById(newCategoryId);
                    }
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_new_task);

        db = AppDatabase.getInstance(this);
        executor = Executors.newSingleThreadExecutor();

        // Проверяем, передан ли ID задачи (режим редактирования)
        taskId = getIntent().getLongExtra("TASK_ID", -1);
        isEditMode = (taskId != -1);

        // Кнопка "Назад"
        ImageView btnBack = findViewById(R.id.btnBack);
        TextView tvTitle = findViewById(R.id.tvTitle); // Если есть ID у заголовка, иначе найди по тексту
        btnBack.setOnClickListener(v -> finish());
        btnDelete = findViewById(R.id.btnDelete);

        // Кнопка "Отмена"
        MaterialButton btnCancel = findViewById(R.id.btnCancel);
        btnCancel.setOnClickListener(v -> finish());

        MaterialButton btnSave = findViewById(R.id.btnSave);

        // Если режим редактирования, меняем заголовок и показываем кнопку удаления
        if (isEditMode) {
            tvTitle.setText("Редактировать задачу");
            btnDelete.setVisibility(View.VISIBLE);
        }

        // Логика кнопки Удалить (с предупреждением перед удалением)
        btnDelete.setOnClickListener(v -> showDeleteConfirmationDialog());

        // Логика переключателя типа (— / Дата / Дедлайн)
        MaterialButton btnTypeEvent = findViewById(R.id.btnTypeEvent);
        MaterialButton btnTypeDate = findViewById(R.id.btnTypeDate);
        MaterialButton btnTypeDeadline = findViewById(R.id.btnTypeDeadline);

        // Инициализация полей выбора даты и автопереноса
        cardDate = findViewById(R.id.cardDate);
        layoutAutoMove = findViewById(R.id.layoutAutoMove);

        // Инициализация полей ввода
        etTitle = findViewById(R.id.etTitle);
        etDescription = findViewById(R.id.etDescription);

        // Устанавливаем начальное состояние кнопок
        updateTypeButtons(btnTypeEvent, btnTypeDate, btnTypeDeadline, currentTaskType);

        // Обработчики нажатий на кнопки переключателя
        btnTypeEvent.setOnClickListener(v -> {
            currentTaskType = 1;
            updateTypeButtons(btnTypeEvent, btnTypeDate, btnTypeDeadline, currentTaskType);
            updateFormVisibility(currentTaskType);
        });

        btnTypeDate.setOnClickListener(v -> {
            currentTaskType = 2;
            updateTypeButtons(btnTypeEvent, btnTypeDate, btnTypeDeadline, currentTaskType);
            updateFormVisibility(currentTaskType);
        });

        btnTypeDeadline.setOnClickListener(v -> {
            currentTaskType = 3;
            updateTypeButtons(btnTypeEvent, btnTypeDate, btnTypeDeadline, currentTaskType);
            updateFormVisibility(currentTaskType);
        });

        // Инициализация чекбокса и даты
        ivCheckboxAuto = findViewById(R.id.ivCheckboxAuto);
        tvDate = findViewById(R.id.tvDate); // 🆕 сохраняем в поле класса, а не в локальную переменную
        ImageView btnSelectDate = findViewById(R.id.btnSelectDate);

        // Обновляем отображение даты
        updateDateDisplay(tvDate);

        // Обработчик нажатия на поле даты (открывает календарь)
        btnSelectDate.setOnClickListener(v -> showDatePicker(tvDate));

        // Обработчик нажатия на чекбокс "Автоперенос"
        ivCheckboxAuto.setOnClickListener(v -> {
            isAutoMoveEnabled = !isAutoMoveEnabled;
            updateCheckboxAppearance();
        });

        // Изначальное состояние чекбокса
        updateCheckboxAppearance();

        // Логика выбора категории
        MaterialCardView cardCategory = findViewById(R.id.cardCategory);
        tvCategory = findViewById(R.id.tvCategory); // 🆕 присваиваем поле класса (раньше создавалась пустая локальная переменная)

        cardCategory.setOnClickListener(v -> {
            // 1. Запрашиваем категории в фоновом потоке
            executor.execute(() -> {
                List<Category> categories = db.categoryDao().getAllCategories();

                // 2. Рисуем меню в главном потоке
                runOnUiThread(() -> {
                    PopupMenu popupMenu = new PopupMenu(NewTaskActivity.this, v);

                    // Добавляем "Добавить категорию" ПЕРВЫМ пунктом (ID = 1000)
                    popupMenu.getMenu().add(Menu.NONE, 1000, 0, "➕ Добавить категорию");

                    // Добавляем реальные категории из БД (они уже отсортированы по алфавиту)
                    for (Category cat : categories) {
                        // Используем cat.id как ID пункта меню (приводим к int, т.к. ID небольшие)
                        popupMenu.getMenu().add(Menu.NONE, (int) cat.id, Menu.NONE, cat.name);
                    }

                    popupMenu.setOnMenuItemClickListener(item -> {
                        if (item.getItemId() == 1000) {
                            // Заглушка для нового экрана
                            Intent intent = new Intent(NewTaskActivity.this, NewCategoryActivity.class);
                            createCategoryLauncher.launch(intent);
                            return true;
                        } else {
                            // Ищем выбранную категорию в нашем списке
                            Category selectedCat = null;
                            for (Category cat : categories) {
                                if (cat.id == item.getItemId()) {
                                    selectedCat = cat;
                                    break;
                                }
                            }

                            if (selectedCat != null) {
                                // Устанавливаем имя
                                tvCategory.setText(selectedCat.name);

                                // Запоминаем ID выбранной категории для сохранения в БД
                                selectedCategoryId = selectedCat.id;

                                // Получаем цвет напрямую через colorPairId (без сложных JOIN)
                                final long colorPairId = selectedCat.colorPairId;
                                executor.execute(() -> {
                                    ColorPair colorPair = db.colorPairDao().getColorPairById(colorPairId);
                                    String colorHex = (colorPair != null) ? colorPair.colorDark : "#757575";
                                    int colorInt;
                                    try {
                                        colorInt = Color.parseColor(colorHex);
                                    } catch (IllegalArgumentException e) {
                                        colorInt = Color.parseColor("#757575"); // защита от падения при некорректном HEX
                                    }
                                    final int catColor = colorInt;
                                    runOnUiThread(() -> tvCategory.setTextColor(catColor));
                                });
                            }
                            return true;
                        }
                    });

                    popupMenu.show();

                });
            });
        });

        // Если это редактирование, загружаем данные задачи
        if (isEditMode) {
            loadTaskData(tvDate);
        }

        // Устанавливаем начальную видимость полей для типа "Дата" (2)
        updateFormVisibility(currentTaskType);

        // Логика сохранения (Обновление или Создание)
        btnSave.setOnClickListener(v -> {
            String title = etTitle.getText().toString().trim();
            if (title.isEmpty()) {
                Toast.makeText(this, "Введите название задачи", Toast.LENGTH_SHORT).show();
                return;
            }
            String description = etDescription.getText().toString().trim();

            long normalizedDate = getMidnightMillis(selectedDate);

            int dbType;
            long dbAssignedDate;
            boolean dbAutoMove;

            if (currentTaskType == 2) { // "Дата" -> План (type 1)
                dbType = 1;
                dbAssignedDate = normalizedDate; // Используем нормализованную
                dbAutoMove = isAutoMoveEnabled;
            } else if (currentTaskType == 3) { // "Дедлайн" -> Дедлайн (type 2)
                dbType = 2;
                dbAssignedDate = normalizedDate; // Используем нормализованную
                dbAutoMove = false;
            } else { // "—" -> Задача (type 3)
                dbType = 3;
                dbAssignedDate = 0L;
                dbAutoMove = false;
            }

            executor.execute(() -> {
                // Режим редактирования
                if (isEditMode) {
                    Task existingTask = db.taskDao().getTaskById(taskId);
                    if (existingTask != null) {
                        // Запоминаем старую дату привязки до изменений
                        long oldAssignedDate = existingTask.assignedDate;
                        int oldType = existingTask.type; // Запоминаем, кем была задача ДО редактирования

                        existingTask.title = title;
                        existingTask.description = description;
                        existingTask.categoryId = selectedCategoryId;
                        existingTask.autoMove = (dbType == 1) ? dbAutoMove : false; // Автоперенос только для планов
                        existingTask.type = dbType;

                        if (dbType == 3) {
                            // Стала Задачей
                            existingTask.assignedDate = 0L;
                            existingTask.originalDate = 0L;
                        } else if (dbType == 2) {
                            // Стала Дедлайном
                            existingTask.assignedDate = dbAssignedDate;
                            existingTask.originalDate = 0L; // Для дедлайна не храним
                        } else if (dbType == 1) {
                            // Стала Планом
                            existingTask.assignedDate = dbAssignedDate;

                            if (oldType == 1 && oldAssignedDate != dbAssignedDate) {
                                // Был планом, но дату поменяли руками -> сбрасываем историю
                                existingTask.originalDate = dbAssignedDate;
                            } else if (oldType != 1) {
                                // Был дедлайном/задачей, а стал планом -> дата привязки становится изначальной
                                existingTask.originalDate = dbAssignedDate;
                            }
                            // Если oldType == 1 и дата не менялась — originalDate НЕ ТРОГАЕМ (сохраняем историю)
                        }

                        db.taskDao().updateTask(existingTask);
                    }
                } else {
                    // РЕЖИМ СОЗДАНИЯ: создаем новую
                    Task newTask = new Task(title, description, selectedCategoryId, dbType, dbAssignedDate, dbAutoMove);
                    db.taskDao().insertTask(newTask);
                }

                runOnUiThread(() -> {
                    Toast.makeText(NewTaskActivity.this, isEditMode ? "Задача обновлена" : "Задача сохранена", Toast.LENGTH_SHORT).show();
                    finish();
                });
            });
        });
    }

    // Диалог подтверждения удаления (предупреждение перед удалением задачи)
    private void showDeleteConfirmationDialog() {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Удалить задачу?")
                .setMessage("Задача будет удалена без возможности восстановления.")
                .setPositiveButton("Удалить", (dialog, which) -> deleteTaskFromDb())
                .setNegativeButton("Отмена", (dialog, which) -> dialog.dismiss())
                .setCancelable(true)
                .show();
    }

    // Непосредственное удаление задачи из БД (в фоновом потоке)
    private void deleteTaskFromDb() {
        executor.execute(() -> {
            Task taskToDelete = db.taskDao().getTaskById(taskId);
            if (taskToDelete != null) {
                db.taskDao().deleteTask(taskToDelete);
            }
            runOnUiThread(() -> {
                Toast.makeText(this, "Задача удалена", Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }

    // Метод загрузки данных из БД
    private void loadTaskData(TextView tvDate) {
        executor.execute(() -> {
            Task task = db.taskDao().getTaskById(taskId);
            if (task == null) {
                runOnUiThread(this::finish);
                return;
            }

            // Загружаем категорию и её цвет (все запросы к БД — в фоновом потоке)
            Category category = db.categoryDao().getCategoryById(task.categoryId);
            String catName = "Без категории";
            int catColor = Color.parseColor("#757575");
            if (category != null) {
                catName = category.name;
                ColorPair colorPair = db.colorPairDao().getColorPairById(category.colorPairId);
                String colorHex = (colorPair != null) ? colorPair.colorDark : "#757575";
                try {
                    catColor = Color.parseColor(colorHex);
                } catch (IllegalArgumentException ignored) {
                    // некорректный HEX — оставляем дефолтный серый
                }
            }
            final String categoryName = catName;
            final int categoryColor = catColor;

            runOnUiThread(() -> {
                etTitle.setText(task.title);
                etDescription.setText(task.description != null ? task.description : "");

                tvCategory.setText(categoryName);
                tvCategory.setTextColor(categoryColor);
                selectedCategoryId = task.categoryId;

                // Маппинг типа из БД в тип переключателя UI
                if (task.type == 1) currentTaskType = 2;      // План -> "Дата"
                else if (task.type == 2) currentTaskType = 3; // Дедлайн -> "Дедлайн"
                else currentTaskType = 1;                     // Задача -> "—"

                MaterialButton btnTypeEvent = findViewById(R.id.btnTypeEvent);
                MaterialButton btnTypeDate = findViewById(R.id.btnTypeDate);
                MaterialButton btnTypeDeadline = findViewById(R.id.btnTypeDeadline);
                updateTypeButtons(btnTypeEvent, btnTypeDate, btnTypeDeadline, currentTaskType);
                updateFormVisibility(currentTaskType);

                // Дата и автоперенос
                selectedDate = (task.type == 3) ? 0L : task.assignedDate;
                updateDateDisplay(tvDate);

                isAutoMoveEnabled = task.autoMove;
                updateCheckboxAppearance();
            });
        });
    }

    private void updateTypeButtons(MaterialButton btnEvent, MaterialButton btnDate, MaterialButton btnDeadline, int selectedType) {
        // Получаем цвета из текущей темы
        int activeBgColor = getThemeColor(com.google.android.material.R.attr.colorSurface);  // активный фон
        int activeTextColor = getThemeColor(com.google.android.material.R.attr.colorOnSurface);  // активный текст

        int inactiveBgColor = getThemeColor(com.google.android.material.R.attr.colorSurfaceVariant);  // неактивный фон
        int inactiveTextColor = getThemeColor(com.google.android.material.R.attr.colorOnSurfaceVariant);  // неактивный текст

        // Сбрасываем все кнопки в неактивное состояние
        setButtonState(btnEvent, inactiveBgColor, inactiveTextColor);
        setButtonState(btnDate, inactiveBgColor, inactiveTextColor);
        setButtonState(btnDeadline, inactiveBgColor, inactiveTextColor);

        // Красим только выбранную кнопку
        if (selectedType == 1) {
            setButtonState(btnEvent, activeBgColor, activeTextColor);
        } else if (selectedType == 2) {
            setButtonState(btnDate, activeBgColor, activeTextColor);
        } else if (selectedType == 3) {
            setButtonState(btnDeadline, activeBgColor, activeTextColor);
        }
    }

    private void setButtonState(MaterialButton button, int bgColor, int textColor) {
        button.setBackgroundTintList(android.content.res.ColorStateList.valueOf(bgColor));
        button.setTextColor(textColor);
    }

    private int getThemeColor(int attr) {
        android.util.TypedValue typedValue = new android.util.TypedValue();
        getTheme().resolveAttribute(attr, typedValue, true);
        return typedValue.data;
    }

    // Метод для показа/скрытия полей в зависимости от типа
    private void updateFormVisibility(int selectedType) {
        if (selectedType == 1) {
            // "—" (Событие): скрываем и дату, и автоперенос
            cardDate.setVisibility(View.GONE);
            layoutAutoMove.setVisibility(View.GONE);
        } else if (selectedType == 2) {
            // "Дата" (План): показываем всё
            cardDate.setVisibility(View.VISIBLE);
            layoutAutoMove.setVisibility(View.VISIBLE);
        } else if (selectedType == 3) {
            // "Дедлайн": показываем только дату, скрываем автоперенос
            cardDate.setVisibility(View.VISIBLE);
            layoutAutoMove.setVisibility(View.GONE);
        }
    }

    // Показывает диалог выбора даты
    private void showDatePicker(TextView tvDate) {
        Calendar calendar = Calendar.getInstance();
        if (selectedDate > 0) {
            calendar.setTimeInMillis(selectedDate);
        }

        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                (view, selectedYear, selectedMonth, selectedDay) -> {
                    Calendar selectedCalendar = Calendar.getInstance();
                    selectedCalendar.set(selectedYear, selectedMonth, selectedDay, 0, 0, 0); // 🆕 Обнуляем время
                    selectedCalendar.set(Calendar.MILLISECOND, 0);
                    selectedDate = selectedCalendar.getTimeInMillis();
                    updateDateDisplay(tvDate);
                },
                calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)
        );
        datePickerDialog.show();
    }

    //  Обновляет текст с датой в формате "ДД.ММ.ГГГГ"
    private void updateDateDisplay(TextView tvDate) {
        if (selectedDate == 0) {
            tvDate.setText("Не выбрана");
        } else {
            SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy", new Locale("ru"));
            tvDate.setText(sdf.format(new Date(selectedDate)));
            tvDate.setTextColor(ContextCompat.getColor(this, R.color.black));
        }
    }

    // Обновляет внешний вид чекбокса (галочка или пустой кружок)
    private void updateCheckboxAppearance() {
        if (isAutoMoveEnabled) {
            ivCheckboxAuto.setImageResource(R.drawable.ic_check_circle);
        } else {
            ivCheckboxAuto.setImageResource(R.drawable.ic_checkbox_outline);
        }
    }

    // Метод для обрезки времени и оставления только даты (полночь 00:00:00.000)
    private long getMidnightMillis(long timeInMillis) {
        if (timeInMillis == 0L) return 0L;
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(timeInMillis);
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTimeInMillis();
    }

    // Метод для автоматического выбора категории после её создания
    private void selectCategoryById(long targetCategoryId) {
        executor.execute(() -> {
            Category cat = db.categoryDao().getCategoryById(targetCategoryId);
            if (cat != null) {
                runOnUiThread(() -> {
                    tvCategory.setText(cat.name);
                    selectedCategoryId = cat.id;
                    loadCategoryColor(cat.colorPairId); // Используем твой существующий метод
                });
            }
        });
    }

    private void loadCategoryColor(long colorPairId) {
        executor.execute(() -> {
            ColorPair colorPair = db.colorPairDao().getColorPairById(colorPairId);
            String colorHex = (colorPair != null) ? colorPair.colorDark : "#757575";
            int colorInt;
            try {
                colorInt = Color.parseColor(colorHex);
            } catch (IllegalArgumentException e) {
                colorInt = Color.parseColor("#757575");
            }
            final int catColor = colorInt;
            runOnUiThread(() -> tvCategory.setTextColor(catColor));
        });
    }
}