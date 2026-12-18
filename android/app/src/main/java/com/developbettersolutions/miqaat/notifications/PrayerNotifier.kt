package com.developbettersolutions.miqaat.notifications

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.developbettersolutions.miqaat.R
import com.developbettersolutions.miqaat.audio.ReciterCatalog

/**
 * Creates the prayer-reminder notification channels and posts reminders (prayer
 * times, the Thursday Al-Kahf reminder, the Friday Jumu'ah reminders).
 *
 * A notification channel's sound is fixed when the channel is created, so the
 * per-reciter athan sound for closed-app prayer alerts is delivered through a
 * channel per bundled reciter (`prayer_times_<id>`) whose sound is that
 * reciter's trimmed `res/raw` clip. When a clip is absent (the audio assets ship
 * absent) or the reciter has none, the default channel's system sound is used.
 */
class PrayerNotifier(context: Context) {

    private val appContext = context.applicationContext

    /** Ensure the default (system-sound) reminder channel exists. */
    fun ensureChannel() {
        channel(DEFAULT_CHANNEL_ID, "Prayer times", soundUri = null)
    }

    /**
     * Ensure a channel whose sound is the given bundled reciter's athan clip, and
     * return its id. Falls back to the default channel when [reciterId] is none /
     * custom / unknown or its `res/raw` clip is absent.
     */
    fun ensureReciterChannel(reciterId: String): String {
        val resName = ReciterCatalog.notificationSoundResName(reciterId) ?: return defaultChannel()
        val resId = ReciterCatalog.rawResId(appContext, resName)
        if (resId == 0) return defaultChannel()
        val channelId = "${DEFAULT_CHANNEL_ID}_$reciterId"
        val soundUri = Uri.parse("android.resource://${appContext.packageName}/$resId")
        channel(channelId, "Prayer times (${ReciterCatalog.name(reciterId)})", soundUri)
        return channelId
    }

    private fun defaultChannel(): String {
        ensureChannel()
        return DEFAULT_CHANNEL_ID
    }

    private fun channel(id: String, name: String, soundUri: Uri?) {
        val channel = NotificationChannel(id, name, NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Reminders at each prayer time."
            if (soundUri != null) {
                val attrs = AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                    .build()
                setSound(soundUri, attrs)
            }
        }
        appContext.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** Posts a reminder with the given [title]/[body] on [channelId] under [id]. */
    @SuppressLint("MissingPermission") // guarded by canPost() below.
    fun notify(title: String, body: String, id: Int, channelId: String = DEFAULT_CHANNEL_ID) {
        if (!canPost()) return
        val notification = NotificationCompat.Builder(appContext, channelId)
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
        const val DEFAULT_CHANNEL_ID = "prayer_times"
        /** Kept for callers referencing the old constant name. */
        const val CHANNEL_ID = DEFAULT_CHANNEL_ID
    }
}
