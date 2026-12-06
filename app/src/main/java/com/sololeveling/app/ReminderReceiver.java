package com.sololeveling.app;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.media.RingtoneManager;

public class ReminderReceiver extends BroadcastReceiver {
    private static final String[] PRAYER_KEYS = {"fajr", "dhuhr", "asr", "maghrib", "isha"};
    private static final String[] PRAYER_ID = {"Subuh", "Dzuhur", "Ashar", "Maghrib", "Isya"};
    private static final String[] PRAYER_EN = {"Fajr", "Dhuhr", "Asr", "Maghrib", "Isha"};

    @Override public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        String key = intent.getStringExtra("reminder_key");
        if (key == null) return;
        SharedPreferences prefs = context.getSharedPreferences("HunterData", Context.MODE_PRIVATE);
        boolean id = "id".equals(prefs.getString("language", "id"));
        if ("main_failure".equals(key)) {
            handleMainQuestFailure(context, prefs, id, intent.getStringExtra("due_date"));
            ReminderScheduler.scheduleFailureChecks(context);
            return;
        }
        if (key.startsWith("prayer_failure_")) {
            String prayerKey = key.substring("prayer_failure_".length());
            handlePrayerFailure(context, prefs, id, prayerKey, intent.getStringExtra("due_date"));
            ReminderScheduler.scheduleFailureChecks(context);
            return;
        }
        if ("quest".equals(key)) {
            if (!prefs.getBoolean("quest_reminders_enabled", true)) return;
            show(context, 9001, false,
                "HUNTER SYSTEM  //  QUEST ALERT",
                id ? "Hunter, misi harian menunggumu. Periksa Main Quest dan Daily Side Quest sekarang." : "Hunter, your daily missions are waiting. Check Main Quest and Daily Side Quest now.");
            ReminderScheduler.scheduleDailyQuestReminder(context);
            return;
        }
        for (int i = 0; i < PRAYER_KEYS.length; i++) {
            if (PRAYER_KEYS[i].equals(key)) {
                if (!prefs.getBoolean("prayer_reminders_enabled", true)) return;
                String name = id ? PRAYER_ID[i] : PRAYER_EN[i];
                show(context, 9100 + i, true,
                    "HUNTER SYSTEM  //  PRAYER ALERT",
                    id ? "Waktu salat " + name + " telah tiba. Hentikan aktivitas sejenak dan tunaikan salat." : "It is time for " + name + ". Pause your activity and perform your prayer.");
                ReminderScheduler.schedulePrayerReminders(context);
                return;
            }
        }
    }

    private void handleMainQuestFailure(Context context, SharedPreferences prefs, boolean id, String dueDate) {
        if (!prefs.getBoolean("quest_reminders_enabled", true) || dueDate == null) return;
        // Parse tanggal berdasarkan kalender Hunter (WIT), bukan zona waktu perangkat.
        java.util.TimeZone hunterZone = java.util.TimeZone.getTimeZone("Asia/Jayapura");
        java.util.Calendar c = java.util.Calendar.getInstance(hunterZone, java.util.Locale.US);
        try {
            java.text.SimpleDateFormat parser = new java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US);
            parser.setLenient(false);
            parser.setTimeZone(hunterZone);
            java.util.Date due = parser.parse(dueDate);
            if (due != null) c.setTime(due); else return;
        } catch (java.text.ParseException ignored) { return; }
        int dow = c.get(java.util.Calendar.DAY_OF_WEEK);
        String session;
        int count;
        if (dow == java.util.Calendar.MONDAY || dow == java.util.Calendar.FRIDAY) { session = "PUSH"; count = 4; }
        else if (dow == java.util.Calendar.TUESDAY || dow == java.util.Calendar.SATURDAY) { session = "PULL"; count = 4; }
        else if (dow == java.util.Calendar.WEDNESDAY) { session = "LEGS"; count = 4; }
        else return;
        String sentKey = "npc_main_failure_" + dueDate;
        if (prefs.getBoolean(sentKey, false)) return;
        boolean complete = true;
        for (int i = 0; i < count; i++) {
            if (!prefs.getBoolean("done_" + dueDate + "_" + i + "_" + session, false)) { complete = false; break; }
        }
        if (complete) return;
        if (!prefs.edit().putBoolean(sentKey, true).commit()) return;
        appendHistory(prefs, (id ? "MAIN QUEST GAGAL: " : "MAIN QUEST FAILED: ") + dueDate);
        postFailure(context, 9300, false,
            "HUNTER SYSTEM  //  QUEST FAILED",
            id ? "HAHAHA! Hunter, batas waktu latihan telah berakhir. Sistem mencatat kegagalanmu. Bangkit dan coba lagi besok." : "HAHAHA! Hunter, your training deadline has expired. Your failure has been recorded. Rise and try again tomorrow.",
            "TRAINING", id);
    }

    private void handlePrayerFailure(Context context, SharedPreferences prefs, boolean id, String prayerKey, String dueDate) {
        if (!prefs.getBoolean("prayer_reminders_enabled", true) || dueDate == null) return;
        String completionKey = "prayer_" + prayerKey + "_" + dueDate;
        String sentKey = "npc_prayer_failure_" + prayerKey + "_" + dueDate;
        if (prefs.getBoolean(completionKey, false) || prefs.getBoolean(sentKey, false)) return;
        if (!prefs.edit().putBoolean(sentKey, true).commit()) return;
        String[] keys = {"fajr", "dhuhr", "asr", "maghrib", "isha"};
        String[] idNames = {"Subuh", "Dzuhur", "Ashar", "Maghrib", "Isya"};
        String[] enNames = {"Fajr", "Dhuhr", "Asr", "Maghrib", "Isha"};
        String name = prayerKey;
        for (int i = 0; i < keys.length; i++) if (keys[i].equals(prayerKey)) name = id ? idNames[i] : enNames[i];
        appendHistory(prefs, (id ? "PRAYER QUEST TERLEWAT: " : "PRAYER QUEST MISSED: ") + name + " " + dueDate);
        postFailure(context, 9310 + java.util.Arrays.asList(keys).indexOf(prayerKey), true,
            "HUNTER SYSTEM  //  PRAYER QUEST MISSED",
            id ? "HAHAHA! Tantangan " + name + " belum kamu tandai selesai. Kegagalan dicatat tanpa pengurangan EXP." : "HAHAHA! You have not marked " + name + " as completed. This is recorded without an EXP penalty.",
            "PRAYER", id);
    }

    private void appendHistory(SharedPreferences prefs, String entry) {
        String old = prefs.getString("history", "");
        prefs.edit().putString("history", entry + "\n" + old).commit();
    }

    private void postFailure(Context context, int id, boolean prayer, String title, String message, String destination, boolean indonesia) {
        if (android.os.Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return;
        ReminderScheduler.createChannels(context);
        Intent open = new Intent(context, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        open.putExtra("open_menu", destination);
        open.putExtra("show_npc_failure", true);
        open.putExtra("npc_title", title);
        open.putExtra("npc_message", message);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (android.os.Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent content = PendingIntent.getActivity(context, id, open, flags);
        Notification.Builder builder = android.os.Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(context, ReminderScheduler.failureChannelId(context))
            : new Notification.Builder(context);
        if (android.os.Build.VERSION.SDK_INT < 26) {
            android.net.Uri sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            builder.setSound(sound).setVibrate(new long[]{0, 500, 180, 500, 180, 800});
        }
        String action = indonesia ? (prayer ? "BUKA PRAYER QUEST" : "BUKA TRAINING") : (prayer ? "OPEN PRAYER QUEST" : "OPEN TRAINING");
        Notification.Action button = new Notification.Action.Builder(android.R.drawable.ic_menu_view, action, content).build();
        Notification notification = builder.setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title).setContentText(message).setStyle(new Notification.BigTextStyle().bigText(message))
            .setContentIntent(content).addAction(button).setAutoCancel(true)
            .setCategory(Notification.CATEGORY_ALARM).setPriority(Notification.PRIORITY_MAX).build();
        try {
            NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (manager != null) manager.notify(id, notification);
        } catch (SecurityException ignored) { }
    }

    private void show(Context context, int id, boolean prayer, String title, String message) {
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return;
        ReminderScheduler.createChannels(context);
        Intent open = new Intent(context, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        open.putExtra("open_menu", prayer ? "PRAYER" : "QUEST");
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent content = PendingIntent.getActivity(context, id, open, flags);
        String channel = prayer ? ReminderScheduler.prayerChannelId(context) : ReminderScheduler.questChannelId(context);
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(context, channel)
            : new Notification.Builder(context);
        if (Build.VERSION.SDK_INT < 26) {
            android.net.Uri sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            if (sound == null) sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            builder.setSound(sound).setVibrate(prayer ? new long[]{0, 700, 250, 700} : new long[]{0, 350, 180, 350});
        }
        String actionLabel = "id".equals(context.getSharedPreferences("HunterData", Context.MODE_PRIVATE).getString("language", "id"))
            ? (prayer ? "BUKA PRAYER QUEST" : "BUKA QUEST")
            : (prayer ? "OPEN PRAYER QUEST" : "OPEN QUEST");
        Notification.Action action = new Notification.Action.Builder(
            android.R.drawable.ic_menu_view, actionLabel, content).build();
        Notification notification = builder.setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title).setContentText(message).setStyle(new Notification.BigTextStyle().bigText(message))
            .setContentIntent(content).addAction(action).setAutoCancel(true).setCategory(Notification.CATEGORY_ALARM)
            .setPriority(Notification.PRIORITY_HIGH).build();
        try {
            NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (manager != null) manager.notify(id, notification);
        } catch (SecurityException ignored) { }
    }
}
