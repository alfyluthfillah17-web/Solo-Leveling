package com.sololeveling.app;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.media.AudioAttributes;
import android.media.RingtoneManager;

import java.util.Calendar;

/** Schedules user-visible reminders that can fire while MainActivity is closed. */
public final class ReminderScheduler {
    static final String ACTION_REMINDER = "com.sololeveling.app.ACTION_HUNTER_REMINDER";
    static String questChannelId(Context context) { return "hunter_quest_" + soundKey(context); }
    static String prayerChannelId(Context context) { return "hunter_prayer_" + soundKey(context); }
    static String failureChannelId(Context context) { return "hunter_failure_" + soundKey(context); }

    private static String soundKey(Context context) {
        String custom = prefs(context).getString("custom_notification_tone_uri", "");
        if (custom != null && !custom.isEmpty()) return "custom_" + Integer.toHexString(custom.hashCode());
        String choice = prefs(context).getString("notification_tone", "alarm");
        if (!"notification".equals(choice) && !"ringtone".equals(choice) && !"silent".equals(choice)) choice = "alarm";
        return choice;
    }

    private static android.net.Uri selectedSound(Context context) {
        String custom = prefs(context).getString("custom_notification_tone_uri", "");
        if (custom != null && !custom.isEmpty()) {
            try { return android.net.Uri.parse(custom); } catch (Exception ignored) { }
        }
        String choice = prefs(context).getString("notification_tone", "alarm");
        if ("silent".equals(choice)) return null;
        int type = "ringtone".equals(choice) ? RingtoneManager.TYPE_RINGTONE
            : ("notification".equals(choice) ? RingtoneManager.TYPE_NOTIFICATION : RingtoneManager.TYPE_ALARM);
        android.net.Uri uri = RingtoneManager.getDefaultUri(type);
        if (uri == null) uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        return uri;
    }
    static final int QUEST_REQUEST = 9001;
    private static final String[] KEYS = {"fajr", "dhuhr", "asr", "maghrib", "isha"};
    private static java.util.TimeZone hunterTimeZone() { return java.util.TimeZone.getDefault(); }

    private static Calendar hunterCalendar() {
        return Calendar.getInstance(hunterTimeZone());
    }
    static final String FAILURE_CHANNEL_ID = "hunter_failure_alerts_v1";

    private ReminderScheduler() { }

