package com.developbettersolutions.miqaat.notifications

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.developbettersolutions.miqaat.R

/**
 * Creates the prayer-reminder notification channel and posts reminders (prayer
 * times, the Thursday Al-Kahf reminder, the Friday Jumu'ah reminders). The athan
 * audio clip / per-prayer sound is a next step (the Athan session); the channel
 * uses the default sound until then.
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
        appContext.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** Posts a reminder with the given [title]/[body] under notification [id]. */
    @SuppressLint("MissingPermission") // guarded by canPost() below.
    fun notify(title: String, body: String, id: Int) {
        if (!canPost()) return
        ensureChannel()
        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(appContext).notify(id, notification)
    }

    private fun canPost(): Boolean =
        NotificationManagerCompat.from(appContext).areNotificationsEnabled()

    companion object {
        const val CHANNEL_ID = "prayer_times"
    }
}
