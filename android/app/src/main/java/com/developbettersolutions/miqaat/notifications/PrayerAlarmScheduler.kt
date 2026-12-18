package com.developbettersolutions.miqaat.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.developbettersolutions.miqaat.data.AppSettings
import com.developbettersolutions.miqaat.data.SettingsStore
import com.developbettersolutions.miqaat.i18n.AppLang
import com.developbettersolutions.miqaat.i18n.Strings
import com.developbettersolutions.miqaat.location.SavedLocationStore
import com.developbettersolutions.miqaat.model.Prayer
import com.developbettersolutions.miqaat.service.AdhanPrayerTimeService
import com.developbettersolutions.miqaat.service.CalculationSettings
import com.developbettersolutions.miqaat.service.Location
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/**
 * Schedules reminders with [AlarmManager], a port of the iOS
 * `NotificationScheduler`: a 5-day rolling window of one-shot exact alarms for
 * every upcoming prayer, plus the Thursday-evening Surah Al-Kahf reminder and
 * the two Friday Jumu'ah reminders. Titles/bodies are localised at scheduling
 * time (so closed-app notifications match the chosen language) and re-armed on
 * app open, after each alarm fires, and after a reboot.
 */
class PrayerAlarmScheduler(context: Context) {

    private val appContext = context.applicationContext
    private val service = AdhanPrayerTimeService()

    fun schedule(
        location: Location? = null,
        settings: CalculationSettings? = null,
    ) {
        val appSettings = runBlocking { SettingsStore(appContext).settings.first() }
        val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return

        // Clear the previous window first (clear-and-rebook, like iOS cancelAll).
        clearWindow(alarmManager)
        if (!appSettings.notificationsEnabled) return

        val loc = location
            ?: appSettings.pinned?.let { Location(it.name, it.lat, it.lng, it.tz) }
            ?: SavedLocationStore(appContext).load()
            ?: Location.DEFAULT
        val calc = settings ?: appSettings.calculation
        val lang = appSettings.effectiveLanguage

        val notifier = PrayerNotifier(appContext)
        notifier.ensureChannel()
        val zone = ZoneId.of(loc.zoneId)
        val now = Instant.now()
        val today = now.atZone(zone).toLocalDate()

        for (offset in 0 until WINDOW_DAYS) {
            val date = today.plusDays(offset.toLong())
            val schedule = service.schedule(date, loc, calc) ?: continue

            for (marker in schedule.times) {
                if (!marker.prayer.isPrayer) continue
                if (!marker.time.isAfter(now)) continue
                val name = Strings.t("prayer.${prayerKey(marker.prayer)}", lang)
                // The reciter for this prayer (its per-prayer override, else the
                // global default) chooses the closed-app alert sound, delivered
                // through a channel whose sound is that reciter's athan clip.
                val reciterId = reciterFor(appSettings, prayerKey(marker.prayer))
                arm(
                    alarmManager,
                    requestCode = offset * 100 + marker.prayer.ordinal,
                    triggerAt = marker.time,
                    title = Strings.t("notif.prayer.title", lang, name),
                    body = Strings.t("notif.prayer.body", lang, name),
                    channelId = notifier.ensureReciterChannel(reciterId),
                )
            }

            // Thursday evening (19:00 local): Surah Al-Kahf reminder.
            if (date.dayOfWeek == DayOfWeek.THURSDAY) {
                val at = date.atTime(19, 0).atZone(zone).toInstant()
                if (at.isAfter(now)) {
                    arm(
                        alarmManager, offset * 100 + CODE_KAHF, at,
                        Strings.t("notif.kahf.title", lang), Strings.t("notif.kahf.body", lang),
                    )
                }
            }

            // Friday: two Jumu'ah reminders, each 1 hour before the prayer.
            if (date.dayOfWeek == DayOfWeek.FRIDAY) {
                val dhuhr = schedule.times.firstOrNull { it.prayer == Prayer.DHUHR }?.time
                val maghrib = schedule.times.firstOrNull { it.prayer == Prayer.MAGHRIB }?.time
                dhuhr?.minus(Duration.ofHours(1))?.takeIf { it.isAfter(now) }?.let {
                    arm(
                        alarmManager, offset * 100 + CODE_JUMUAH_PRE, it,
                        Strings.t("notif.jumuah.pre.title", lang), Strings.t("notif.jumuah.pre.body", lang),
                    )
                }
                maghrib?.minus(Duration.ofHours(1))?.takeIf { it.isAfter(now) }?.let {
                    arm(
                        alarmManager, offset * 100 + CODE_JUMUAH_ACC, it,
                        Strings.t("notif.jumuah.acc.title", lang), Strings.t("notif.jumuah.acc.body", lang),
                    )
                }
            }
        }
    }

    private fun arm(
        alarmManager: AlarmManager,
        requestCode: Int,
        triggerAt: Instant,
        title: String,
        body: String,
        channelId: String = PrayerNotifier.DEFAULT_CHANNEL_ID,
    ) {
        val pending = pendingIntent(requestCode, title, body, channelId)
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt.toEpochMilli(), pending)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt.toEpochMilli(), pending)
        }
    }

    private fun clearWindow(alarmManager: AlarmManager) {
        for (offset in 0..WINDOW_DAYS) {
            for (code in ALL_CODES) {
                val pi = PendingIntent.getBroadcast(
                    appContext,
                    offset * 100 + code,
                    Intent(appContext, PrayerAlarmReceiver::class.java).apply {
                        action = PrayerAlarmReceiver.ACTION_PRAYER
                    },
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
                )
                if (pi != null) {
                    alarmManager.cancel(pi)
                    pi.cancel()
                }
            }
        }
    }

    private fun pendingIntent(
        requestCode: Int,
        title: String,
        body: String,
        channelId: String,
    ): PendingIntent {
        val intent = Intent(appContext, PrayerAlarmReceiver::class.java).apply {
            action = PrayerAlarmReceiver.ACTION_PRAYER
            putExtra(PrayerAlarmReceiver.EXTRA_TITLE, title)
            putExtra(PrayerAlarmReceiver.EXTRA_BODY, body)
            putExtra(PrayerAlarmReceiver.EXTRA_ID, requestCode)
            putExtra(PrayerAlarmReceiver.EXTRA_CHANNEL, channelId)
        }
        return PendingIntent.getBroadcast(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /** The reciter id for a prayer: its per-prayer override, else the global one. */
    private fun reciterFor(settings: AppSettings, prayerKey: String): String =
        settings.perPrayerReciter[prayerKey]?.takeIf { it.isNotEmpty() } ?: settings.reciter

    private fun prayerKey(prayer: Prayer): String = when (prayer) {
        Prayer.FAJR -> "fajr"
        Prayer.SUNRISE -> "sunrise"
        Prayer.DHUHR -> "dhuhr"
        Prayer.ASR -> "asr"
        Prayer.MAGHRIB -> "maghrib"
        Prayer.ISHA -> "isha"
    }

    private companion object {
        const val WINDOW_DAYS = 5
        const val CODE_KAHF = 90
        const val CODE_JUMUAH_PRE = 91
        const val CODE_JUMUAH_ACC = 92
        val ALL_CODES = listOf(0, 1, 2, 3, 4, 5, CODE_KAHF, CODE_JUMUAH_PRE, CODE_JUMUAH_ACC)
    }
}
