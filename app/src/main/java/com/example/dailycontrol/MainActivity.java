package com.example.dailycontrol;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import androidx.appcompat.app.AppCompatDelegate;
import android.widget.PopupMenu;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import android.view.Gravity;
import android.content.Intent;
import com.example.dailycontrol.util.DatabaseInitializer;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Отключить темную тему вообще
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);

        DatabaseInitializer.initialize(this);

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // поиск элементов по ID из activity_main.xml
        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);

        // по умолчанию при запуске открывается "Обзор дня"
        if (savedInstanceState == null) {
            bottomNav.setSelectedItemId(R.id.nav_day_overview);
            loadFragment(new DayOverviewFragment());
        }

        // нажатия на нижнее меню
        bottomNav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();

            // если "Прочее" — показать всплывающее меню и не менять экран
            if (itemId == R.id.nav_other) {
                OtherBottomSheetFragment bottomSheet = new OtherBottomSheetFragment();
                bottomSheet.show(getSupportFragmentManager(), "OtherBottomSheet");
                return true;
            }

            // иначе – определение, какой фрагмент показать
            Fragment fragment = null;
            if (itemId == R.id.nav_day_overview) {
                fragment = new DayOverviewFragment();
            } else if (itemId == R.id.nav_schedule) {
                fragment = new ScheduleFragment();
            } else if (itemId == R.id.nav_tasks) {
                fragment = new TasksFragment();
            }

            // замена текущего экрана на выбранный фрагмент
            if (fragment != null) {
                loadFragment(fragment);
            }
            return true;
        });

        // Обработчик для плавающей кнопки "+"
        FloatingActionButton fabAdd = findViewById(R.id.fab);
        fabAdd.setOnClickListener(v -> {
            PopupMenu popupMenu = new PopupMenu(this, v);
            popupMenu.setGravity(Gravity.END);
            popupMenu.getMenuInflater().inflate(R.menu.add_menu, popupMenu.getMenu());

            popupMenu.setOnMenuItemClickListener(item -> {
                if (item.getItemId() == R.id.action_new_task) {
                    // Запускаем новую Activity.
                    // Android САМ сделает анимацию выезда сбоку и перекроет нижнее меню.
                    startActivity(new Intent(MainActivity.this, NewTaskActivity.class));
                    return true;
                } else if (item.getItemId() == R.id.action_new_event) {
                    // Открыть окно создания события
                    startActivity(new Intent(MainActivity.this, NewEventActivity.class));
                    return true;
                }
                return false;
            });

            popupMenu.show();
        });
    }

    // метод для замены экрана (фрагмента) в контейнере
    private void loadFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, fragment) // <-- Твой ID контейнера
                .commit();
    }
}