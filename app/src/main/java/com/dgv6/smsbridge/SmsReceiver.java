package com.dgv6.smsbridge;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.telephony.SmsMessage;
import android.util.Log;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import org.json.JSONObject;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Scanner;

public class SmsReceiver extends BroadcastReceiver {

    private static final String TAG = "SmsReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if ("android.provider.Telephony.SMS_RECEIVED".equals(intent.getAction())) {
            Bundle bundle = intent.getExtras();
            if (bundle != null) {
                Object[] pdus = (Object[]) bundle.get("pdus");
                if (pdus != null) {
                    for (Object pdu : pdus) {
                        SmsMessage smsMessage = SmsMessage.createFromPdu((byte[]) pdu);
                        String sender = smsMessage.getDisplayOriginatingAddress();
                        String messageBody = smsMessage.getMessageBody();

                        Log.d(TAG, "SMS Received from: " + sender + ", Body: " + messageBody);
                        new Thread(() -> forwardSms(context, sender, messageBody)).start();
                    }
                }
            }
        }
    }

    private void forwardSms(Context context, String sender, String messageBody) {
        SharedPreferences sharedPreferences = context.getSharedPreferences("SmsBridgePrefs", Context.MODE_PRIVATE);
        String urlString = sharedPreferences.getString("url", "https://v6.datagifting.com.ng/web/api/endpoint.php");
        String secret = sharedPreferences.getString("secret", "ff28521272bfef24ac887ebc75758aba");
        boolean success = false;

        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlString);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json; utf-8");
            conn.setConnectTimeout(15000); // 15 seconds
            conn.setReadTimeout(15000);    // 15 seconds
            conn.setDoOutput(true);

            // **FIX: Remove hyphens from the message body**
            String cleanedMessage = messageBody.replaceAll("-", "");

            JSONObject jsonPayload = new JSONObject();
            jsonPayload.put("action", "RECEIVE_SMS");
            jsonPayload.put("secret", secret);
            jsonPayload.put("sender", sender);
            jsonPayload.put("message", cleanedMessage);
            String jsonInputString = jsonPayload.toString();

            broadcastLog(context, "Forwarding to: " + urlString);
            broadcastLog(context, "Request body: " + jsonInputString);

            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = jsonInputString.getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            int responseCode = conn.getResponseCode();
            InputStream in = (responseCode >= 200 && responseCode <= 299) ? conn.getInputStream() : conn.getErrorStream();
            String responseBody = "No response body";
            if (in != null) {
                try (Scanner scanner = new Scanner(in, StandardCharsets.UTF_8.name())) {
                    responseBody = scanner.useDelimiter("\\A").next();
                }
            }
            
            broadcastLog(context, "Server response: (" + responseCode + ") " + responseBody);

            if (responseCode == HttpURLConnection.HTTP_OK) {
                 JSONObject responseJson = new JSONObject(responseBody);
                 if ("success".equals(responseJson.optString("status"))) {
                    success = true;
                 }
            }

        } catch (Exception e) {
            Log.e(TAG, "Forwarding failed", e);
            broadcastLog(context, "Error forwarding message: " + e.getMessage());
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }

        updateStats(context, success, sender);
    }

    private void updateStats(Context context, boolean success, String sender) {
        SharedPreferences prefs = context.getSharedPreferences("SmsBridgePrefs", Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putInt("total_processed", prefs.getInt("total_processed", 0) + 1);

        String logMessage;
        if (success) {
            editor.putInt("successful_bridges", prefs.getInt("successful_bridges", 0) + 1);
            logMessage = "BRIDGED: SUCCESS ✔ | From: " + sender;
        } else {
            editor.putInt("failed_bridges", prefs.getInt("failed_bridges", 0) + 1);
            logMessage = "BRIDGE FAILED: ❌ | From: " + sender;

        }
        editor.apply();
        broadcastLog(context, logMessage);
        // also send an empty message to force UI refresh
        broadcastLog(context, null);
    }

    private void broadcastLog(Context context, String message) {
        Intent intent = new Intent("update-log");
        if (message != null) {
            String timestamp = new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date());
            intent.putExtra("log_message", "[" + timestamp + "] " + message);
        }
        LocalBroadcastManager.getInstance(context).sendBroadcast(intent);
    }
}
