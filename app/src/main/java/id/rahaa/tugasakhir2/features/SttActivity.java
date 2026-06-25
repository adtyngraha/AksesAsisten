package id.rahaa.tugasakhir2.features;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.Locale;

import id.rahaa.tugasakhir2.R;
import id.rahaa.tugasakhir2.base.BaseActivity;

public class SttActivity extends BaseActivity {

    private static final int REQUEST_RECORD_AUDIO_PERMISSION = 200;
    private Button btnListen;
    private TextView tvStatus;
    private TextView tvResult;
    private SpeechRecognizer speechRecognizer;
    private boolean isListening = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_stt);

        btnListen = findViewById(R.id.btn_listen);
        tvStatus = findViewById(R.id.tv_status);
        tvResult = findViewById(R.id.tv_result);

        // Inisialisasi SpeechRecognizer bawaan Android
        if (SpeechRecognizer.isRecognitionAvailable(this)) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
            setupSpeechListener();
        } else {
            tvStatus.setText("Status: Fitur suara tidak didukung di perangkat ini");
            btnListen.setEnabled(false);
        }

        btnListen.setOnClickListener(v -> {
            vibrate();
            if (isListening) {
                stopListening();
            } else {
                checkPermissionAndStart();
            }
        });
    }

    private void checkPermissionAndStart() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.RECORD_AUDIO}, REQUEST_RECORD_AUDIO_PERMISSION);
        } else {
            startListening();
        }
    }

    private void startListening() {
        if (speechRecognizer == null) return;

        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID");
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "id-ID");
        intent.putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, "id-ID");
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);

        speechRecognizer.startListening(intent);
        isListening = true;
        btnListen.setText("Sedang Mendengarkan... (Tekan untuk Stop)");
        btnListen.setBackgroundTintList(ContextCompat.getColorStateList(this, android.R.color.holo_red_dark));
        tvStatus.setText("Status: Mendengarkan suara Anda...");
    }

    private void stopListening() {
        if (speechRecognizer != null) {
            speechRecognizer.stopListening();
        }
        isListening = false;
        btnListen.setText("Mulai Mendengar");
        btnListen.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.normal_primary));
        tvStatus.setText("Status: Berhenti mendengarkan");
    }

    private void setupSpeechListener() {
        speechRecognizer.setRecognitionListener(new RecognitionListener() {
            @Override
            public void onReadyForSpeech(Bundle params) {}

            @Override
            public void onBeginningOfSpeech() {}

            @Override
            public void onRmsChanged(float rmsdB) {}

            @Override
            public void onBufferReceived(byte[] buffer) {}

            @Override
            public void onEndOfSpeech() {
                isListening = false;
                btnListen.setText("Mulai Mendengar");
                btnListen.setBackgroundTintList(ContextCompat.getColorStateList(SttActivity.this, R.color.normal_primary));
                tvStatus.setText("Status: Memproses suara...");
            }

            @Override
            public void onError(int error) {
                isListening = false;
                btnListen.setText("Mulai Mendengar");
                btnListen.setBackgroundTintList(ContextCompat.getColorStateList(SttActivity.this, R.color.normal_primary));
                
                String message;
                switch (error) {
                    case SpeechRecognizer.ERROR_AUDIO:
                        message = "Kesalahan perekaman audio";
                        break;
                    case SpeechRecognizer.ERROR_NO_MATCH:
                        message = "Suara tidak terdengar jelas, coba lagi";
                        break;
                    case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:
                        message = "Waktu habis, silakan coba lagi";
                        break;
                    default:
                        message = "Kesalahan mikrofon, pastikan koneksi ada";
                        break;
                }
                tvStatus.setText("Status: " + message);
            }

            @Override
            public void onResults(Bundle results) {
                ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (matches != null && !matches.isEmpty()) {
                    tvResult.setText(matches.get(0));
                    tvStatus.setText("Status: Selesai menerjemahkan");
                    
                    // Mainkan haptic vibration sukses
                    vibrate();
                }
            }

            @Override
            public void onPartialResults(Bundle partialResults) {
                ArrayList<String> matches = partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (matches != null && !matches.isEmpty()) {
                    tvResult.setText(matches.get(0));
                }
            }

            @Override
            public void onEvent(int eventType, Bundle params) {}
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_RECORD_AUDIO_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startListening();
            } else {
                Toast.makeText(this, "Izin mikrofon ditolak. Fitur tidak dapat dijalankan.", Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    protected String getGuideText() {
        return getString(R.string.guide_stt);
    }

    @Override
    protected void onDestroy() {
        if (speechRecognizer != null) {
            speechRecognizer.destroy();
        }
        super.onDestroy();
    }
}
