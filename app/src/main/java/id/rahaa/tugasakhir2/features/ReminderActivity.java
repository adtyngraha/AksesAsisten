package id.rahaa.tugasakhir2.features;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import android.Manifest;
import android.content.pm.PackageManager;
import androidx.core.app.ActivityCompat;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import id.rahaa.tugasakhir2.R;
import id.rahaa.tugasakhir2.base.BaseActivity;
import id.rahaa.tugasakhir2.helper.PreferenceHelper;
import id.rahaa.tugasakhir2.helper.ReminderReceiver;

public class ReminderActivity extends BaseActivity {

    private EditText etTask;
    private TextView tvSelectedTime;
    private LinearLayout layoutContainer;

    private int selectedHour = -1;
    private int selectedMinute = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reminder);

        etTask = findViewById(R.id.et_reminder_task);
        tvSelectedTime = findViewById(R.id.tv_selected_time);
        layoutContainer = findViewById(R.id.layout_reminders_container);

        // Pilih Jam
        findViewById(R.id.btn_select_time).setOnClickListener(v -> {
            vibrate();
            showTimePicker();
        });

        // Tambah Pengingat
        findViewById(R.id.btn_add_reminder).setOnClickListener(v -> {
            vibrate();
            addReminder();
        });

        // Tampilkan daftar pengingat terdaftar
        renderReminders();

        // Minta izin notifikasi jika berjalan di Android 13 ke atas
        checkNotificationPermission();
    }

    private void checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 102);
            }
        }
    }

    private void showTimePicker() {
        final Calendar c = Calendar.getInstance();
        int hour = c.get(Calendar.HOUR_OF_DAY);
        int minute = c.get(Calendar.MINUTE);

        TimePickerDialog timePickerDialog = new TimePickerDialog(this,
                (view, hourOfDay, minuteOfHour) -> {
                    selectedHour = hourOfDay;
                    selectedMinute = minuteOfHour;
                    String formatted = String.format(Locale.getDefault(), "%02d:%02d", selectedHour, selectedMinute);
                    tvSelectedTime.setText("Jam: " + formatted);
                    speakGuide("Jam terpilih: " + formatted);
                }, hour, minute, true);
        timePickerDialog.show();
    }

    private void addReminder() {
        String task = etTask.getText().toString().trim();
        if (task.isEmpty()) {
            Toast.makeText(this, "Nama aktivitas harus diisi!", Toast.LENGTH_SHORT).show();
            speakGuide("Nama aktivitas tidak boleh kosong.");
            return;
        }

        if (selectedHour == -1 || selectedMinute == -1) {
            Toast.makeText(this, "Silakan pilih jam terlebih dahulu!", Toast.LENGTH_SHORT).show();
            speakGuide("Silakan sentuh tombol pilih jam terlebih dahulu.");
            return;
        }

        List<PreferenceHelper.ReminderItem> list = prefs.getReminders();
        // Buat ID acak unik
        int newId = (int) (System.currentTimeMillis() & 0xfffffff);
        String timeStr = String.format(Locale.getDefault(), "%02d:%02d", selectedHour, selectedMinute);

        PreferenceHelper.ReminderItem newItem = new PreferenceHelper.ReminderItem(newId, task, timeStr, true);
        list.add(newItem);
        prefs.saveReminders(list);

        // Atur Alarm ke Sistem Android
        scheduleAlarm(newItem);

        // Reset Formulir
        etTask.setText("");
        selectedHour = -1;
        selectedMinute = -1;
        tvSelectedTime.setText("Jam: Belum Dipilih");

        Toast.makeText(this, "Pengingat berhasil ditambahkan!", Toast.LENGTH_SHORT).show();
        speakGuide("Jadwal pengingat " + task + " berhasil ditambahkan.");

        renderReminders();
    }

    private void scheduleAlarm(PreferenceHelper.ReminderItem item) {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        // Parsing waktu
        String[] parts = item.time.split(":");
        int hour = Integer.parseInt(parts[0]);
        int minute = Integer.parseInt(parts[1]);

        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, hour);
        calendar.set(Calendar.MINUTE, minute);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);

        // Jika jam alarm yang diatur sudah lewat hari ini, atur untuk besok agar tidak terpicu langsung
        if (calendar.getTimeInMillis() <= System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_YEAR, 1);
        }

        Intent intent = new Intent(this, ReminderReceiver.class);
        intent.putExtra("task_name", item.task);
        
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this,
                item.id,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        // Proteksi untuk Android S (12) ke atas terkait izin jadwal alarm persisi (SCHEDULE_EXACT_ALARM)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
            } else {
                // Fallback jika izin tidak diaktifkan manual oleh user
                alarmManager.set(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
            }
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
        }
    }

    private void cancelAlarm(PreferenceHelper.ReminderItem item) {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Intent intent = new Intent(this, ReminderReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this,
                item.id,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        alarmManager.cancel(pendingIntent);
    }

    private void renderReminders() {
        layoutContainer.removeAllViews();
        List<PreferenceHelper.ReminderItem> list = prefs.getReminders();

        if (list.isEmpty()) {
            TextView emptyTv = new TextView(this);
            emptyTv.setText("Belum ada pengingat harian.");
            emptyTv.setTextSize(18f);
            emptyTv.setTextColor(ContextCompat.getColor(this, android.R.color.darker_gray));
            emptyTv.setPadding(0, 16, 0, 0);
            layoutContainer.addView(emptyTv);
            return;
        }

        // Terapkan ukuran font dinamis ke sp untuk rendering dinamis
        float fontMultiplier = getFontMultiplier();

        for (PreferenceHelper.ReminderItem item : list) {
            // Inflate card container dinamis tanpa file layout XML tambahan agar super ringkas
            CardView card = new CardView(this);
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            cardParams.setMargins(0, 8, 0, 8);
            card.setLayoutParams(cardParams);
            card.setRadius(12f);
            card.setCardElevation(3f);

            // Ganti warna latar belakang jika menggunakan kontras tinggi
            if (prefs.isHighContrast()) {
                card.setCardBackgroundColor(ContextCompat.getColor(this, R.color.hc_card_bg));
            } else {
                card.setCardBackgroundColor(ContextCompat.getColor(this, R.color.white));
            }

            LinearLayout itemLayout = new LinearLayout(this);
            itemLayout.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            ));
            itemLayout.setOrientation(LinearLayout.HORIZONTAL);
            itemLayout.setPadding(16, 16, 16, 16);

            // Container Teks Pengingat
            LinearLayout textLayout = new LinearLayout(this);
            LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1.0f
            );
            textLayout.setLayoutParams(textParams);
            textLayout.setOrientation(LinearLayout.VERTICAL);

            TextView tvTask = new TextView(this);
            tvTask.setText(item.task);
            tvTask.setTextSize(18f * fontMultiplier);
            tvTask.setTextColor(ContextCompat.getColor(this, prefs.isHighContrast() ? R.color.hc_text : R.color.grey_dark));
            tvTask.setTypeface(null, android.graphics.Typeface.BOLD);

            TextView tvTime = new TextView(this);
            tvTime.setText("Jam: " + item.time);
            tvTime.setTextSize(16f * fontMultiplier);
            tvTime.setTextColor(ContextCompat.getColor(this, prefs.isHighContrast() ? R.color.white : android.R.color.darker_gray));

            textLayout.addView(tvTask);
            textLayout.addView(tvTime);

            // Tombol Hapus Pengingat
            Button btnDelete = new Button(this);
            LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            btnDelete.setLayoutParams(btnParams);
            btnDelete.setText("Hapus");
            btnDelete.setTextSize(14f * fontMultiplier);
            btnDelete.setBackgroundTintList(ContextCompat.getColorStateList(this, android.R.color.holo_red_dark));
            btnDelete.setTextColor(ContextCompat.getColor(this, R.color.white));

            btnDelete.setOnClickListener(v -> {
                vibrate();
                // Hapus alarm dari OS
                cancelAlarm(item);
                
                // Hapus dari list lokal & simpan
                list.remove(item);
                prefs.saveReminders(list);
                
                Toast.makeText(this, "Pengingat dihapus!", Toast.LENGTH_SHORT).show();
                speakGuide("Pengingat " + item.task + " telah dihapus.");
                
                // Render ulang list
                renderReminders();
            });

            itemLayout.addView(textLayout);
            itemLayout.addView(btnDelete);
            card.addView(itemLayout);
            layoutContainer.addView(card);
        }
    }

    @Override
    protected String getGuideText() {
        return getString(R.string.guide_reminder);
    }
}
