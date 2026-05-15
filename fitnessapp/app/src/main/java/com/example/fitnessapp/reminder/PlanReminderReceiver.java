package com.example.fitnessapp.reminder;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.example.fitnessapp.Activity.MainActivity;
import com.example.fitnessapp.ApiService;
import com.example.fitnessapp.RetrofitClient;

import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PlanReminderReceiver extends BroadcastReceiver {
    private static final String TAG = "PlanReminderReceiver";
    private static final long[] VIBRATION_PATTERN = new long[]{0L, 500L, 300L, 500L, 300L, 800L};

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) {
            return;
        }

        boolean repeatAlarm = PlanReminderManager.isRepeatAlarmIntent(intent);

        int planId = intent.getIntExtra("planId", -1);
        String planName = intent.getStringExtra("planName");
        String sportContent = intent.getStringExtra("sportContent");
        String remindTime = intent.getStringExtra("remindTime");
        String repeatCycle = intent.getStringExtra("repeatCycle");
        Integer isFinish = intent.hasExtra("isFinish") ? intent.getIntExtra("isFinish", 0) : null;

        Log.i(TAG, "Reminder fired, planId=" + planId + ", planName=" + planName + ", repeat=" + repeatCycle);
        if (planId > 0) {
            if (repeatAlarm && !PlanReminderManager.hasPlanReminderFired(context, planId)) {
                Log.i(TAG, "Ignore stale repeat reminder, planId=" + planId);
                return;
            }
        }

        createNotificationChannel(context);
        vibrate(context);

        if (planId > 0 && !repeatAlarm) {
            PlanReminderManager.markPlanReminderFired(context, planId);
            markPlanUnfinishedInBackend(context, planId);
        }

        String title = planName != null && !planName.trim().isEmpty() ? planName : "运动计划提醒";
        String text = buildContentText(sportContent, remindTime, repeatCycle);

        Intent openIntent = new Intent(context, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent contentIntent = PendingIntent.getActivity(
                context,
                planId > 0 ? planId : 0,
                openIntent,
                getFlags()
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, PlanReminderManager.CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(contentIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setDefaults(NotificationCompat.DEFAULT_LIGHTS | NotificationCompat.DEFAULT_SOUND)
                .setVibrate(VIBRATION_PATTERN);

        try {
            NotificationManagerCompat.from(context).notify(planId > 0 ? planId : (int) System.currentTimeMillis(), builder.build());
        } catch (SecurityException ignored) {
        }

        if (planId > 0 && (isFinish == null || isFinish == 0)) {
            SportPlanStub planStub = new SportPlanStub(planId, title, sportContent, remindTime, repeatCycle, 0);
            if (repeatAlarm) {
                PlanReminderManager.scheduleRepeatReminder(context, planStub.toSportPlan());
            } else {
                PlanReminderManager.schedulePlanKeepReminderState(context, planStub.toSportPlan());
                PlanReminderManager.scheduleRepeatReminder(context, planStub.toSportPlan());
            }
        }
    }

    private void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }

        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager == null) {
            return;
        }

        NotificationChannel channel = new NotificationChannel(
                PlanReminderManager.CHANNEL_ID,
                "运动计划提醒",
                NotificationManager.IMPORTANCE_HIGH
        );
        channel.enableLights(true);
        channel.setLightColor(Color.GREEN);
        channel.enableVibration(true);
        channel.setVibrationPattern(VIBRATION_PATTERN);
        notificationManager.createNotificationChannel(channel);
    }

    private void vibrate(Context context) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                VibratorManager vibratorManager = (VibratorManager) context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
                if (vibratorManager != null && vibratorManager.getDefaultVibrator() != null) {
                    vibratorManager.getDefaultVibrator().vibrate(VibrationEffect.createWaveform(VIBRATION_PATTERN, -1));
                }
            } else {
                Vibrator vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
                if (vibrator != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vibrator.vibrate(VibrationEffect.createWaveform(VIBRATION_PATTERN, -1));
                    } else {
                        vibrator.vibrate(VIBRATION_PATTERN, -1);
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    private String buildContentText(String sportContent, String remindTime, String repeatCycle) {
        StringBuilder builder = new StringBuilder();
        if (sportContent != null && !sportContent.trim().isEmpty()) {
            builder.append(sportContent.trim());
        } else {
            builder.append("该运动计划到提醒时间了，请开始执行。");
        }

        if (remindTime != null && !remindTime.trim().isEmpty()) {
            builder.append("\n提醒时间：").append(remindTime.trim());
        }
        if (repeatCycle != null && !repeatCycle.trim().isEmpty()) {
            builder.append("\n重复周期：").append(repeatCycle.trim());
        }
        return builder.toString();
    }

    private int getFlags() {
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        return flags;
    }

    private void markPlanUnfinishedInBackend(Context context, int planId) {
        ApiService apiService = RetrofitClient.getApiService(context.getApplicationContext());
        apiService.markPlanFinish(planId, 0).enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (response.body() == null) {
                    return;
                }
                Map<String, Object> result = response.body();
                int code = ((Number) result.getOrDefault("code", 500)).intValue();
                if (code != 200) {
                    Log.w(TAG, "Auto reset plan finish state failed, planId=" + planId
                            + ", msg=" + result.getOrDefault("msg", "未知错误"));
                }
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                Log.w(TAG, "Auto reset plan finish state network failed, planId=" + planId, t);
            }
        });
    }

    private static final class SportPlanStub {
        private final int planId;
        private final String planName;
        private final String sportContent;
        private final String remindTime;
        private final String repeatCycle;
        private final Integer isFinish;

        private SportPlanStub(int planId, String planName, String sportContent, String remindTime, String repeatCycle, Integer isFinish) {
            this.planId = planId;
            this.planName = planName;
            this.sportContent = sportContent;
            this.remindTime = remindTime;
            this.repeatCycle = repeatCycle;
            this.isFinish = isFinish;
        }

        private com.example.fitnessapp.Entity.SportPlan toSportPlan() {
            com.example.fitnessapp.Entity.SportPlan plan = new com.example.fitnessapp.Entity.SportPlan();
            plan.setPlanId(planId);
            plan.setPlanName(planName);
            plan.setSportContent(sportContent);
            plan.setRemindTime(remindTime);
            plan.setRepeatCycle(repeatCycle);
            plan.setIsFinish(isFinish);
            return plan;
        }
    }
}