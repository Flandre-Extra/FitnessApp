package com.example.fitnessapp.reminder;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.text.TextUtils;
import android.util.Log;

import androidx.core.app.NotificationManagerCompat;

import com.example.fitnessapp.Activity.MainActivity;
import com.example.fitnessapp.Entity.SportPlan;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;
import java.util.HashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class PlanReminderManager {
    private static final String TAG = "PlanReminderManager";
    private static final String PREF_NAME = "fitness_plan_reminders";
    private static final String KEY_SNAPSHOTS = "snapshots";
    private static final String KEY_FIRED_PLAN_IDS = "fired_plan_ids";
    private static final String KEY_CYCLE_COMPLETED_UNTIL = "cycle_completed_until";
    private static final String ACTION_PREFIX = "com.example.fitnessapp.action.PLAN_REMINDER_";
    private static final String ACTION_SUFFIX_CYCLE = "_CYCLE";
    private static final String ACTION_SUFFIX_REPEAT = "_REPEAT";
    static final String CHANNEL_ID = "fitness_plan_reminder_channel";
    private static final long REMINDER_REPEAT_INTERVAL_MS = 5_000L;
    private static final Pattern EVERY_N_DAYS_PATTERN = Pattern.compile("^每(\\d+)天$");

    private PlanReminderManager() {
    }

    public static void syncPlans(Context context, List<SportPlan> plans) {
        if (context == null) {
            return;
        }

        Context appContext = context.getApplicationContext();
        Map<Integer, ReminderPlanSnapshot> snapshotMap = new LinkedHashMap<>();
        List<SportPlan> safePlans = plans == null ? new ArrayList<>() : plans;

        for (SportPlan plan : safePlans) {
            if (plan == null || plan.getPlanId() == null || plan.getPlanId() <= 0) {
                continue;
            }

            ReminderPlanSnapshot snapshot = ReminderPlanSnapshot.fromPlan(plan);

            snapshotMap.put(plan.getPlanId(), snapshot);
            scheduleInternal(appContext, snapshot, true);
        }

        saveSnapshots(appContext, new ArrayList<>(snapshotMap.values()));
    }

    public static void schedulePlan(Context context, SportPlan plan) {
        if (context == null || plan == null || plan.getPlanId() == null) {
            return;
        }
        Context appContext = context.getApplicationContext();
        cancelReminderAlarm(appContext, plan.getPlanId(), false);
        cancelReminderAlarm(appContext, plan.getPlanId(), true);
        clearPlanReminderFired(appContext, plan.getPlanId());
        clearPlanCycleCompleted(appContext, plan.getPlanId());
        scheduleInternal(appContext, ReminderPlanSnapshot.fromPlan(plan), true);
    }

    public static void schedulePlanKeepReminderState(Context context, SportPlan plan) {
        if (context == null || plan == null || plan.getPlanId() == null) {
            return;
        }
        Context appContext = context.getApplicationContext();
        scheduleInternal(appContext, ReminderPlanSnapshot.fromPlan(plan), true);
    }

    public static void cancelPlan(Context context, int planId) {
        if (context == null) {
            return;
        }

        Context appContext = context.getApplicationContext();
        cancelReminderAlarm(appContext, planId, false);
        cancelReminderAlarm(appContext, planId, true);

        removeSnapshot(appContext, planId);
    }

    public static void rescheduleFromLocalStorage(Context context) {
        if (context == null) {
            return;
        }

        Context appContext = context.getApplicationContext();
        List<ReminderPlanSnapshot> snapshots = loadSnapshots(appContext);
        for (ReminderPlanSnapshot snapshot : snapshots) {
            if (snapshot == null || snapshot.planId <= 0) {
                continue;
            }
            scheduleInternal(appContext, snapshot, false);
            if (hasPlanReminderFired(appContext, snapshot.planId) && (snapshot.isFinish == null || snapshot.isFinish == 0)) {
                scheduleRepeatReminder(appContext, snapshot);
            }
        }
    }

    public static boolean hasPlanReminderFired(Context context, int planId) {
        if (context == null || planId <= 0) {
            return false;
        }
        return loadFiredPlanIds(context.getApplicationContext()).contains(planId);
    }

    public static void markPlanReminderFired(Context context, int planId) {
        if (context == null || planId <= 0) {
            return;
        }
        Context appContext = context.getApplicationContext();
        clearPlanCycleCompleted(appContext, planId);
        Set<Integer> firedIds = loadFiredPlanIds(appContext);
        if (firedIds.add(planId)) {
            saveFiredPlanIds(appContext, firedIds);
        }
    }

    public static void stopPlanReminder(Context context, int planId) {
        if (context == null || planId <= 0) {
            return;
        }

        Context appContext = context.getApplicationContext();
        clearPlanReminderFired(appContext, planId);
        cancelReminderAlarm(appContext, planId, true);
        dismissCurrentReminder(appContext, planId);
    }

    public static boolean isPlanCycleCompleted(Context context, SportPlan plan) {
        if (context == null || plan == null || plan.getPlanId() == null || plan.getPlanId() <= 0) {
            return false;
        }
        Context appContext = context.getApplicationContext();
        Map<Integer, Long> completedMap = loadCycleCompletedUntil(appContext);
        Long completedUntil = completedMap.get(plan.getPlanId());
        if (completedUntil == null) {
            return false;
        }

        long now = System.currentTimeMillis();
        if (now < completedUntil) {
            return true;
        }

        completedMap.remove(plan.getPlanId());
        saveCycleCompletedUntil(appContext, completedMap);
        return false;
    }

    public static void markPlanCycleCompleted(Context context, SportPlan plan) {
        if (context == null || plan == null || plan.getPlanId() == null || plan.getPlanId() <= 0) {
            return;
        }

        Context appContext = context.getApplicationContext();
        long nextTrigger = calculateNextTriggerMillis(plan.getRemindTime(), plan.getRepeatCycle());
        if (nextTrigger <= System.currentTimeMillis()) {
            nextTrigger = System.currentTimeMillis() + 24L * 60L * 60L * 1000L;
        }

        Map<Integer, Long> completedMap = loadCycleCompletedUntil(appContext);
        completedMap.put(plan.getPlanId(), nextTrigger);
        saveCycleCompletedUntil(appContext, completedMap);

        clearPlanReminderFired(appContext, plan.getPlanId());
        cancelReminderAlarm(appContext, plan.getPlanId(), true);
        dismissCurrentReminder(appContext, plan.getPlanId());
    }

    public static void clearPlanCycleCompleted(Context context, int planId) {
        if (context == null || planId <= 0) {
            return;
        }
        Context appContext = context.getApplicationContext();
        Map<Integer, Long> completedMap = loadCycleCompletedUntil(appContext);
        if (completedMap.remove(planId) != null) {
            saveCycleCompletedUntil(appContext, completedMap);
        }
    }

    public static void clearPlanReminderFired(Context context, int planId) {
        if (context == null || planId <= 0) {
            return;
        }

        Context appContext = context.getApplicationContext();
        Set<Integer> firedIds = loadFiredPlanIds(appContext);
        if (firedIds.remove(planId)) {
            saveFiredPlanIds(appContext, firedIds);
        }
    }

    private static void scheduleInternal(Context context, ReminderPlanSnapshot snapshot, boolean persistSnapshot) {
        if (context == null || snapshot == null || snapshot.planId <= 0) {
            return;
        }
        long triggerAtMillis = calculateNextTriggerMillis(snapshot.remindTime, snapshot.repeatCycle);
        if (triggerAtMillis <= 0L) {
            Log.w(TAG, "Invalid trigger time for planId=" + snapshot.planId);
            return;
        }

        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            Log.w(TAG, "AlarmManager unavailable");
            return;
        }

        PendingIntent operationIntent = buildOperationPendingIntent(
                context,
                snapshot.planId,
                triggerAtMillis,
                snapshot.planName,
                snapshot.sportContent,
                snapshot.remindTime,
                snapshot.repeatCycle,
                snapshot.isFinish
        );

        PendingIntent showIntent = PendingIntent.getActivity(
                context,
                snapshot.planId,
                new Intent(context, MainActivity.class),
                getPendingIntentFlags()
        );

        try {
            scheduleWithFallback(alarmManager, triggerAtMillis, operationIntent, showIntent);
            Log.i(TAG, "Reminder scheduled, planId=" + snapshot.planId
                    + ", triggerAt=" + String.format(Locale.CHINA, "%tF %tT", triggerAtMillis, triggerAtMillis)
                    + ", repeat=" + snapshot.repeatCycle);
        } catch (SecurityException e) {
            // Final guard: never crash UI thread due to alarm permission policy.
            Log.w(TAG, "Schedule reminder denied by system policy for planId=" + snapshot.planId, e);
            return;
        } catch (Exception e) {
            Log.w(TAG, "Schedule reminder failed for planId=" + snapshot.planId, e);
            return;
        }

        if (persistSnapshot) {
            upsertSnapshot(context, snapshot);
        }
    }

    public static void scheduleRepeatReminder(Context context, SportPlan plan) {
        if (context == null || plan == null || plan.getPlanId() == null || plan.getPlanId() <= 0) {
            return;
        }
        scheduleRepeatReminder(context.getApplicationContext(), ReminderPlanSnapshot.fromPlan(plan));
    }

    private static void scheduleRepeatReminder(Context context, ReminderPlanSnapshot snapshot) {
        if (context == null || snapshot == null || snapshot.planId <= 0) {
            return;
        }

        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            Log.w(TAG, "AlarmManager unavailable for repeat reminder");
            return;
        }

        long triggerAtMillis = System.currentTimeMillis() + REMINDER_REPEAT_INTERVAL_MS;
        PendingIntent operationIntent = buildOperationPendingIntent(
                context,
                snapshot.planId,
                triggerAtMillis,
                snapshot.planName,
                snapshot.sportContent,
                snapshot.remindTime,
                snapshot.repeatCycle,
                snapshot.isFinish,
                true
        );

        PendingIntent showIntent = PendingIntent.getActivity(
                context,
                snapshot.planId,
                new Intent(context, MainActivity.class),
                getPendingIntentFlags()
        );

        try {
            scheduleWithFallback(alarmManager, triggerAtMillis, operationIntent, showIntent);
            Log.i(TAG, "Repeat reminder scheduled, planId=" + snapshot.planId);
        } catch (SecurityException e) {
            Log.w(TAG, "Schedule repeat reminder denied by system policy for planId=" + snapshot.planId, e);
        } catch (Exception e) {
            Log.w(TAG, "Schedule repeat reminder failed for planId=" + snapshot.planId, e);
        }
    }

    private static void scheduleWithFallback(AlarmManager alarmManager,
                                             long triggerAtMillis,
                                             PendingIntent operationIntent,
                                             PendingIntent showIntent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operationIntent);
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operationIntent);
            }
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operationIntent);
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            AlarmManager.AlarmClockInfo alarmClockInfo = new AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent);
            alarmManager.setAlarmClock(alarmClockInfo, operationIntent);
            return;
        }

        alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, operationIntent);
    }

    private static PendingIntent buildOperationPendingIntent(Context context,
                                                             int planId,
                                                             long triggerAtMillis,
                                                             String planName,
                                                             String sportContent,
                                                             String remindTime,
                                                             String repeatCycle,
                                                             Integer isFinish) {
        return buildOperationPendingIntent(context, planId, triggerAtMillis, planName, sportContent, remindTime, repeatCycle, isFinish, false);
    }

    private static PendingIntent buildOperationPendingIntent(Context context,
                                                             int planId,
                                                             long triggerAtMillis,
                                                             String planName,
                                                             String sportContent,
                                                             String remindTime,
                                                             String repeatCycle,
                                                             Integer isFinish,
                                                             boolean repeatAlarm) {
        Intent intent = new Intent(context, PlanReminderReceiver.class);
        intent.setAction(ACTION_PREFIX + planId + (repeatAlarm ? ACTION_SUFFIX_REPEAT : ACTION_SUFFIX_CYCLE));
        intent.putExtra("planId", planId);
        intent.putExtra("triggerAtMillis", triggerAtMillis);
        if (planName != null) {
            intent.putExtra("planName", planName);
        }
        if (sportContent != null) {
            intent.putExtra("sportContent", sportContent);
        }
        if (remindTime != null) {
            intent.putExtra("remindTime", remindTime);
        }
        if (repeatCycle != null) {
            intent.putExtra("repeatCycle", repeatCycle);
        }
        if (isFinish != null) {
            intent.putExtra("isFinish", isFinish);
        }
        return PendingIntent.getBroadcast(
                context,
                planId,
                intent,
                getPendingIntentFlags()
        );
    }

    private static void cancelReminderAlarm(Context context, int planId, boolean repeatAlarm) {
        if (context == null || planId <= 0) {
            return;
        }

        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pendingIntent = buildOperationPendingIntent(context, planId, 0L, null, null, null, null, null, repeatAlarm);
        if (alarmManager != null && pendingIntent != null) {
            alarmManager.cancel(pendingIntent);
        }
    }

    public static boolean isRepeatAlarmIntent(Intent intent) {
        return intent != null && intent.getAction() != null && intent.getAction().endsWith(ACTION_SUFFIX_REPEAT);
    }

    private static int getPendingIntentFlags() {
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        return flags;
    }

    private static long calculateNextTriggerMillis(String remindTime, String repeatCycle) {
        if (TextUtils.isEmpty(remindTime)) {
            return -1L;
        }

        String[] parts = remindTime.trim().split(":");
        if (parts.length < 2) {
            return -1L;
        }

        int hour;
        int minute;
        try {
            hour = Integer.parseInt(parts[0]);
            minute = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            return -1L;
        }

        Calendar now = Calendar.getInstance();
        Calendar target = Calendar.getInstance();
        target.set(Calendar.SECOND, 0);
        target.set(Calendar.MILLISECOND, 0);
        target.set(Calendar.HOUR_OF_DAY, hour);
        target.set(Calendar.MINUTE, minute);
        long diffMs = target.getTimeInMillis() - now.getTimeInMillis();

        String cycle = repeatCycle == null ? "" : repeatCycle.trim();

        if (TextUtils.isEmpty(cycle) || "每天".equals(cycle)) {
            if (!target.after(now)) {
                target.add(Calendar.DAY_OF_YEAR, 1);
            }
            return target.getTimeInMillis();
        }

        if ("每周".equals(cycle)) {
            return calculateByIntervalDays(now, target, 7);
        }

        if ("每月".equals(cycle)) {
            if (!target.after(now)) {
                target.add(Calendar.MONTH, 1);
            }
            return target.getTimeInMillis();
        }

        Matcher matcher = EVERY_N_DAYS_PATTERN.matcher(cycle);
        if (matcher.matches()) {
            int intervalDays;
            try {
                intervalDays = Integer.parseInt(matcher.group(1));
            } catch (NumberFormatException e) {
                intervalDays = 1;
            }
            intervalDays = Math.max(1, intervalDays);
            return calculateByIntervalDays(now, target, intervalDays);
        }

        Integer desiredDayOfWeek = mapWeekdayToCalendar(cycle);
        if (desiredDayOfWeek == null) {
            if (!target.after(now)) {
                target.add(Calendar.DAY_OF_YEAR, 1);
            }
            return target.getTimeInMillis();
        }

        int currentDayOfWeek = now.get(Calendar.DAY_OF_WEEK);
        int daysUntil = desiredDayOfWeek - currentDayOfWeek;
        if (daysUntil < 0) {
            daysUntil += 7;
        }

        target.add(Calendar.DAY_OF_YEAR, daysUntil);
        if (!target.after(now)) {
            target.add(Calendar.DAY_OF_YEAR, 7);
        }
        return target.getTimeInMillis();
    }

    private static long calculateByIntervalDays(Calendar now, Calendar target, int intervalDays) {
        if (!target.after(now)) {
            target.add(Calendar.DAY_OF_YEAR, intervalDays);
        }
        return target.getTimeInMillis();
    }

    private static Integer mapWeekdayToCalendar(String repeatCycle) {
        switch (repeatCycle) {
            case "每周一":
                return Calendar.MONDAY;
            case "每周二":
                return Calendar.TUESDAY;
            case "每周三":
                return Calendar.WEDNESDAY;
            case "每周四":
                return Calendar.THURSDAY;
            case "每周五":
                return Calendar.FRIDAY;
            case "每周六":
                return Calendar.SATURDAY;
            case "每周日":
                return Calendar.SUNDAY;
            default:
                return null;
        }
    }

    private static void upsertSnapshot(Context context, ReminderPlanSnapshot snapshot) {
        List<ReminderPlanSnapshot> snapshots = loadSnapshots(context);
        boolean replaced = false;
        for (int i = 0; i < snapshots.size(); i++) {
            ReminderPlanSnapshot existing = snapshots.get(i);
            if (existing != null && existing.planId == snapshot.planId) {
                snapshots.set(i, snapshot);
                replaced = true;
                break;
            }
        }

        if (!replaced) {
            snapshots.add(snapshot);
        }
        saveSnapshots(context, snapshots);
    }

    private static void removeSnapshot(Context context, int planId) {
        List<ReminderPlanSnapshot> snapshots = loadSnapshots(context);
        boolean changed = false;
        for (int i = snapshots.size() - 1; i >= 0; i--) {
            ReminderPlanSnapshot snapshot = snapshots.get(i);
            if (snapshot != null && snapshot.planId == planId) {
                snapshots.remove(i);
                changed = true;
            }
        }
        if (changed) {
            saveSnapshots(context, snapshots);
        }
    }

    private static List<ReminderPlanSnapshot> loadSnapshots(Context context) {
        SharedPreferences sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String json = sp.getString(KEY_SNAPSHOTS, "[]");
        Type type = new TypeToken<List<ReminderPlanSnapshot>>() {}.getType();
        List<ReminderPlanSnapshot> snapshots = new Gson().fromJson(json, type);
        return snapshots != null ? snapshots : new ArrayList<>();
    }

    private static void saveSnapshots(Context context, List<ReminderPlanSnapshot> snapshots) {
        SharedPreferences sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        sp.edit().putString(KEY_SNAPSHOTS, new Gson().toJson(snapshots)).apply();
    }

    private static Set<Integer> loadFiredPlanIds(Context context) {
        SharedPreferences sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String json = sp.getString(KEY_FIRED_PLAN_IDS, "[]");
        Type type = new TypeToken<List<Integer>>() {}.getType();
        List<Integer> ids = new Gson().fromJson(json, type);
        return ids == null ? new HashSet<>() : new HashSet<>(ids);
    }

    private static void saveFiredPlanIds(Context context, Set<Integer> firedIds) {
        SharedPreferences sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        sp.edit().putString(KEY_FIRED_PLAN_IDS, new Gson().toJson(new ArrayList<>(firedIds))).apply();
    }

    private static Map<Integer, Long> loadCycleCompletedUntil(Context context) {
        SharedPreferences sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String json = sp.getString(KEY_CYCLE_COMPLETED_UNTIL, "{}");
        Type type = new TypeToken<Map<String, Long>>() {}.getType();
        Map<String, Long> rawMap = new Gson().fromJson(json, type);
        Map<Integer, Long> result = new HashMap<>();
        if (rawMap != null) {
            for (Map.Entry<String, Long> entry : rawMap.entrySet()) {
                try {
                    result.put(Integer.parseInt(entry.getKey()), entry.getValue());
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return result;
    }

    private static void saveCycleCompletedUntil(Context context, Map<Integer, Long> completedMap) {
        Map<String, Long> rawMap = new HashMap<>();
        for (Map.Entry<Integer, Long> entry : completedMap.entrySet()) {
            rawMap.put(String.valueOf(entry.getKey()), entry.getValue());
        }
        SharedPreferences sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        sp.edit().putString(KEY_CYCLE_COMPLETED_UNTIL, new Gson().toJson(rawMap)).apply();
    }

    public static void dismissCurrentReminder(Context context, int planId) {
        if (context == null || planId <= 0) {
            return;
        }
        Context appContext = context.getApplicationContext();
        NotificationManagerCompat.from(appContext).cancel(planId);
        cancelVibration(appContext);
    }

    private static void cancelVibration(Context context) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                VibratorManager vibratorManager = (VibratorManager) context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
                if (vibratorManager != null && vibratorManager.getDefaultVibrator() != null) {
                    vibratorManager.getDefaultVibrator().cancel();
                }
            } else {
                Vibrator vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
                if (vibrator != null) {
                    vibrator.cancel();
                }
            }
        } catch (Exception e) {
            // Ignore device-specific vibration cancel failures.
        }
    }

    public static final class ReminderPlanSnapshot {
        public int planId;
        public String planName;
        public String sportContent;
        public String remindTime;
        public String repeatCycle;
        public Integer isFinish;

        public static ReminderPlanSnapshot fromPlan(SportPlan plan) {
            ReminderPlanSnapshot snapshot = new ReminderPlanSnapshot();
            snapshot.planId = plan.getPlanId() != null ? plan.getPlanId() : -1;
            snapshot.planName = plan.getPlanName();
            snapshot.sportContent = plan.getSportContent();
            snapshot.remindTime = plan.getRemindTime();
            snapshot.repeatCycle = plan.getRepeatCycle();
            snapshot.isFinish = plan.getIsFinish();
            return snapshot;
        }
    }
}