    public static void createChannels(Context context) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (manager == null) return;
            android.net.Uri alarmSound = selectedSound(context);
            AudioAttributes audio = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
            boolean id = "id".equals(prefs(context).getString("language", "id"));
            String questId = questChannelId(context);
            String prayerId = prayerChannelId(context);
            String failureId = failureChannelId(context);
            NotificationChannel quest = new NotificationChannel(questId,
                id ? "Peringatan Quest Hunter" : "Hunter Quest Alerts", NotificationManager.IMPORTANCE_HIGH);
            quest.setDescription(id ? "Pengingat Main Quest dan Daily Side Quest." : "Main Quest and Daily Side Quest reminders.");
            quest.enableVibration(true);
            quest.setVibrationPattern(new long[]{0, 350, 180, 350});
            quest.setSound(alarmSound, audio);
            NotificationChannel prayer = new NotificationChannel(prayerId,
                id ? "Pengingat Salat Hunter" : "Hunter Prayer Alerts", NotificationManager.IMPORTANCE_HIGH);
            prayer.setDescription(id ? "Pengingat lima waktu salat." : "Five daily prayer reminders.");
            prayer.enableVibration(true);
            prayer.setVibrationPattern(new long[]{0, 700, 250, 700});
            prayer.setSound(alarmSound, audio);
            manager.createNotificationChannel(quest);
            manager.createNotificationChannel(prayer);
            NotificationChannel failure = new NotificationChannel(failureId,
                id ? "Peringatan Quest Gagal" : "Quest Failure Alerts", NotificationManager.IMPORTANCE_HIGH);
            failure.setDescription(id ? "Peringatan saat batas waktu quest terlewati." : "Alerts when a quest deadline is missed.");
            failure.enableVibration(true);
            failure.setVibrationPattern(new long[]{0, 500, 180, 500, 180, 800});
            failure.setSound(alarmSound, audio);
            manager.createNotificationChannel(failure);
        }
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("HunterData", Context.MODE_PRIVATE);
    }

    public static void scheduleDailyQuestReminder(Context context) {
        SharedPreferences p = prefs(context);
        if (!p.getBoolean("quest_reminders_enabled", true)) {
            cancelDailyQuestReminder(context);
            return;
        }
        int hour = p.getInt("quest_reminder_hour", 18);
        int minute = p.getInt("quest_reminder_minute", 0);
        Calendar when = nextTime(hour, minute);
        schedule(context, QUEST_REQUEST, "quest", when.getTimeInMillis());
    }

    public static void cancelDailyQuestReminder(Context context) {
        cancel(context, QUEST_REQUEST, "quest");
    }

    public static void schedulePrayerReminders(Context context) {
        SharedPreferences p = prefs(context);
        if (!p.getBoolean("prayer_reminders_enabled", true)) {
            cancelPrayerReminders(context);
            return;
        }
        for (int i = 0; i < KEYS.length; i++) {
            String time = p.getString("prayer_" + KEYS[i] + "_time", "");
            if (time == null || !time.matches("\\d{2}:\\d{2}")) continue;
            try {
                int hour = Integer.parseInt(time.substring(0, 2));
                int minute = Integer.parseInt(time.substring(3, 5));
                if (hour > 23 || minute > 59) continue;
                Calendar when = nextTime(hour, minute);
                schedule(context, 9100 + i, KEYS[i], when.getTimeInMillis());
            } catch (NumberFormatException ignored) { }
        }
    }

    public static void cancelPrayerReminders(Context context) {
        for (int i = 0; i < KEYS.length; i++) cancel(context, 9100 + i, KEYS[i]);
    }

    /** Schedules non-punitive failure alerts: training at the end of the day and each prayer 45 minutes after its time. */
    public static void scheduleFailureChecks(Context context) {
        SharedPreferences p = prefs(context);
        if (p.getBoolean("quest_reminders_enabled", true)) {
            Calendar deadline = hunterCalendar();
            deadline.set(Calendar.HOUR_OF_DAY, 23); deadline.set(Calendar.MINUTE, 55);
            deadline.set(Calendar.SECOND, 0); deadline.set(Calendar.MILLISECOND, 0);
            // Find the next scheduled training day (Mon/Tue/Wed/Fri/Sat).
            for (int attempt = 0; attempt < 8; attempt++) {
                int dow = deadline.get(Calendar.DAY_OF_WEEK);
                boolean trainingDay = dow == Calendar.MONDAY || dow == Calendar.TUESDAY || dow == Calendar.WEDNESDAY || dow == Calendar.FRIDAY || dow == Calendar.SATURDAY;
                if (trainingDay && deadline.getTimeInMillis() > System.currentTimeMillis()) break;
                deadline.add(Calendar.DAY_OF_YEAR, 1);
            }
            int targetDow = deadline.get(Calendar.DAY_OF_WEEK);
            boolean validTrainingDay = targetDow == Calendar.MONDAY || targetDow == Calendar.TUESDAY || targetDow == Calendar.WEDNESDAY || targetDow == Calendar.FRIDAY || targetDow == Calendar.SATURDAY;
            if (validTrainingDay) scheduleFailure(context, 9200, "main_failure", deadline.getTimeInMillis(), dateKey(deadline));
            else cancelFailure(context, 9200, "main_failure");
        } else cancelFailure(context, 9200, "main_failure");

        if (p.getBoolean("prayer_reminders_enabled", true)) {
            for (int i = 0; i < KEYS.length; i++) {
                String value = p.getString("prayer_" + KEYS[i] + "_time", "");
                if (value == null || !value.matches("\\d{2}:\\d{2}")) continue;
                try {
                    int h = Integer.parseInt(value.substring(0, 2));
                    int m = Integer.parseInt(value.substring(3, 5));
                    if (h > 23 || m > 59) continue;
                    Calendar due = hunterCalendar();
                    due.set(Calendar.HOUR_OF_DAY, h); due.set(Calendar.MINUTE, m);
                    due.set(Calendar.SECOND, 0); due.set(Calendar.MILLISECOND, 0);
                    due.add(Calendar.MINUTE, 45);
                    if (due.getTimeInMillis() <= System.currentTimeMillis()) due.add(Calendar.DAY_OF_YEAR, 1);
                    scheduleFailure(context, 9210 + i, "prayer_failure_" + KEYS[i], due.getTimeInMillis(), dateKey(due));
                } catch (NumberFormatException ignored) { }
            }
        } else {
            for (int i = 0; i < KEYS.length; i++) cancelFailure(context, 9210 + i, "prayer_failure_" + KEYS[i]);
        }
    }

    private static String dateKey(Calendar c) {
        java.text.SimpleDateFormat format = new java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US);
        format.setTimeZone(hunterTimeZone());
        return format.format(c.getTime());
    }

    private static void scheduleFailure(Context context, int requestCode, String key, long atMillis, String dueDate) {
        AlarmManager alarm = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarm == null) return;
        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.setAction(ACTION_REMINDER);
        intent.putExtra("reminder_key", key);
        intent.putExtra("due_date", dueDate);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pending = PendingIntent.getBroadcast(context, requestCode, intent, flags);
        try {
            setReliableAlarm(alarm, atMillis, pending);
        } catch (SecurityException ignored) { }
    }

    /** Prefer exact wake-up alarms when Android grants the special access; otherwise use an idle-aware fallback. */
    private static void setReliableAlarm(AlarmManager alarm, long atMillis, PendingIntent pending) {
        if (Build.VERSION.SDK_INT >= 23) {
            boolean exactAllowed = Build.VERSION.SDK_INT < 31 || alarm.canScheduleExactAlarms();
            if (exactAllowed) {
                try {
                    alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pending);
                    return;
                } catch (SecurityException ignored) {
                    // Access may have been revoked between the permission check and scheduling.
                }
            }
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pending);
        } else {
            alarm.setExact(AlarmManager.RTC_WAKEUP, atMillis, pending);
        }
    }

    private static void cancelFailure(Context context, int requestCode, String key) {
        AlarmManager alarm = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.setAction(ACTION_REMINDER);
        intent.putExtra("reminder_key", key);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pending = PendingIntent.getBroadcast(context, requestCode, intent, flags);
        if (alarm != null) alarm.cancel(pending);
        pending.cancel();
    }

    static Calendar nextTime(int hour, int minute) {
        Calendar when = hunterCalendar();
        when.set(Calendar.HOUR_OF_DAY, hour);
        when.set(Calendar.MINUTE, minute);
        when.set(Calendar.SECOND, 0);
        when.set(Calendar.MILLISECOND, 0);
        if (when.getTimeInMillis() <= System.currentTimeMillis()) when.add(Calendar.DAY_OF_YEAR, 1);
        return when;
    }

    private static void schedule(Context context, int requestCode, String key, long atMillis) {
        AlarmManager alarm = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarm == null) return;
        PendingIntent pending = pendingIntent(context, requestCode, key);
        try {
            setReliableAlarm(alarm, atMillis, pending);
        } catch (SecurityException ignored) {
            // Inexact alarms are used deliberately; no special exact-alarm permission is required.
        }
    }

    private static void cancel(Context context, int requestCode, String key) {
        AlarmManager alarm = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pending = pendingIntent(context, requestCode, key);
        if (alarm != null) alarm.cancel(pending);
        pending.cancel();
    }

    private static PendingIntent pendingIntent(Context context, int requestCode, String key) {
        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.setAction(ACTION_REMINDER);
        intent.putExtra("reminder_key", key);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(context, requestCode, intent, flags);
    }
}
