package com.developbettersolutions.miqaat.notifications

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.developbettersolutions.miqaat.R

/**
 * Creates the prayer-reminder notification channel and posts the athan
 * notification when a prayer time is reached. The athan audio clip is a next
 * step (the channel uses the default sound for now); on iOS the equivalent is
 * the closed-app athan alert.
 */
class PrayerNotifier(context: Context) {

    private val appContext = context.applicationContext

    fun ensureChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Prayer times",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Reminders at each prayer time."
        }
        val manager = appContext.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    /** Posts the athan notification for [prayerName] (e.g. "Dhuhr") at [timeText]. */
    @SuppressLint("MissingPermission") // guarded by canPost() below.
    fun notifyPrayer(prayerName: String, timeText: String, id: Int) {
        if (!canPost()) return
        ensureChannel()
        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("$prayerName · $timeText")
            .setContentText("It is time for $prayerName.")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(appContext).notify(id, notification)
    }

    // Reflects the user's choice across versions: on Android 13+ this tracks the
    // POST_NOTIFICATIONS runtime grant, and on earlier versions it is true unless
    // the user turned notifications off.
    private fun canPost(): Boolean =
        NotificationManagerCompat.from(appContext).areNotificationsEnabled()

    companion object {
        const val CHANNEL_ID = "prayer_times"
    }
}
