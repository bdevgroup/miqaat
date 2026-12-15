package com.developbettersolutions.miqaat.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Fires at a prayer time: posts the athan notification, then re-arms the rolling
 * window so the following prayers (and the next day's) stay scheduled.
 */
class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_PRAYER) return
        val name = intent.getStringExtra(EXTRA_NAME) ?: return
        val time = intent.getStringExtra(EXTRA_TIME).orEmpty()
        val id = intent.getIntExtra(EXTRA_ID, 0)

        PrayerNotifier(context).notifyPrayer(name, time, id)
        PrayerAlarmScheduler(context).schedule()
    }

    companion object {
        const val ACTION_PRAYER = "com.developbettersolutions.miqaat.action.PRAYER"
        const val EXTRA_NAME = "name"
        const val EXTRA_TIME = "time"
        const val EXTRA_ID = "id"
    }
}
