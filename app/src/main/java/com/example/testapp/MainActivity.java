package com.example.testapp;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import java.io.File;

public class MainActivity extends AppCompatActivity {
    static {
        System.loadLibrary("native_app");
    }

    public native String stringFromJNI();
    public native void nativeInitLogPath(String path);
    public native void nativeLogToFile(String message);

    private static final int PERMISSION_REQUEST_CODE = 1001;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Tentukan folder log: coba /storage/emulated/0/Alogchan dulu,
        // kalau tidak bisa (scoped storage Android 11+), gunakan folder aplikasi.
        File preferredDir = new File("/storage/emulated/0/Alogchan");
        File logDir = preferredDir;
        if (!logDir.exists() && !logDir.mkdirs()) {
            logDir = getExternalFilesDir("Alogchan");
            if (logDir != null && !logDir.exists()) {
                logDir.mkdirs();
            }
        }

        String logFile = (logDir != null ? logDir.getAbsolutePath() : "/storage/emulated/0/Alogchan") + "/log.txt";

        // Inisialisasi path log ke native
        nativeInitLogPath(logFile);

        // Minta izin penyimpanan jika belum diberikan
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE, Manifest.permission.READ_EXTERNAL_STORAGE},
                    PERMISSION_REQUEST_CODE);
        }

        // Catat startup ke file log via native
        nativeLogToFile("=== Aplikasi dimulai ===");
        nativeLogToFile("Folder log: " + logFile);

        TextView textView = new TextView(this);
        textView.setText(stringFromJNI());
        setContentView(textView);

        nativeLogToFile("Berhasil tampilkan hasil dari JNI ke layar (sukses)");
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            boolean granted = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            nativeLogToFile(granted ? "Izin penyimpanan diberikan" : "Izin penyimpanan ditolak");
        }
    }
}
