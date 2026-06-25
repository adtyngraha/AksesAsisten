package id.rahaa.tugasakhir2.base;

import android.content.Context;
import android.os.Bundle;
import android.os.Vibrator;
import android.os.VibrationEffect;
import android.os.Build;
import android.speech.tts.TextToSpeech;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.LayoutRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.graphics.Insets;

import java.util.Locale;

import id.rahaa.tugasakhir2.R;
import id.rahaa.tugasakhir2.helper.PreferenceHelper;

public abstract class BaseActivity extends AppCompatActivity implements TextToSpeech.OnInitListener {
    protected PreferenceHelper prefs;
    protected TextToSpeech tts;
    private boolean ttsInitialized = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        prefs = new PreferenceHelper(this);
        
        // 1. Terapkan Tema Kontras Tinggi jika diaktifkan
        if (prefs.isHighContrast()) {
            setTheme(R.style.Theme_AksesAsisten_HighContrast);
        } else {
            setTheme(R.style.Theme_AksesAsisten);
        }

        super.onCreate(savedInstanceState);
        
        // Inisialisasi TextToSpeech secara lokal
        tts = new TextToSpeech(this, this);
    }

    @Override
    public void setContentView(@LayoutRes int layoutResID) {
        super.setContentView(layoutResID);
        setupAccessibility();
    }

    @Override
    public void setContentView(View view) {
        super.setContentView(view);
        setupAccessibility();
    }

    private void setupAccessibility() {
        // 1. Terapkan Edge-to-Edge Window Insets secara dinamis agar aman dari notch/navigation bar
        View contentView = findViewById(android.R.id.content);
        if (contentView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(contentView, (v, windowInsets) -> {
                Insets insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(insets.left, insets.top, insets.right, insets.bottom);
                return windowInsets;
            });
        }

        // 2. Sesuaikan Ukuran Huruf Secara Rekursif
        float multiplier = getFontMultiplier();
        if (multiplier != 1.0f) {
            adjustFontSizes(contentView, multiplier);
        }

        // 3. Konfigurasi Tombol Petunjuk Suara jika ada di layout
        View btnGuide = findViewById(R.id.btn_guide);
        if (btnGuide != null) {
            btnGuide.setOnClickListener(v -> {
                vibrate();
                speakGuide(getGuideText());
            });
        }

        // Konfigurasi Tombol Kembali jika ada di layout
        View btnBack = findViewById(R.id.btn_back);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> {
                vibrate();
                finish();
            });
        }
    }

    protected float getFontMultiplier() {
        String size = prefs.getFontSize();
        switch (size) {
            case "large":
                return 1.3f;
            case "xlarge":
                return 1.6f;
            default:
                return 1.0f;
        }
    }

    private void adjustFontSizes(View view, float multiplier) {
        if (view == null) return;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                adjustFontSizes(group.getChildAt(i), multiplier);
            }
        } else if (view instanceof TextView) {
            TextView tv = (TextView) view;
            if (tv.getTag() == null) {
                tv.setTag(tv.getTextSize());
            }
            float originalSize = (Float) tv.getTag();
            tv.setTextSize(TypedValue.COMPLEX_UNIT_PX, originalSize * multiplier);
        }
    }

    // Getar selama 50ms untuk feedback motorik
    public void vibrate() {
        if (!prefs.isVibrateEnabled()) return;
        Vibrator vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        if (vibrator != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                vibrator.vibrate(50);
            }
        }
    }

    // Mengucapkan teks petunjuk
    protected void speakGuide(String text) {
        if (ttsInitialized && text != null && !text.isEmpty()) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "GUIDE");
        } else {
            Toast.makeText(this, "Suara sedang disiapkan...", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onInit(int status) {
        if (status == TextToSpeech.SUCCESS) {
            int result = tts.setLanguage(new Locale("id", "ID"));
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                // Fallback ke bahasa default perangkat jika Indonesia tidak tersedia
                tts.setLanguage(Locale.getDefault());
            }
            ttsInitialized = true;
        }
    }

    // Harus di-override oleh setiap Activity untuk teks panduan suaranya
    protected abstract String getGuideText();

    @Override
    protected void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroy();
    }
}
