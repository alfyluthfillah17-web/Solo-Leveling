package com.sololeveling.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Restores reminders after device reboot or a manual clock/time-zone change. */
public class ReminderBootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action) || Intent.ACTION_TIME_CHANGED.equals(action) || Intent.ACTION_TIMEZONE_CHANGED.equals(action) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            ReminderScheduler.createChannels(context);
            ReminderScheduler.scheduleDailyQuestReminder(context);
            ReminderScheduler.schedulePrayerReminders(context);
            ReminderScheduler.scheduleFailureChecks(context);
        }
    }
}
