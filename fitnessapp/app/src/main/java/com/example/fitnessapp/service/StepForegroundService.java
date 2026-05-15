package com.example.fitnessapp.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.IBinder;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.app.NotificationCompat;

import com.example.fitnessapp.PermissionHelper;
import com.example.fitnessapp.R;
import com.example.fitnessapp.StepSensorManager;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class StepForegroundService extends Service {
    public static final String ACTION_START = "com.example.fitnessapp.action.START_STEP_FOREGROUND";
    public static final String ACTION_STOP = "com.example.fitnessapp.action.STOP_STEP_FOREGROUND";

    private static final String CHANNEL_ID = "step_foreground_channel";
    private static final int NOTIFICATION_ID = 3001;

    private static final String STEP_RUNTIME_PREF = "step_runtime_state";
    private static final String KEY_SERVICE_SENSOR_STEPS = "service_sensor_steps";
    private static final String KEY_SERVICE_SENSOR_DAY = "service_sensor_day";
    private static final String KEY_SERVICE_UPDATE_TIME = "service_update_time";

    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.CHINA);

    private StepSensorManager stepSensorManager;

    public static void start(Context context) {
        if (context == null) {
            return;
        }
        Intent intent = new Intent(context, StepForegroundService.class);
        intent.setAction(ACTION_START);
        ContextCompat.startForegroundService(context, intent);
    }

    public static void stop(Context context) {
        if (context == null) {
            return;
        }
        Intent intent = new Intent(context, StepForegroundService.class);
        intent.setAction(ACTION_STOP);
        context.stopService(intent);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannelIfNeeded();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent != null ? intent.getAction() : ACTION_START;
        if (ACTION_STOP.equals(action)) {
            stopSelf();
            return START_NOT_STICKY;
        }

        if (!PermissionHelper.hasPermissions(this)) {
            stopSelf();
            return START_NOT_STICKY;
        }

        startForeground(NOTIFICATION_ID, buildNotification("后台计步服务运行中"));
        startStepListenerIfNeeded();
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        if (stepSensorManager != null) {
            stepSensorManager.stopListening();
            stepSensorManager = null;
        }
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void startStepListenerIfNeeded() {
        if (stepSensorManager != null && stepSensorManager.isListening()) {
            return;
        }

        stepSensorManager = new StepSensorManager(getApplicationContext());
        if (!stepSensorManager.isSensorAvailable()) {
            stopSelf();
            return;
        }

        stepSensorManager.startListening(sensorSteps -> {
            saveServiceSensorSnapshot(sensorSteps);
            Notification notification = buildNotification("今日计步持续运行中");
            NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (manager != null) {
                manager.notify(NOTIFICATION_ID, notification);
            }
        });
    }

    private void saveServiceSensorSnapshot(int sensorSteps) {
        String today = dateFormat.format(new Date());
        SharedPreferences sp = getSharedPreferences(STEP_RUNTIME_PREF, MODE_PRIVATE);
        sp.edit()
                .putInt(KEY_SERVICE_SENSOR_STEPS, Math.max(0, sensorSteps))
                .putString(KEY_SERVICE_SENSOR_DAY, today)
                .putLong(KEY_SERVICE_UPDATE_TIME, System.currentTimeMillis())
                .apply();
    }

    private Notification buildNotification(String contentText) {
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("FitnessApp 计步中")
                .setContentText(contentText)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();
    }

    private void createNotificationChannelIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }

        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) {
            return;
        }

        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                "计步后台服务",
                NotificationManager.IMPORTANCE_LOW
        );
        channel.setDescription("用于保持计步服务在后台持续运行");
        manager.createNotificationChannel(channel);
    }
}
