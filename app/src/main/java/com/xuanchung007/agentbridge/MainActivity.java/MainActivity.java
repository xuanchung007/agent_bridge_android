package com.xuanchung007.agentbridge;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import rikka.shizuku.Shizuku;

public class MainActivity extends AppCompatActivity {
    private TextView statusText, tokenText;
    private Button permissionBtn, startStopBtn;
    private boolean bridgeRunning = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        statusText = findViewById(R.id.status);
        tokenText = findViewById(R.id.token);
        permissionBtn = findViewById(R.id.btn_permission);
        startStopBtn = findViewById(R.id.btn_start_stop);

        String token = TokenManager.getToken(this);
        tokenText.setText("Token: " + token);

        permissionBtn.setOnClickListener(v -> requestShizukuPermission());
        startStopBtn.setOnClickListener(v -> toggleBridge());
        updateStatus();
    }

    private void requestShizukuPermission() {
        try {
            if (Shizuku.isPreV11()) {
                Toast.makeText(this, "Shizuku v11 not supported", Toast.LENGTH_SHORT).show();
                return;
            }
            Shizuku.requestPermission(0);
        } catch (Exception e) {
            Toast.makeText(this, "Shizuku not available: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void toggleBridge() {
        try {
            if (!Shizuku.pingBinder()) {
                Toast.makeText(this, "Shizuku is not running", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!Shizuku.isPreV11() && Shizuku.checkSelfPermission() != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Shizuku permission not granted", Toast.LENGTH_SHORT).show();
                return;
            }
        } catch (Exception e) {
            Toast.makeText(this, "Shizuku error: " + e.getMessage(), Toast.LENGTH_LONG).show();
            return;
        }
        Intent intent = new Intent(this, BridgeService.class);
        if (bridgeRunning) {
            stopService(intent);
            bridgeRunning = false;
            startStopBtn.setText("Start Bridge");
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent);
            } else {
                startService(intent);
            }
            bridgeRunning = true;
            startStopBtn.setText("Stop Bridge");
        }
        updateStatus();
    }

    private void updateStatus() {
        boolean shizukuOk = false;
        try { shizukuOk = Shizuku.pingBinder(); } catch (Exception ignored) {}
        statusText.setText("Shizuku: " + (shizukuOk ? "Connected" : "Not connected")
                + "\nBridge: " + (bridgeRunning ? "Running" : "Stopped")
                + "\nPort: 18790");
    }
}
