package id.rahaa.tugasakhir2.features;

import android.content.Intent;
import android.os.Bundle;
import android.widget.CheckBox;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import id.rahaa.tugasakhir2.MainActivity;
import id.rahaa.tugasakhir2.R;
import id.rahaa.tugasakhir2.base.BaseActivity;

public class SettingsActivity extends BaseActivity {

    private RadioGroup rgFontSize;
    private RadioButton rbNormal, rbLarge, rbXLarge;
    private CheckBox cbHighContrast, cbVibrate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        rgFontSize = findViewById(R.id.rg_font_size);
        rbNormal = findViewById(R.id.rb_font_normal);
        rbLarge = findViewById(R.id.rb_font_large);
        rbXLarge = findViewById(R.id.rb_font_xlarge);
        cbHighContrast = findViewById(R.id.cb_high_contrast);
        cbVibrate = findViewById(R.id.cb_vibrate);

        // Muat Setelan Terdaftar ke UI
        String fontSize = prefs.getFontSize();
        if (fontSize.equals("large")) {
            rbLarge.setChecked(true);
        } else if (fontSize.equals("xlarge")) {
            rbXLarge.setChecked(true);
        } else {
            rbNormal.setChecked(true);
        }

        cbHighContrast.setChecked(prefs.isHighContrast());
        cbVibrate.setChecked(prefs.isVibrateEnabled());

        // Tombol Simpan
        findViewById(R.id.btn_save_settings).setOnClickListener(v -> {
            vibrate();
            saveAccessibilitySettings();
        });
    }

    private void saveAccessibilitySettings() {
        // Tentukan Pilihan Font
        String selectedFont = "normal";
        int checkedId = rgFontSize.getCheckedRadioButtonId();
        if (checkedId == R.id.rb_font_large) {
            selectedFont = "large";
        } else if (checkedId == R.id.rb_font_xlarge) {
            selectedFont = "xlarge";
        }

        // Simpan ke PreferenceHelper
        prefs.setFontSize(selectedFont);
        prefs.setHighContrast(cbHighContrast.isChecked());
        prefs.setVibrateEnabled(cbVibrate.isChecked());

        Toast.makeText(this, "Pengaturan disimpan!", Toast.LENGTH_SHORT).show();
        speakGuide("Pengaturan disimpan. Halaman utama sedang dimuat ulang.");

        // Muat ulang MainActivity dengan membersihkan tumpukan Activity agar tema/font baru langsung diterapkan global
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected String getGuideText() {
        return getString(R.string.guide_settings);
    }
}
