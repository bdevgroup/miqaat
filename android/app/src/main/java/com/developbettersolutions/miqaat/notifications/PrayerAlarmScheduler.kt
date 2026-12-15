package com.developbettersolutions.miqaat.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.developbettersolutions.miqaat.location.SavedLocationStore
import com.developbettersolutions.miqaat.model.Prayer
import com.developbettersolutions.miqaat.prayer.ComputeOptions
import com.developbettersolutions.miqaat.prayer.DateComponents
import com.developbettersolutions.miqaat.prayer.computePrayerTimes
import com.developbettersolutions.miqaat.service.CalculationSettings
import com.developbettersolutions.miqaat.service.Location
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Schedules a reminder at each upcoming prayer time with [AlarmManager]. It
 * covers today and tomorrow (so the next day's Fajr is always armed) and is
 * re-run on app open, after each alarm fires, and after a reboot, so the window
 * keeps rolling forward.
 *
 * Exact alarms are used where the OS allows them (prayer timing is exact by
 * nature); otherwise the scheduler falls back to an inexact alarm. The athan
 * audio clip and per-prayer sound choices are a next step.
 */
class PrayerAlarmScheduler(context: Context) {

    private val appContext = context.applicationContext

    fun schedule(
        location: Location = SavedLocationStore(appContext).load() ?: Location.DEFAULT,
        settings: CalculationSettings = CalculationSettings.DEFAULT,
    ) {
        val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return
        PrayerNotifier(appContext).ensureChannel()

        val zone = ZoneId.of(location.zoneId)
        val now = Instant.now()
        val today = now.atZone(zone).toLocalDate()
        val timeFormat = DateTimeFormatter.ofPattern("HH:mm").withZone(zone)

        for (dayOffset in 0..1) {
            val date = today.plusDays(dayOffset.toLong())
            val result = computePrayerTimes(
                ComputeOptions(
                    lat = location.latitude,
                    lng = location.longitude,
                    date = DateComponents(date.year, date.monthValue, date.dayOfMonth),
                    method = settings.method,
                    madhab = settings.madhab,
                    customFajrAngle = settings.customFajrAngle,
                    customIshaAngle = settings.customIshaAngle,
                    customIshaInterval = settings.customIshaInterval,
                ),
            ) ?: continue

            for ((name, instant) in result.ordered) {
                val prayer = Prayer.from(name)
                if (!prayer.isPrayer) continue
                if (!instant.isAfter(now)) continue

                val requestCode = dayOffset * 10 + prayer.ordinal
                val pending = pendingIntent(
                    requestCode = requestCode,
                    prayerName = prayer.displayName,
                    timeText = timeFormat.format(instant),
                    notificationId = prayer.ordinal,
                )
                setAlarm(alarmManager, instant.toEpochMilli(), pending)
            }
        }
    }

    private fun setAlarm(alarmManager: AlarmManager, triggerAtMillis: Long, pending: PendingIntent) {
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        }
    }

    private fun pendingIntent(
        requestCode: Int,
        prayerName: String,
        timeText: String,
        notificationId: Int,
    ): PendingIntent {
        val intent = Intent(appContext, PrayerAlarmReceiver::class.java).apply {
            action = PrayerAlarmReceiver.ACTION_PRAYER
            putExtra(PrayerAlarmReceiver.EXTRA_NAME, prayerName)
            putExtra(PrayerAlarmReceiver.EXTRA_TIME, timeText)
            putExtra(PrayerAlarmReceiver.EXTRA_ID, notificationId)
        }
        return PendingIntent.getBroadcast(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
