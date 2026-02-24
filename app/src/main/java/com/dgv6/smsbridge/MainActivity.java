package com.dgv6.smsbridge;

import android.Manifest;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class MainActivity extends AppCompatActivity {

    private EditText etUrl, etSecret;
    private Button btnSave;
    private SharedPreferences sharedPreferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etUrl = findViewById(R.id.etUrl);
        etSecret = findViewById(R.id.etSecret);
        btnSave = findViewById(R.id.btnSave);

        sharedPreferences = getSharedPreferences("SmsBridgePrefs", MODE_PRIVATE);

        etUrl.setText(sharedPreferences.getString("url", ""));
        etSecret.setText(sharedPreferences.getString("secret", ""));

        btnSave.setOnClickListener(v -> {
            String url = etUrl.getText().toString().trim();
            String secret = etSecret.getText().toString().trim();

            if (url.isEmpty() || secret.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            } else {
                sharedPreferences.edit()
                        .putString("url", url)
                        .putString("secret", secret)
                        .apply();
                Toast.makeText(this, "Settings Saved", Toast.LENGTH_SHORT).show();
            }
        });

        requestPermissions();
    }

    private void requestPermissions() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.RECEIVE_SMS}, 101);
        }
    }
}
