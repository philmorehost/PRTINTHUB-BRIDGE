package com.dgv6.smsbridge;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import androidx.annotation.NonNull;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import androidx.work.Data;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.json.JSONException;
import org.json.JSONObject;

public class ForwardingWorker extends Worker {

    public ForwardingWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        Data inputData = getInputData();
        String messageBody = inputData.getString("message_body");

        SharedPreferences sharedPreferences = getApplicationContext().getSharedPreferences("SmsBridgePrefs", Context.MODE_PRIVATE);
        String url = sharedPreferences.getString("url", "");
        String secret = sharedPreferences.getString("secret", "");

        if (url.isEmpty() || secret.isEmpty()) {
            log("Webhook URL or secret not configured.");
            return Result.failure();
        }

        try {
            JSONObject json = new JSONObject();
            json.put("secret", secret);
            json.put("message", messageBody);

            RequestBody body = RequestBody.create(json.toString(), MediaType.get("application/json; charset=utf-8"));
            Request request = new Request.Builder().url(url).post(body).build();

            log("Forwarding to: " + url);
            log("Request body: " + json.toString());

            OkHttpClient client = new OkHttpClient();
            Response response = client.newCall(request).execute();

            String responseBody = response.body() != null ? response.body().string() : "Empty response";
            log("Server response: (" + response.code() + ") " + responseBody);

            if (response.isSuccessful()) {
                updateStats(true);
                return Result.success();
            } else {
                updateStats(false);
                return Result.retry();
            }

        } catch (JSONException | IOException e) {
            log("Error forwarding message: " + e.getMessage());
            updateStats(false);
            return Result.failure();
        }
    }

    private void log(String message) {
        Intent intent = new Intent("update-log");
        String timestamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date());
        intent.putExtra("log_message", timestamp + ": " + message);
        LocalBroadcastManager.getInstance(getApplicationContext()).sendBroadcast(intent);
    }

    private void updateStats(boolean successful) {
        SharedPreferences sharedPreferences = getApplicationContext().getSharedPreferences("SmsBridgePrefs", Context.MODE_PRIVATE);
        int totalProcessed = sharedPreferences.getInt("total_processed", 0);
        sharedPreferences.edit().putInt("total_processed", totalProcessed + 1).apply();

        if (successful) {
            int successfulBridges = sharedPreferences.getInt("successful_bridges", 0);
            sharedPreferences.edit().putInt("successful_bridges", successfulBridges + 1).apply();
        } else {
            int failedBridges = sharedPreferences.getInt("failed_bridges", 0);
            sharedPreferences.edit().putInt("failed_bridges", failedBridges + 1).apply();
        }
    }
}
