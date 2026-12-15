package com.developbettersolutions.miqaat.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Re-arms prayer alarms after a reboot, since AlarmManager alarms do not survive one. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            PrayerAlarmScheduler(context).schedule()
        }
    }
}
