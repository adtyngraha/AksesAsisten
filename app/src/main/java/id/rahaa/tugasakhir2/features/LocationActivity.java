package id.rahaa.tugasakhir2.features;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import id.rahaa.tugasakhir2.R;
import id.rahaa.tugasakhir2.base.BaseActivity;

public class LocationActivity extends BaseActivity implements LocationListener {

    private static final int PERMISSION_REQUEST_LOCATION = 101;
    private TextView tvAddress;
    private TextView tvCoordinates;
    private Button btnDetectLocation;
    private Button btnShareLocation;
    private LocationManager locationManager;
    private boolean isSearching = false;
    private String currentAddress = "";
    private double currentLat = 0.0;
    private double currentLon = 0.0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_location);

        tvAddress = findViewById(R.id.tv_address);
        tvCoordinates = findViewById(R.id.tv_coordinates);
        btnDetectLocation = findViewById(R.id.btn_detect_location);
        btnShareLocation = findViewById(R.id.btn_share_location);

        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);

        btnDetectLocation.setOnClickListener(v -> {
            vibrate();
            startLocationSearch();
        });

        btnShareLocation.setOnClickListener(v -> {
            vibrate();
            shareLocation();
        });

        // Mulai pencarian otomatis saat layar dibuka pertama kali
        startLocationSearch();
    }

    private void startLocationSearch() {
        if (isSearching) return;

        // Cek izin lokasi
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                    PERMISSION_REQUEST_LOCATION);
            return;
        }

        // Periksa apakah provider lokasi aktif
        boolean gpsEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER);
        boolean networkEnabled = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);

        if (!gpsEnabled && !networkEnabled) {
            String errorMsg = "GPS atau Layanan Lokasi dinonaktifkan. Silakan aktifkan GPS Anda.";
            tvAddress.setText(errorMsg);
            speakGuide(errorMsg);
            return;
        }

        isSearching = true;
        tvAddress.setText("Sedang mendeteksi sinyal GPS dan melacak alamat posisi Anda...");
        speakGuide("Sedang mendeteksi posisi Anda. Mohon tunggu sebentar.");

        // Coba request update dari NETWORK_PROVIDER terlebih dahulu karena lebih cepat didapat di dalam ruangan
        if (networkEnabled) {
            locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 1000, 1, this);
        }
        // Coba juga GPS_PROVIDER untuk akurasi presisi luar ruangan
        if (gpsEnabled) {
            locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 1, this);
        }
    }

    @Override
    public void onLocationChanged(@NonNull Location location) {
        // Hentikan pelacakan jika koordinat sudah didapat agar hemat daya
        locationManager.removeUpdates(this);
        isSearching = false;

        currentLat = location.getLatitude();
        currentLon = location.getLongitude();

        tvCoordinates.setText(String.format(Locale.US, "Koordinat: %.6f, %.6f", currentLat, currentLon));

        // Jalankan Geocoding di thread latar belakang untuk menghindari ANR
        new Thread(() -> {
            Geocoder geocoder = new Geocoder(LocationActivity.this, new Locale("id", "ID"));
            try {
                List<Address> addresses = geocoder.getFromLocation(currentLat, currentLon, 1);
                if (addresses != null && !addresses.isEmpty()) {
                    Address address = addresses.get(0);
                    
                    // Bangun string alamat lengkap yang informatif
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i <= address.getMaxAddressLineIndex(); i++) {
                        sb.append(address.getAddressLine(i));
                        if (i < address.getMaxAddressLineIndex()) {
                            sb.append(", ");
                        }
                    }
                    currentAddress = sb.toString();
                } else {
                    currentAddress = "Koordinat terdeteksi, namun alamat tidak ditemukan oleh Geocoder.";
                }
            } catch (IOException e) {
                currentAddress = "Koordinat terdeteksi, gagal menerjemahkan alamat (koneksi terputus).";
                e.printStackTrace();
            }

            // Tampilkan hasil dan ucapkan di UI Thread
            runOnUiThread(() -> {
                tvAddress.setText(currentAddress);
                speakGuide("Lokasi Anda saat ini di: " + currentAddress);
            });
        }).start();
    }

    private void shareLocation() {
        if (currentAddress.isEmpty() || currentAddress.startsWith("Tekan") || currentAddress.startsWith("Sedang")) {
            Toast.makeText(this, "Alamat belum terdeteksi. Silakan lacak dahulu.", Toast.LENGTH_SHORT).show();
            speakGuide("Lokasi belum didapat. Silakan lakukan deteksi lokasi terlebih dahulu.");
            return;
        }

        String shareText = "Halo, saya sedang berada di: " + currentAddress + 
                "\nKoordinat: https://maps.google.com/?q=" + currentLat + "," + currentLon;
                
        Intent sendIntent = new Intent();
        sendIntent.setAction(Intent.ACTION_SEND);
        sendIntent.putExtra(Intent.EXTRA_TEXT, shareText);
        sendIntent.setType("text/plain");

        Intent shareIntent = Intent.createChooser(sendIntent, "Bagikan Lokasi Anda");
        startActivity(shareIntent);
        speakGuide("Membuka menu bagikan lokasi.");
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_LOCATION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startLocationSearch();
            } else {
                String deniedMsg = "Izin akses lokasi ditolak. Fitur lokasi tidak dapat digunakan.";
                tvAddress.setText(deniedMsg);
                speakGuide(deniedMsg);
            }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (locationManager != null) {
            locationManager.removeUpdates(this);
        }
        isSearching = false;
    }

    @Override
    protected String getGuideText() {
        return getString(R.string.guide_location);
    }

    @Override
    public void onStatusChanged(String provider, int status, Bundle extras) {}

    @Override
    public void onProviderEnabled(@NonNull String provider) {}

    @Override
    public void onProviderDisabled(@NonNull String provider) {}
}
