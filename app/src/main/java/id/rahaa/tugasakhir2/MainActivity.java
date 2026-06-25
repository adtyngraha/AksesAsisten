package id.rahaa.tugasakhir2;

import android.content.Context;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.widget.Toast;

import id.rahaa.tugasakhir2.base.BaseActivity;
import id.rahaa.tugasakhir2.features.ObjectDetectionActivity;
import id.rahaa.tugasakhir2.features.ReminderActivity;
import id.rahaa.tugasakhir2.features.SettingsActivity;
import id.rahaa.tugasakhir2.features.LocationActivity;
import id.rahaa.tugasakhir2.features.SttActivity;
import id.rahaa.tugasakhir2.features.TtsActivity;
import android.os.BatteryManager;
import java.util.Calendar;

public class MainActivity extends BaseActivity implements SensorEventListener {

    private SensorManager sensorManager;
    private Sensor accelerometer;
    private long lastUpdate = 0;
    private float last_x, last_y, last_z;
    private static final int SHAKE_THRESHOLD = 800; // Sensitivitas guncangan

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Inisialisasi Sensor Akselerometer untuk Deteksi Guncangan (Fall/Panic)
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_NORMAL);
        }

        // Setup Klik CardView Menu Utama
        findViewById(R.id.card_tts).setOnClickListener(v -> {
            vibrate();
            startActivity(new Intent(this, TtsActivity.class));
        });

        findViewById(R.id.card_stt).setOnClickListener(v -> {
            vibrate();
            startActivity(new Intent(this, SttActivity.class));
        });

        findViewById(R.id.card_location).setOnClickListener(v -> {
            vibrate();
            startActivity(new Intent(this, LocationActivity.class));
        });

        findViewById(R.id.card_object).setOnClickListener(v -> {
            vibrate();
            startActivity(new Intent(this, ObjectDetectionActivity.class));
        });

        findViewById(R.id.card_reminder).setOnClickListener(v -> {
            vibrate();
            startActivity(new Intent(this, ReminderActivity.class));
        });

        findViewById(R.id.card_settings).setOnClickListener(v -> {
            vibrate();
            startActivity(new Intent(this, SettingsActivity.class));
        });

        // Periksa apakah dibuka dari notifikasi alarm pengingat harian
        handleIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleIntent(intent);
    }

    private void handleIntent(Intent intent) {
        if (intent != null && intent.hasExtra("speak_task")) {
            String taskName = intent.getStringExtra("speak_task");
            if (taskName != null) {
                // Berikan jeda 1 detik agar TTS siap lalu ucapkan
                findViewById(R.id.main).postDelayed(() -> 
                    speakGuide("Perhatian. Saatnya melakukan aktivitas: " + taskName), 
                    1000
                );
            }
        }
    }

    @Override
    protected String getGuideText() {
        return "Selamat datang di Akses Asisten. Layar ini adalah halaman utama. " +
                "Ada enam tombol menu besar. Sentuh tombol Bicara Teks di kiri atas, " +
                "Dengar Suara di kanan atas, Lokasi Saya di kiri tengah, " +
                "Deteksi Objek di kanan tengah, Pengingat Harian di kiri bawah, " +
                "atau Pengaturan di kanan bawah.";
    }

    // --- Implementasi Sensor Pendeteksi Guncangan (Membaca Waktu & Baterai) ---
    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            float x = event.values[0];
            float y = event.values[1];
            float z = event.values[2];

            long curTime = System.currentTimeMillis();
            if ((curTime - lastUpdate) > 100) {
                long diffTime = (curTime - lastUpdate);
                lastUpdate = curTime;

                float speed = Math.abs(x + y + z - last_x - last_y - last_z) / diffTime * 10000;

                if (speed > SHAKE_THRESHOLD) {
                    vibrate();
                    Calendar cal = Calendar.getInstance();
                    int hour = cal.get(Calendar.HOUR_OF_DAY);
                    int minute = cal.get(Calendar.MINUTE);
                    
                    BatteryManager bm = (BatteryManager) getSystemService(Context.BATTERY_SERVICE);
                    int batteryLevel = 0;
                    if (bm != null) {
                        batteryLevel = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
                    }
                    
                    String textToAnnounce = "Saat ini jam " + hour + " lewat " + minute + " menit. Sisa baterai " + batteryLevel + " persen.";
                    Toast.makeText(this, textToAnnounce, Toast.LENGTH_LONG).show();
                    speakGuide(textToAnnounce);
                }
                last_x = x;
                last_y = y;
                last_z = z;
            }
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    @Override
    protected void onResume() {
        super.onResume();
        if (sensorManager != null && accelerometer != null) {
            sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_NORMAL);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
    }
}