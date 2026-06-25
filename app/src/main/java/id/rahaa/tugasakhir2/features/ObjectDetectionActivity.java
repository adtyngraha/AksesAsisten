package id.rahaa.tugasakhir2.features;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.CameraCharacteristics;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.List;

import id.rahaa.tugasakhir2.R;
import id.rahaa.tugasakhir2.base.BaseActivity;

public class ObjectDetectionActivity extends BaseActivity {

    private static final int REQUEST_CAMERA_PERMISSION = 101;
    
    private TextureView textureView;
    private BoundingBoxView boundingBoxView;
    private TextView tvDetectedObject;
    private CheckBox cbMuteVoice;
    private LinearLayout layoutErrorModel;
    private TextView tvErrorDetails;

    private CameraDevice cameraDevice;
    private CameraCaptureSession cameraCaptureSession;
    private HandlerThread backgroundThread;
    private Handler backgroundHandler;
    
    private Yolov8Detector objectDetector;
    private boolean isCameraOpen = false;
    private boolean isDetecting = false;
    private int cameraFacing = CameraCharacteristics.LENS_FACING_BACK; // Default ke kamera belakang
    
    // throttling pengucapan TTS
    private String lastSpokenObject = "";
    private long lastSpokenTime = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_object_detection);

        textureView = findViewById(R.id.texture_view);
        boundingBoxView = findViewById(R.id.bounding_box_view);
        tvDetectedObject = findViewById(R.id.tv_detected_object);
        cbMuteVoice = findViewById(R.id.cb_mute_voice);
        layoutErrorModel = findViewById(R.id.layout_error_model);
        tvErrorDetails = findViewById(R.id.tv_error_details);

        // 1. Periksa berkas model TFLite di folder assets sebelum dijalankan
        if (!checkModelFileExists("yolov8n-oiv7.tflite")) {
            showModelError("Berkas model 'yolov8n-oiv7.tflite' belum dipasang di folder assets aplikasi.");
            return;
        }

        // 2. Inisialisasi Model TensorFlow Lite
        try {
            objectDetector = Yolov8Detector.create(this, "yolov8n-oiv7.tflite", "classes_oiv7.txt");
        } catch (IOException e) {
            showModelError("Kesalahan memuat file model: " + e.getMessage());
            return;
        }

        // 3. Konfigurasi Listener Kamera
        textureView.setSurfaceTextureListener(textureListener);

        // 4. Setup Tombol Balik Kamera
        findViewById(R.id.btn_switch_camera).setOnClickListener(v -> {
            vibrate();
            toggleCamera();
        });
    }

    private boolean checkModelFileExists(String filename) {
        try {
            InputStream is = getAssets().open(filename);
            is.close();
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private void showModelError(String message) {
        layoutErrorModel.setVisibility(View.VISIBLE);
        tvErrorDetails.setText(message + "\n\nSilakan download model 'yolov8n-oiv7.tflite' dan letakkan di dalam direktori 'app/src/main/assets/' proyek Anda.");
        tvDetectedObject.setText("AI Tidak Aktif");
    }

    // --- Pemrosesan Kamera & Frame Loop ---
    private final TextureView.SurfaceTextureListener textureListener = new TextureView.SurfaceTextureListener() {
        @Override
        public void onSurfaceTextureAvailable(@NonNull SurfaceTexture surface, int width, int height) {
            checkCameraPermissionAndOpen();
        }

        @Override
        public void onSurfaceTextureSizeChanged(@NonNull SurfaceTexture surface, int width, int height) {}

        @Override
        public boolean onSurfaceTextureDestroyed(@NonNull SurfaceTexture surface) {
            return true;
        }

        @Override
        public void onSurfaceTextureUpdated(@NonNull SurfaceTexture surface) {}
    };

    private void checkCameraPermissionAndOpen() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, REQUEST_CAMERA_PERMISSION);
        } else {
            openCamera();
        }
    }

    private void openCamera() {
        CameraManager manager = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
        try {
            if (manager != null) {
                String cameraId = getCameraId(manager, cameraFacing);
                if (ActivityCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                    return;
                }
                manager.openCamera(cameraId, stateCallback, backgroundHandler);
            }
        } catch (CameraAccessException e) {
            Toast.makeText(this, "Gagal mengakses kamera: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private String getCameraId(CameraManager manager, int facing) throws CameraAccessException {
        for (String id : manager.getCameraIdList()) {
            CameraCharacteristics characteristics = manager.getCameraCharacteristics(id);
            Integer characteristicFacing = characteristics.get(CameraCharacteristics.LENS_FACING);
            if (characteristicFacing != null && characteristicFacing == facing) {
                return id;
            }
        }
        return manager.getCameraIdList()[0]; // Fallback ke kamera pertama jika tidak ditemukan
    }

    private void toggleCamera() {
        closeCamera();
        if (cameraFacing == CameraCharacteristics.LENS_FACING_BACK) {
            cameraFacing = CameraCharacteristics.LENS_FACING_FRONT;
            Toast.makeText(this, "Menggunakan Kamera Depan", Toast.LENGTH_SHORT).show();
            speakGuide("Menggunakan kamera depan.");
        } else {
            cameraFacing = CameraCharacteristics.LENS_FACING_BACK;
            Toast.makeText(this, "Menggunakan Kamera Belakang", Toast.LENGTH_SHORT).show();
            speakGuide("Menggunakan kamera belakang.");
        }
        openCamera();
    }

    private final CameraDevice.StateCallback stateCallback = new CameraDevice.StateCallback() {
        @Override
        public void onOpened(@NonNull CameraDevice camera) {
            cameraDevice = camera;
            isCameraOpen = true;
            createCameraPreview();
        }

        @Override
        public void onDisconnected(@NonNull CameraDevice camera) {
            cameraDevice.close();
            cameraDevice = null;
            isCameraOpen = false;
        }

        @Override
        public void onError(@NonNull CameraDevice camera, int error) {
            if (cameraDevice != null) {
                cameraDevice.close();
                cameraDevice = null;
            }
            isCameraOpen = false;
        }
    };

    private void createCameraPreview() {
        try {
            SurfaceTexture texture = textureView.getSurfaceTexture();
            if (texture == null) return;
            texture.setDefaultBufferSize(640, 480); // Resolusi optimal deteksi real-time
            Surface surface = new Surface(texture);

            final CaptureRequest.Builder captureBuilder = cameraDevice.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
            captureBuilder.addTarget(surface);

            cameraDevice.createCaptureSession(Collections.singletonList(surface), new CameraCaptureSession.StateCallback() {
                @Override
                public void onConfigured(@NonNull CameraCaptureSession session) {
                    if (cameraDevice == null) return;
                    cameraCaptureSession = session;
                    try {
                        captureBuilder.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
                        cameraCaptureSession.setRepeatingRequest(captureBuilder.build(), null, backgroundHandler);
                        
                        // Mulai Loop Deteksi Frame
                        startDetectionLoop();
                    } catch (CameraAccessException e) {
                        e.printStackTrace();
                    }
                }

                @Override
                public void onConfigureFailed(@NonNull CameraCaptureSession session) {
                    Toast.makeText(ObjectDetectionActivity.this, "Konfigurasi kamera gagal", Toast.LENGTH_SHORT).show();
                }
            }, backgroundHandler);
        } catch (CameraAccessException e) {
            e.printStackTrace();
        }
    }

    private void startDetectionLoop() {
        isDetecting = true;
        backgroundHandler.post(detectionRunnable);
    }

    private final Runnable detectionRunnable = new Runnable() {
        @Override
        public void run() {
            if (isDetecting && objectDetector != null && textureView.isAvailable()) {
                // Ambil Frame bitmap dari TextureView secara langsung
                Bitmap bitmap = textureView.getBitmap();
                if (bitmap != null) {
                    final List<Detection> results = objectDetector.detect(bitmap);
                    runOnUiThread(() -> processResults(results, bitmap.getWidth(), bitmap.getHeight()));
                }
            }
            // Ulangi deteksi setiap 150ms agar HP tidak lag / panas (sangat efisien!)
            if (isDetecting) {
                backgroundHandler.postDelayed(this, 150);
            }
        }
    };

    private void processResults(List<Detection> results, int width, int height) {
        if (boundingBoxView != null) {
            boundingBoxView.setResults(results, width, height);
        }

        if (results == null || results.isEmpty()) {
            tvDetectedObject.setText("Mencari Objek...");
            return;
        }

        // Objek dengan akurasi tertinggi berada di indeks pertama
        Detection topDetection = results.get(0);
        if (!topDetection.getCategories().isEmpty()) {
            String rawLabel = topDetection.getCategories().get(0).getLabel();
            String label = translateLabel(rawLabel);
            float score = topDetection.getCategories().get(0).getScore();
            
            tvDetectedObject.setText(label + " (" + String.format("%.0f%%", score * 100) + ")");

            // Throttling pembacaan suara: Ucapkan jika objek berbeda ATAU sudah lewat 3 detik sejak ucapan terakhir
            long now = System.currentTimeMillis();
            if (!cbMuteVoice.isChecked() && (now - lastSpokenTime > 3000 || !label.equals(lastSpokenObject))) {
                speakGuide("Ada " + label + " di depan Anda.");
                lastSpokenObject = label;
                lastSpokenTime = now;
            }
        }
    }

    private String translateLabel(String englishLabel) {
        if (englishLabel == null) return "";
        switch (englishLabel.toLowerCase()) {
            case "person": return "Orang";
            case "bicycle": return "Sepeda";
            case "car": return "Mobil";
            case "motorcycle": return "Motor";
            case "airplane": return "Pesawat";
            case "bus": return "Bus";
            case "train": return "Kereta";
            case "truck": return "Truk";
            case "boat": return "Perahu / Kapal";
            case "traffic light": return "Lampu Lalu Lintas";
            case "fire hydrant": return "Pilar Pemadam Kebakaran";
            case "stop sign": return "Rambu Stop";
            case "parking meter": return "Meteran Parkir";
            case "bench": return "Bangku";
            case "bird": return "Burung";
            case "cat": return "Kucing";
            case "dog": return "Anjing";
            case "horse": return "Kuda";
            case "sheep": return "Domba";
            case "cow": return "Sapi";
            case "elephant": return "Gajah";
            case "bear": return "Beruang";
            case "zebra": return "Zebra";
            case "giraffe": return "Jerapah";
            case "backpack": return "Ransel";
            case "umbrella": return "Payung";
            case "handbag": return "Tas";
            case "tie": return "Dasi";
            case "suitcase": return "Koper / Pintu";
            case "frisbee": return "Frisbee";
            case "skis": return "Papan Ski";
            case "snowboard": return "Papan Seluncur Salju";
            case "sports ball": return "Bola";
            case "kite": return "Layang-layang";
            case "baseball bat": return "Pemukul Bisbol";
            case "baseball glove": return "Sarung Tangan Bisbol";
            case "skateboard": return "Skateboard";
            case "surfboard": return "Papan Seluncur";
            case "tennis racket": return "Raket Tenis";
            case "bottle": return "Botol";
            case "wine glass": return "Gelas";
            case "cup": return "Cangkir";
            case "fork": return "Garpu";
            case "knife": return "Pisau";
            case "spoon": return "Sendok";
            case "bowl": return "Mangkuk";
            case "banana": return "Pisang";
            case "apple": return "Apel";
            case "sandwich": return "Roti Lapis";
            case "orange": return "Jeruk";
            case "broccoli": return "Brokoli";
            case "carrot": return "Wortel";
            case "hot dog": return "Hot Dog";
            case "pizza": return "Pizza";
            case "donut": return "Donat";
            case "cake": return "Kue";
            case "chair": return "Kursi";
            case "couch": return "Sofa";
            case "potted plant": return "Pot Tanaman";
            case "bed": return "Kasur";
            case "dining table": return "Meja Makan";
            case "toilet": return "Toilet / Kipas";
            case "tv": return "Televisi";
            case "laptop": return "Laptop";
            case "mouse": return "Mouse";
            case "remote": return "Remot";
            case "keyboard": return "Papan Ketik";
            case "cell phone": return "Ponsel";
            case "microwave": return "Microwave";
            case "oven": return "Oven";
            case "toaster": return "Pemanggang Roti";
            case "sink": return "Wastafel";
            case "refrigerator": return "Kulkas / Pintu";
            case "book": return "Buku";
            case "clock": return "Jam / Kipas Bulat";
            case "vase": return "Vas";
            case "scissors": return "Gunting";
            case "teddy bear": return "Boneka Beruang";
            case "hair drier": return "Pengering Rambut";
            case "toothbrush": return "Sikat Gigi";
            default: return englishLabel;
        }
    }


    // --- Siklus Hidup Thread & Kamera ---
    private void startBackgroundThread() {
        backgroundThread = new HandlerThread("CameraBackground");
        backgroundThread.start();
        backgroundHandler = new Handler(backgroundThread.getLooper());
    }

    private void stopBackgroundThread() {
        if (backgroundThread != null) {
            backgroundThread.quitSafely();
            try {
                backgroundThread.join();
                backgroundThread = null;
                backgroundHandler = null;
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }

    private void closeCamera() {
        isDetecting = false;
        if (cameraCaptureSession != null) {
            cameraCaptureSession.close();
            cameraCaptureSession = null;
        }
        if (cameraDevice != null) {
            cameraDevice.close();
            cameraDevice = null;
        }
        isCameraOpen = false;
    }

    @Override
    protected void onResume() {
        super.onResume();
        startBackgroundThread();
        if (textureView.isAvailable()) {
            openCamera();
        } else {
            textureView.setSurfaceTextureListener(textureListener);
        }
    }

    @Override
    protected void onPause() {
        closeCamera();
        stopBackgroundThread();
        super.onPause();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CAMERA_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openCamera();
            } else {
                Toast.makeText(this, "Izin kamera ditolak. Fitur AI tidak dapat berjalan.", Toast.LENGTH_LONG).show();
                finish();
            }
        }
    }

    @Override
    protected void onDestroy() {
        if (objectDetector != null) {
            objectDetector.close();
        }
        super.onDestroy();
    }

    @Override
    protected String getGuideText() {
        return getString(R.string.guide_object);
    }
}
