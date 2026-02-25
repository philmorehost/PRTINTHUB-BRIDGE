package com.dgv6.smsbridge;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Switch;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.work.Data;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

public class SettingsActivity extends AppCompatActivity {

    private EditText etUrl, etSecret;
    private Switch retrySwitch;
    private Button btnSave, btnTestConnection;
    private SharedPreferences sharedPreferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        initializeViews();
        sharedPreferences = getSharedPreferences("SmsBridgePrefs", MODE_PRIVATE);

        loadSettings();
        btnSave.setOnClickListener(v -> saveSettings());
        btnTestConnection.setOnClickListener(v -> testConnection());
    }

    private void initializeViews() {
        etUrl = findViewById(R.id.etUrl);
        etSecret = findViewById(R.id.etSecret);
        retrySwitch = findViewById(R.id.allow_retries_switch);
        btnSave = findViewById(R.id.btnSave);
        btnTestConnection = findViewById(R.id.btnTestConnection);
    }

    private void loadSettings() {
        etUrl.setText(sharedPreferences.getString("url", "https://v6.datagifting.com.ng/web/api/endpoint.php"));
        etSecret.setText(sharedPreferences.getString("secret", "ff28521272bfef24ac887ebc75758aba"));
        retrySwitch.setChecked(sharedPreferences.getBoolean("allow_retries", true));
    }

    private void saveSettings() {
        String url = etUrl.getText().toString().trim();
        String secret = etSecret.getText().toString().trim();

        if (url.isEmpty() || secret.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
        } else {
            sharedPreferences.edit()
                    .putString("url", url)
                    .putString("secret", secret)
                    .putBoolean("allow_retries", retrySwitch.isChecked())
                    .apply();
            Toast.makeText(this, "Settings Saved", Toast.LENGTH_SHORT).show();
            finish(); // Close the activity and return to the main screen
        }
    }

    private void testConnection() {
        String url = etUrl.getText().toString().trim();
        String secret = etSecret.getText().toString().trim();

        if (url.isEmpty() || secret.isEmpty()) {
            Toast.makeText(this, "Please save settings before testing", Toast.LENGTH_SHORT).show();
            return;
        }

        Data data = new Data.Builder()
                .putString("message_body", "Test connection from DGV6 SMS Bridge")
                .build();

        OneTimeWorkRequest forwardingRequest = new OneTimeWorkRequest.Builder(ForwardingWorker.class)
                .setInputData(data)
                .build();

        WorkManager.getInstance(this).enqueue(forwardingRequest);
        Toast.makeText(this, "Test message sent! Check the logs for details.", Toast.LENGTH_SHORT).show();
    }
}
