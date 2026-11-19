package com.example.dailycontrol;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import android.content.Intent;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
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
import com.example.dailycontrol.data.Event;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class NewEventActivity extends AppCompatActivity {

    private TextView tvCategory;
    private TextView tvDate;
    private TextView tvRepeat;
    private TextView tvStartTime;
    private TextView tvEndTime;

    private AppDatabase db;
    private Executor executor;

    private long eventId = -1;
    private boolean isEditMode = false;

    private long selectedCategoryId = 1;
    private long selectedDate = getMidnightMillis(System.currentTimeMillis());
    private boolean isTimeEnabled = false;
    private String startTime = "10:00";
    private String endTime = "11:00";
    private int currentRecurrenceType = 0; // 0 = Никогда

    private View layoutTimePicker;
    private MaterialButton btnTypeNone;
    private MaterialButton btnTypeTime;
    private EditText etTitle;
    private EditText etDescription;
    private MaterialButton btnDelete;

    private final ActivityResultLauncher<Intent> createCategoryLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    long newCategoryId = result.getData().getLongExtra("NEW_CATEGORY_ID", -1);
                    if (newCategoryId != -1) {
                        selectCategoryById(newCategoryId);
                    }
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_new_event);

        db = AppDatabase.getInstance(this);
        executor = Executors.newSingleThreadExecutor();

        eventId = getIntent().getLongExtra("EVENT_ID", -1);
        isEditMode = (eventId != -1);

        // Инициализация элементов
        ImageView btnBack = findViewById(R.id.btnBack);
        TextView tvTitle = findViewById(R.id.tvTitle);
        btnDelete = findViewById(R.id.btnDelete);
        MaterialButton btnCancel = findViewById(R.id.btnCancel);
        MaterialButton btnSave = findViewById(R.id.btnSave);

        etTitle = findViewById(R.id.etTitle);
        etDescription = findViewById(R.id.etDescription);

        tvCategory = findViewById(R.id.tvCategory);
        tvDate = findViewById(R.id.tvDate);
        tvRepeat = findViewById(R.id.tvRepeat);
        tvStartTime = findViewById(R.id.tvStartTime);
        tvEndTime = findViewById(R.id.tvEndTime);

        layoutTimePicker = findViewById(R.id.layoutTimePicker);
        btnTypeNone = findViewById(R.id.btnTypeNone);
        btnTypeTime = findViewById(R.id.btnTypeTime);

        btnBack.setOnClickListener(v -> finish());
        btnCancel.setOnClickListener(v -> finish());

        if (isEditMode) {
            tvTitle.setText("Редактировать событие");
            btnDelete.setVisibility(View.VISIBLE);
        }

        // Слушатели
        btnDelete.setOnClickListener(v -> showDeleteConfirmationDialog());

        // Выбор категории
        findViewById(R.id.cardCategory).setOnClickListener(v -> showCategoryMenu(v));

        // Выбор даты
        findViewById(R.id.btnSelectDate).setOnClickListener(v -> showDatePicker());
        findViewById(R.id.cardDate).setOnClickListener(v -> showDatePicker());

        // Выбор повтора
        findViewById(R.id.cardRepeat).setOnClickListener(v -> showRepeatMenu(v));

        // Выбор времени (переключатель)
        btnTypeNone.setOnClickListener(v -> {
            isTimeEnabled = false;
            updateTypeButtons();
            layoutTimePicker.setVisibility(View.GONE);
        });
        btnTypeTime.setOnClickListener(v -> {
            isTimeEnabled = true;
            updateTypeButtons();
            layoutTimePicker.setVisibility(View.VISIBLE);
        });

        // Выбор конкретного времени
        findViewById(R.id.cardStartTime).setOnClickListener(v -> showCustomTimePicker(true));
        findViewById(R.id.cardEndTime).setOnClickListener(v -> showCustomTimePicker(false));

        // Кнопка Сохранить
        btnSave.setOnClickListener(v -> saveEvent());

        // Начальные настройки UI
        updateTypeButtons();
        updateDateDisplay();
        updateTimeDisplay();

        if (isEditMode) {
            loadEventData();
        }
    }

    private void updateTypeButtons() {
        int activeBg = getThemeColor(com.google.android.material.R.attr.colorSurface);
        int activeText = getThemeColor(com.google.android.material.R.attr.colorOnSurface);
        int inactiveBg = getThemeColor(com.google.android.material.R.attr.colorSurfaceVariant);
        int inactiveText = getThemeColor(com.google.android.material.R.attr.colorOnSurfaceVariant);

        btnTypeNone.setBackgroundTintList(android.content.res.ColorStateList.valueOf(isTimeEnabled ? inactiveBg : activeBg));
        btnTypeNone.setTextColor(isTimeEnabled ? inactiveText : activeText);

        btnTypeTime.setBackgroundTintList(android.content.res.ColorStateList.valueOf(isTimeEnabled ? activeBg : inactiveBg));
        btnTypeTime.setTextColor(isTimeEnabled ? activeText : inactiveText);
    }

    private void showCategoryMenu(View v) {
        executor.execute(() -> {
            List<Category> categories = db.categoryDao().getAllCategories();
            runOnUiThread(() -> {
                PopupMenu popupMenu = new PopupMenu(NewEventActivity.this, v);
                popupMenu.getMenu().add(Menu.NONE, 1000, 0, "➕ Добавить категорию");
                for (Category cat : categories) {
                    popupMenu.getMenu().add(Menu.NONE, (int) cat.id, Menu.NONE, cat.name);
                }
                popupMenu.setOnMenuItemClickListener(item -> {
                    if (item.getItemId() == 1000) {
                        Intent intent = new Intent(NewEventActivity.this, NewCategoryActivity.class);
                        createCategoryLauncher.launch(intent);
                        return true;
                    } else {
                        for (Category cat : categories) {
                            if (cat.id == item.getItemId()) {
                                tvCategory.setText(cat.name);
                                selectedCategoryId = cat.id;
                                loadCategoryColor(cat.colorPairId);
                                break;
                            }
                        }
                        return true;
                    }
                });
                popupMenu.show();
            });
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

    private void showRepeatMenu(View v) {
        PopupMenu popupMenu = new PopupMenu(this, v);
        // 0 = Никогда, 1 = Ежедневно, 2 = Через день (пока не поддерживается логикой, но добавим), 3 = Еженедельно, 4 = Раз в 2 недели
        popupMenu.getMenu().add(Menu.NONE, 0, 0, "Никогда");
        popupMenu.getMenu().add(Menu.NONE, 1, 1, "Каждый день");
        popupMenu.getMenu().add(Menu.NONE, 2, 2, "Через день");
        popupMenu.getMenu().add(Menu.NONE, 3, 3, "Каждую неделю");
        popupMenu.getMenu().add(Menu.NONE, 4, 4, "Каждые две недели");

        popupMenu.setOnMenuItemClickListener(item -> {
            currentRecurrenceType = item.getItemId();
            tvRepeat.setText(item.getTitle());
            return true;
        });
        popupMenu.show();
    }

    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();
        if (selectedDate > 0) calendar.setTimeInMillis(selectedDate);

        DatePickerDialog dialog = new DatePickerDialog(this, (view, year, month, day) -> {
            Calendar c = Calendar.getInstance();
            c.set(year, month, day, 0, 0, 0);
            c.set(Calendar.MILLISECOND, 0);
            selectedDate = c.getTimeInMillis();
            updateDateDisplay();
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH));
        dialog.show();
    }

    // Окно для ввода времени
    private void showCustomTimePicker(boolean isStart) {
        final EditText input = new EditText(this);
        input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        input.setHint("ЧЧ:ММ");
        input.setTextSize(24f);
        input.setGravity(android.view.Gravity.CENTER);

        android.widget.FrameLayout container = new android.widget.FrameLayout(this);
        android.widget.FrameLayout.LayoutParams params = new android.widget.FrameLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        params.leftMargin = 50;
        params.rightMargin = 50;
        params.topMargin = 30;
        input.setLayoutParams(params);
        container.addView(input);

        //String currentTime = isStart ? startTime : endTime;
        //if (currentTime != null && currentTime.contains(":")) {
        //    input.setText(currentTime.replace(":", ""));
        //    input.setSelection(input.getText().length());
        //}

        input.addTextChangedListener(new android.text.TextWatcher() {
            private boolean isFormatting = false;

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(android.text.Editable s) {
                if (isFormatting) return;
                isFormatting = true;

                String text = s.toString().replace(":", "");
                if (text.length() > 4) text = text.substring(0, 4);

                if (text.length() >= 3) {
                    text = text.substring(0, 2) + ":" + text.substring(2);
                }

                input.setText(text);
                if (text.length() == 2) {
                    input.setSelection(2);
                } else {
                    input.setSelection(input.getText().length());
                }

                isFormatting = false;
            }
        });

        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle(isStart ? "Время начала" : "Время окончания")
                .setView(container)
                .setPositiveButton("OK", (dialog, which) -> {
                    String result = input.getText().toString();

                    // Проверка корректности времени
                    if (result.length() == 5 && result.contains(":")) {
                        try {
                            String[] parts = result.split(":");
                            int hours = Integer.parseInt(parts[0]);
                            int minutes = Integer.parseInt(parts[1]);

                            if (hours >= 0 && hours <= 23 && minutes >= 0 && minutes <= 59) {
                                // Всё отлично, время реальное
                                if (isStart) startTime = result;
                                else endTime = result;
                                updateTimeDisplay();
                            } else {
                                // Числа вышли за пределы
                                Toast.makeText(this, "Некорректное время (часы 00-23, минуты 00-59)", Toast.LENGTH_LONG).show();
                                // Можно оставить диалог открытым, чтобы пользователь исправил,
                                // но AlertDialog по умолчанию закроется. Для простоты просто выводим ошибку.
                            }
                        } catch (NumberFormatException e) {
                            Toast.makeText(this, "Ошибка формата", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Toast.makeText(this, "Введите время полностью (ЧЧ:ММ)", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void updateDateDisplay() {
        if (selectedDate == 0) {
            tvDate.setText("Дата не выбрана");
        } else {
            SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy", new Locale("ru"));
            tvDate.setText(sdf.format(new Date(selectedDate)));
            tvDate.setTextColor(getThemeColor(com.google.android.material.R.attr.colorOnSurface));
        }
    }

    private void updateTimeDisplay() {
        tvStartTime.setText(startTime);
        tvEndTime.setText(endTime);
    }

    private void saveEvent() {
        // Проверка наличия названия
        String title = etTitle.getText().toString().trim();
        if (title.isEmpty()) {
            Toast.makeText(this, "Введите название события", Toast.LENGTH_SHORT).show();
            return;
        }
        String desc = etDescription.getText().toString().trim();

        // Проверка допустимости времени
        if (isTimeEnabled) {
            // Проверяем, что начало не больше и не равно концу
            if (startTime.compareTo(endTime) >= 0) {
                Toast.makeText(this, "Время начала должно быть раньше времени конца!", Toast.LENGTH_LONG).show();
                return; // Прерываем сохранение, данные не стираются
            }
        }

        executor.execute(() -> {
            if (isEditMode) {
                Event event = db.eventDao().getEventById(eventId);
                if (event != null) {
                    event.title = title;
                    event.description = desc;
                    event.categoryId = selectedCategoryId;
                    event.eventDate = selectedDate;
                    event.hasTime = isTimeEnabled;
                    event.startTime = isTimeEnabled ? startTime : null;
                    event.endTime = isTimeEnabled ? endTime : null;
                    event.recurrenceType = currentRecurrenceType;
                    db.eventDao().updateEvent(event);
                }
            } else {
                Event newEvent = new Event(title, desc, selectedCategoryId, selectedDate,
                        isTimeEnabled, isTimeEnabled ? startTime : null,
                        isTimeEnabled ? endTime : null, currentRecurrenceType);
                db.eventDao().insertEvent(newEvent);
            }

            runOnUiThread(() -> {
                Toast.makeText(this, isEditMode ? "Событие обновлено" : "Событие сохранено", Toast.LENGTH_SHORT).show();
                finish(); // Закрываем экран только если всё ок
            });
        });
    }

    private void loadEventData() {
        executor.execute(() -> {
            Event event = db.eventDao().getEventById(eventId);
            if (event == null) {
                runOnUiThread(this::finish);
                return;
            }

            Category category = db.categoryDao().getCategoryById(event.categoryId);
            String catName = (category != null) ? category.name : "Без категории";
            long colorPairId = (category != null) ? category.colorPairId : -1;

            runOnUiThread(() -> {
                etTitle.setText(event.title);
                etDescription.setText(event.description != null ? event.description : "");
                tvCategory.setText(catName);
                if (colorPairId != -1) loadCategoryColor(colorPairId);
                else tvCategory.setTextColor(Color.parseColor("#757575"));

                selectedCategoryId = event.categoryId;
                selectedDate = event.eventDate;
                isTimeEnabled = event.hasTime;
                startTime = event.startTime != null ? event.startTime : "10:00";
                endTime = event.endTime != null ? event.endTime : "11:00";
                currentRecurrenceType = event.recurrenceType;

                updateDateDisplay();
                updateTimeDisplay();
                updateTypeButtons();
                layoutTimePicker.setVisibility(isTimeEnabled ? View.VISIBLE : View.GONE);

                // Установка текста для повтора (маппинг)
                String[] repeatNames = {"Никогда", "Каждый день", "Через день", "Каждую неделю", "Каждые две недели"};
                if (currentRecurrenceType >= 0 && currentRecurrenceType < repeatNames.length) {
                    tvRepeat.setText(repeatNames[currentRecurrenceType]);
                }
            });
        });
    }

    private void showDeleteConfirmationDialog() {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Удалить событие?")
                .setMessage("Событие будет удалено без возможности восстановления.")
                .setPositiveButton("Удалить", (dialog, which) -> deleteEventFromDb())
                .setNegativeButton("Отмена", (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void deleteEventFromDb() {
        executor.execute(() -> {
            Event eventToDelete = db.eventDao().getEventById(eventId);
            if (eventToDelete != null) {
                db.eventDao().deleteEvent(eventToDelete);
            }
            runOnUiThread(() -> {
                Toast.makeText(this, "Событие удалено", Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }

    private int getThemeColor(int attr) {
        android.util.TypedValue typedValue = new android.util.TypedValue();
        getTheme().resolveAttribute(attr, typedValue, true);
        return typedValue.data;
    }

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

    private void selectCategoryById(long targetCategoryId) {
        executor.execute(() -> {
            Category cat = db.categoryDao().getCategoryById(targetCategoryId);
            if (cat != null) {
                runOnUiThread(() -> {
                    tvCategory.setText(cat.name);
                    selectedCategoryId = cat.id;
                    loadCategoryColor(cat.colorPairId);
                });
            }
        });
    }


}