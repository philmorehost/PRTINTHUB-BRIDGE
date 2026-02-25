package com.dgv6.smsbridge;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.work.Configuration;
import java.util.concurrent.Executors;

public class SmsBridgeApp extends Application implements Configuration.Provider {

    @NonNull
    @Override
    public Configuration getWorkManagerConfiguration() {
        return new Configuration.Builder()
                .setExecutor(Executors.newSingleThreadExecutor())
                .build();
    }
}
