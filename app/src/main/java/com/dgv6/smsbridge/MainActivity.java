package com.dgv6.smsbridge;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import android.text.method.ScrollingMovementMethod;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private SharedPreferences sharedPreferences;
    private TextView terminalLog, totalProcessed, successfulBridges, failedBridges, simStatus;

    private BroadcastReceiver logReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if ("update-log".equals(intent.getAction())) {
                // Check if there's a message to prevent processing empty intents for UI refresh
                if (intent.hasExtra("log_message")) {
                    String message = intent.getStringExtra("log_message");
                    appendToTerminalLog(message);
                }
                updateDashboard(); // Always update dashboard
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initializeViews();
        sharedPreferences = getSharedPreferences("SmsBridgePrefs", MODE_PRIVATE);

        setupUI();
        updateDashboard();
        detectSims();
        requestPermissionsIfNeeded();

        LocalBroadcastManager.getInstance(this).registerReceiver(logReceiver, new IntentFilter("update-log"));
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateDashboard();
        detectSims();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        LocalBroadcastManager.getInstance(this).unregisterReceiver(logReceiver);
    }

    private void initializeViews() {
        totalProcessed = findViewById(R.id.total_processed);
        successfulBridges = findViewById(R.id.successful_bridges);
        failedBridges = findViewById(R.id.failed_bridges);
        simStatus = findViewById(R.id.sim_status);
        terminalLog = findViewById(R.id.terminal_log);
        ImageButton settingsButton = findViewById(R.id.settings_button);
        settingsButton.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
    }

    private void setupUI() {
        terminalLog.setMovementMethod(new ScrollingMovementMethod());
    }

    private void updateDashboard() {
        int total = sharedPreferences.getInt("total_processed", 0);
        int successful = sharedPreferences.getInt("successful_bridges", 0);
        int failed = sharedPreferences.getInt("failed_bridges", 0);

        totalProcessed.setText("Total Processed: " + total);
        successfulBridges.setText("Successful Bridges: " + successful);
        failedBridges.setText("Blocked Duplicates: " + failed);
    }

    private void detectSims() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
            SubscriptionManager sm = (SubscriptionManager) getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE);
            if (sm != null) {
                List<SubscriptionInfo> sis = sm.getActiveSubscriptionInfoList();
                if (sis != null) {
                    simStatus.setText("Detected SIMs: " + sis.size());
                    return;
                }
            }
            simStatus.setText("Detected SIMs: 0");
        } else {
            simStatus.setText("SIM detection permission needed.");
        }
    }

    private void requestPermissionsIfNeeded() {
        String[] permissions = {
                Manifest.permission.RECEIVE_SMS,
                Manifest.permission.READ_SMS,
                Manifest.permission.READ_PHONE_STATE,
                Manifest.permission.INTERNET
        };
        boolean allPermissionsGranted = true;
        for (String permission : permissions) {
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                allPermissionsGranted = false;
                break;
            }
        }

        if (!allPermissionsGranted) {
            ActivityCompat.requestPermissions(this, permissions, 101);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 101) {
            detectSims(); // Re-check SIM status after permission grant
        }
    }

    private void appendToTerminalLog(String message) {
         if (message != null && !message.trim().isEmpty()) {
            terminalLog.append("\n" + message);
        }
    }
}
