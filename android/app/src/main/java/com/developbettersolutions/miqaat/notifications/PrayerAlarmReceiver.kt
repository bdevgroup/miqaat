package com.developbettersolutions.miqaat.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Fires at a reminder's time: posts the (already localised) notification, then
 * re-arms the rolling 5-day window so following reminders stay scheduled.
 */
class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_PRAYER) return
        val title = intent.getStringExtra(EXTRA_TITLE) ?: return
        val body = intent.getStringExtra(EXTRA_BODY).orEmpty()
        val id = intent.getIntExtra(EXTRA_ID, 0)
        val channelId = intent.getStringExtra(EXTRA_CHANNEL) ?: PrayerNotifier.DEFAULT_CHANNEL_ID

        PrayerNotifier(context).notify(title, body, id, channelId)
        PrayerAlarmScheduler(context).schedule()
    }

    companion object {
        const val ACTION_PRAYER = "com.developbettersolutions.miqaat.action.PRAYER"
        const val EXTRA_TITLE = "title"
        const val EXTRA_BODY = "body"
        const val EXTRA_ID = "id"
        const val EXTRA_CHANNEL = "channel"
    }
}
