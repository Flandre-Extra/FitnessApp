package com.example.fitnessapp.reminder;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.example.fitnessapp.PermissionHelper;
import com.example.fitnessapp.service.StepForegroundService;

public class BootCompletedReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) {
            return;
        }

        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            PlanReminderManager.rescheduleFromLocalStorage(context);
            if (PermissionHelper.hasPermissions(context)) {
                StepForegroundService.start(context);
            }
        }
    }
}