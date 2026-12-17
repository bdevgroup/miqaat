package com.developbettersolutions.miqaat.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.developbettersolutions.miqaat.i18n.AppLang
import com.developbettersolutions.miqaat.service.CalculationSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** A pinned city (absent = follow the device GPS). */
data class PinnedLocation(val name: String, val lat: Double, val lng: Double, val tz: String)

/**
 * All user preferences in one place, resolved from [SettingsStore]. Mirrors the
 * iOS UserDefaults keys so the behaviour matches across platforms.
 */
data class AppSettings(
    val onboardingComplete: Boolean = false,
    /** null = follow the device language. */
    val language: AppLang? = null,
    val method: Int = 3,
    val madhab: Int = 0,
    val customFajrAngle: Double? = null,
    val customIshaAngle: Double? = null,
    val customIshaInterval: Int? = null,
    val reciter: String = "makkah",
    /** prayer key (fajr/dhuhr/asr/maghrib/isha) -> reciter id; only non-empty overrides. */
    val perPrayerReciter: Map<String, String> = emptyMap(),
    val notificationsEnabled: Boolean = true,
    val pinned: PinnedLocation? = null,
) {
    /** The effective language, falling back to the device default. */
    val effectiveLanguage: AppLang get() = language ?: AppLang.deviceDefault()

    /** The calculation inputs for the prayer-time engine. */
    val calculation: CalculationSettings
        get() = CalculationSettings(
            method = method,
            madhab = madhab,
            customFajrAngle = customFajrAngle,
            customIshaAngle = customIshaAngle,
            customIshaInterval = customIshaInterval,
        )
}

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore("miqaat_settings")

/**
 * Typed access to the app's DataStore. Keys match the iOS UserDefaults names so
 * nothing is lost if the two are ever reconciled. All reads are a [Flow]; all
 * writes are suspend functions.
 */
class SettingsStore(context: Context) {
    private val store = context.applicationContext.dataStore

    val settings: Flow<AppSettings> = store.data.map { p -> p.toAppSettings() }

    suspend fun setOnboardingComplete(done: Boolean) =
        edit { it[Keys.onboardingComplete] = done }

    suspend fun setLanguage(lang: AppLang) =
        edit { it[Keys.language] = lang.code }

    suspend fun setMethod(method: Int) =
        edit { it[Keys.method] = method }

    suspend fun setMadhab(madhab: Int) =
        edit { it[Keys.madhab] = madhab }

    suspend fun setCustomAngles(fajr: Double?, isha: Double?, interval: Int?) = edit {
        if (fajr != null) it[Keys.customFajr] = fajr else it.remove(Keys.customFajr)
        if (isha != null) it[Keys.customIsha] = isha else it.remove(Keys.customIsha)
        if (interval != null) it[Keys.customIshaInterval] = interval else it.remove(Keys.customIshaInterval)
    }

    suspend fun setReciter(id: String) =
        edit { it[Keys.reciter] = id }

    /** Set or clear (empty id) a per-prayer reciter override. */
    suspend fun setPerPrayerReciter(prayerKey: String, id: String) = edit { prefs ->
        val key = stringPreferencesKey("reciter_$prayerKey")
        if (id.isEmpty()) prefs.remove(key) else prefs[key] = id
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) =
        edit { it[Keys.notificationsEnabled] = enabled }

    suspend fun setPinned(loc: PinnedLocation) = edit {
        it[Keys.pinnedName] = loc.name
        it[Keys.pinnedLat] = loc.lat
        it[Keys.pinnedLng] = loc.lng
        it[Keys.pinnedTz] = loc.tz
    }

    suspend fun clearPinned() = edit {
        it.remove(Keys.pinnedName); it.remove(Keys.pinnedLat)
        it.remove(Keys.pinnedLng); it.remove(Keys.pinnedTz)
    }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        store.edit(block)
    }

    private fun Preferences.toAppSettings(): AppSettings {
        val perPrayer = PRAYER_KEYS.mapNotNull { k ->
            this[stringPreferencesKey("reciter_$k")]?.takeIf { it.isNotEmpty() }?.let { k to it }
        }.toMap()
        val name = this[Keys.pinnedName]
        val lat = this[Keys.pinnedLat]
        val lng = this[Keys.pinnedLng]
        val tz = this[Keys.pinnedTz]
        val pinned = if (name != null && lat != null && lng != null && tz != null) {
            PinnedLocation(name, lat, lng, tz)
        } else {
            null
        }
        return AppSettings(
            onboardingComplete = this[Keys.onboardingComplete] ?: false,
            language = AppLang.fromCode(this[Keys.language]),
            method = this[Keys.method] ?: 3,
            madhab = this[Keys.madhab] ?: 0,
            customFajrAngle = this[Keys.customFajr],
            customIshaAngle = this[Keys.customIsha],
            customIshaInterval = this[Keys.customIshaInterval],
            reciter = this[Keys.reciter] ?: "makkah",
            perPrayerReciter = perPrayer,
            notificationsEnabled = this[Keys.notificationsEnabled] ?: true,
            pinned = pinned,
        )
    }

    private object Keys {
        val onboardingComplete = booleanPreferencesKey("onboarding_complete")
        val language = stringPreferencesKey("language")
        val method = intPreferencesKey("calc_method")
        val madhab = intPreferencesKey("madhab")
        val customFajr = doublePreferencesKey("custom_fajr_angle")
        val customIsha = doublePreferencesKey("custom_isha_angle")
        val customIshaInterval = intPreferencesKey("custom_isha_interval")
        val reciter = stringPreferencesKey("reciter")
        val notificationsEnabled = booleanPreferencesKey("notifications_enabled")
        val pinnedName = stringPreferencesKey("pinned_name")
        val pinnedLat = doublePreferencesKey("pinned_lat")
        val pinnedLng = doublePreferencesKey("pinned_lng")
        val pinnedTz = stringPreferencesKey("pinned_tz")
    }

    companion object {
        val PRAYER_KEYS = listOf("fajr", "dhuhr", "asr", "maghrib", "isha")
    }
}
