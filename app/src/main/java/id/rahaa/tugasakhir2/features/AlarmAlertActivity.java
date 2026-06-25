package id.rahaa.tugasakhir2.features;

import android.app.KeyguardManager;
import android.content.Context;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.WindowManager;
import android.widget.TextView;
import java.io.IOException;
import id.rahaa.tugasakhir2.R;
import id.rahaa.tugasakhir2.base.BaseActivity;

public class AlarmAlertActivity extends BaseActivity {

    private MediaPlayer mediaPlayer;
    private Vibrator vibrator;
    private String taskName = "Aktivitas Harian";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Konfigurasi flags agar tampil di atas lock screen sebelum super.onCreate
        setupLockScreenFlags();

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alarm_alert);

        if (getIntent() != null && getIntent().hasExtra("task_name")) {
            taskName = getIntent().getStringExtra("task_name");
        }

        TextView tvTask = findViewById(R.id.tv_alarm_task);
        if (tvTask != null) {
            tvTask.setText(taskName);
        }

        // Jalankan bunyi alarm looping
        startAlarmSound();

        // Jalankan getaran looping
        startAlarmVibration();

        // Ucapkan panduan suara (aksesibilitas)
        findViewById(R.id.btn_dismiss_alarm).setOnClickListener(v -> {
            vibrate();
            dismissAlarm();
        });
    }

    private void setupLockScreenFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
            KeyguardManager keyguardManager = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
            if (keyguardManager != null) {
                keyguardManager.requestDismissKeyguard(this, null);
            }
        } else {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                    | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
                    | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                    | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
    }

    private void startAlarmSound() {
        Uri alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
        if (alarmUri == null) {
            alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
        }

        mediaPlayer = new MediaPlayer();
        try {
            mediaPlayer.setDataSource(this, alarmUri);
            mediaPlayer.setAudioStreamType(AudioManager.STREAM_ALARM);
            mediaPlayer.setLooping(true);
            mediaPlayer.prepare();
            mediaPlayer.start();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void startAlarmVibration() {
        vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        if (vibrator != null && vibrator.hasVibrator()) {
            long[] pattern = {0, 800, 800}; // getar 800ms, diam 800ms
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0));
            } else {
                vibrator.vibrate(pattern, 0);
            }
        }
    }

    private void dismissAlarm() {
        stopAlarmResources();
        finish();
    }

    private void stopAlarmResources() {
        if (mediaPlayer != null) {
            try {
                if (mediaPlayer.isPlaying()) {
                    mediaPlayer.stop();
                }
            } catch (Exception ignored) {}
            mediaPlayer.release();
            mediaPlayer = null;
        }

        if (vibrator != null) {
            vibrator.cancel();
            vibrator = null;
        }
    }

    @Override
    protected void onUserLeaveHint() {
        super.onUserLeaveHint();
        // Hentikan alarm jika pengguna menekan tombol Home / keluar dari layar alarm
        dismissAlarm();
    }

    @Override
    protected void onDestroy() {
        stopAlarmResources();
        super.onDestroy();
    }

    @Override
    protected String getGuideText() {
        return "Alarm pengingat berbunyi. Saatnya melakukan: " + taskName + ". Sentuh tombol merah di bawah layar untuk mematikan alarm.";
    }
}
