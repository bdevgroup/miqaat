package com.developbettersolutions.miqaat.vm

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.developbettersolutions.miqaat.audio.AthanPlayer
import com.developbettersolutions.miqaat.audio.CustomReciterStore
import com.developbettersolutions.miqaat.audio.ReciterCatalog
import com.developbettersolutions.miqaat.data.AppSettings
import com.developbettersolutions.miqaat.data.PinnedLocation
import com.developbettersolutions.miqaat.data.SettingsStore
import com.developbettersolutions.miqaat.i18n.AppLang
import com.developbettersolutions.miqaat.model.Prayer
import com.developbettersolutions.miqaat.location.LocationRepository
import com.developbettersolutions.miqaat.model.PrayerSchedule
import com.developbettersolutions.miqaat.model.PrayerTime
import com.developbettersolutions.miqaat.notifications.PrayerAlarmScheduler
import com.developbettersolutions.miqaat.prayer.Qibla
import com.developbettersolutions.miqaat.prayer.SolarPhase
import com.developbettersolutions.miqaat.service.AdhanPrayerTimeService
import com.developbettersolutions.miqaat.service.CalculationCatalog
import com.developbettersolutions.miqaat.service.HijriCalendar
import com.developbettersolutions.miqaat.service.Location
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LocationState { RESOLVING, RESOLVED, DENIED }

/**
 * The shared engine behind every tab, a port of the iOS `PrayerTimesViewModel`.
 * Holds the location, settings, the 1-second tick, the computed schedule and the
 * next-prayer countdown (with tomorrow rollover), plus the live compass heading
 * the Qibla tab feeds in. Derivations (phase, qibla, hijri) are pure and exposed
 * as helpers so the UI recomputes them from [state].
 */
class MiqaatViewModel(app: Application) : AndroidViewModel(app) {

    private val settingsStore = SettingsStore(app)
    private val locationRepo = LocationRepository(app)
    private val service = AdhanPrayerTimeService()

    /** Plays the athan (foreground only) when a prayer time arrives, and backs
     *  the Settings preview. Exposed so the UI can reflect its play state. */
    val athanPlayer = AthanPlayer(app)

    /** The user's uploaded athans, shared with the player and Settings. */
    val customReciters = CustomReciterStore.get(app)

    private val _state = MutableStateFlow(MiqaatUiState())
    val state: StateFlow<MiqaatUiState> = _state.asStateFlow()

    private var started = false

    /** The marker we are counting toward; the athan fires when it elapses. */
    private var armed: PrayerTime? = null

    /** Begin the settings/ticker/location collectors. Idempotent. */
    fun start() {
        if (started) return
        started = true

        viewModelScope.launch {
            settingsStore.settings.collect { settings ->
                val previous = _state.value
                _state.update { it.copy(settings = settings) }
                adoptLocationForSettings(settings, previous.settings)
                recompute()
                reschedule()
            }
        }

        viewModelScope.launch {
            while (true) {
                tick()
                delay(1000)
            }
        }
    }

    // --- Location ------------------------------------------------------------

    /** Resolve the location from the current settings (pinned city or device fix). */
    private fun adoptLocationForSettings(settings: AppSettings, previous: AppSettings) {
        val pinned = settings.pinned
        if (pinned != null) {
            setLocation(Location(pinned.name, pinned.lat, pinned.lng, pinned.tz), LocationState.RESOLVED)
            return
        }
        // No pin: keep whatever we have; try a device fix if we have permission.
        if (previous.pinned != null || _state.value.location == Location.DEFAULT) {
            resolveDeviceLocation()
        }
    }

    /** Called by the Activity once the location permission result is known. */
    fun onLocationPermission(granted: Boolean) {
        if (granted) {
            resolveDeviceLocation()
        } else if (_state.value.settings.pinned == null) {
            _state.update { it.copy(locationState = LocationState.DENIED) }
        }
    }

    private fun resolveDeviceLocation() {
        if (_state.value.settings.pinned != null) return
        viewModelScope.launch {
            if (!locationRepo.hasLocationPermission()) {
                _state.update { it.copy(locationState = LocationState.DENIED) }
                return@launch
            }
            val fix = locationRepo.currentDeviceLocation()
            if (fix != null) {
                setLocation(fix, LocationState.RESOLVED)
                recompute()
                reschedule()
            }
        }
    }

    private fun setLocation(loc: Location, locState: LocationState) {
        _state.update { it.copy(location = loc, locationState = locState) }
    }

    // --- Schedule + tick -----------------------------------------------------

    private fun recompute() {
        val s = _state.value
        val zone = ZoneId.of(s.location.zoneId)
        val today = s.now.atZone(zone).toLocalDate()
        val schedule = service.schedule(today, s.location, s.settings.calculation)
        _state.update { it.copy(schedule = schedule) }
        updateNext()
    }

    private fun tick() {
        val now = Instant.now()
        val s = _state.value
        val zone = ZoneId.of(s.location.zoneId)
        // Recompute the day's schedule when the calendar day rolls over.
        val needRecompute = s.schedule == null ||
            now.atZone(zone).toLocalDate() != s.scheduleDay
        _state.update { it.copy(now = now) }
        if (needRecompute) recompute() else updateNext()
    }

    /** Next upcoming marker + countdown, rolling over to tomorrow's Fajr. */
    private fun updateNext() {
        val s = _state.value
        fireAthanIfDue(s.now)
        val schedule = s.schedule
        if (schedule == null) {
            armed = null
            _state.update { it.copy(next = null, countdown = "") }
            return
        }
        var next = schedule.next(s.now)
        if (next == null) {
            // All of today has passed: look to tomorrow's Fajr.
            val zone = ZoneId.of(s.location.zoneId)
            val tomorrow = s.now.atZone(zone).toLocalDate().plusDays(1)
            next = service.schedule(tomorrow, s.location, s.settings.calculation)
                ?.times?.firstOrNull { it.prayer.isPrayer }
        }
        val countdown = next?.let { formatCountdown(it.time.epochSecond - s.now.epochSecond) } ?: ""
        armed = next
        _state.update { it.copy(next = next, countdown = countdown) }
    }

    /**
     * If the armed instant has just elapsed (a real prayer, within the last
     * minute so a long background gap does not trigger a late athan), play it.
     * Foreground-only: the per-second tick that drives this pauses in the
     * background, where the notification scheduler takes over instead.
     */
    private fun fireAthanIfDue(now: Instant) {
        val due = armed ?: return
        if (now.isBefore(due.time)) return
        armed = null
        if (!due.prayer.isPrayer) return
        if (now.epochSecond - due.time.epochSecond >= 60) return
        val reciterId = reciterFor(_state.value.settings, prayerKey(due.prayer))
        if (reciterId == ReciterCatalog.NONE_ID) return
        athanPlayer.play(reciterId)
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

    // --- Heading (fed by the Qibla tab's sensors) ----------------------------

    fun setHeading(degrees: Float?) {
        _state.update { it.copy(heading = degrees) }
    }

    // --- Notifications -------------------------------------------------------

    fun refreshNotificationStatus(granted: Boolean) {
        _state.update { it.copy(notificationsGranted = granted) }
    }

    private fun reschedule() {
        val s = _state.value
        if (!s.settings.notificationsEnabled) return
        PrayerAlarmScheduler(getApplication()).schedule(s.location, s.settings.calculation)
    }

    // --- Mutators (persist to DataStore; collectors react) -------------------

    fun setLanguage(lang: AppLang) = viewModelScope.launch { settingsStore.setLanguage(lang) }
    fun setMethod(id: Int) = viewModelScope.launch {
        settingsStore.setMethod(id)
        // The Custom method (0) maps to adhan's "Other" base with 0 degree twilight
        // angles, so without angles Fajr collapses to sunrise and Isha to sunset.
        // Seed sensible defaults (18 degree Fajr, 17 degree Isha) the first time
        // Custom is chosen, leaving any angles the user already set untouched.
        if (id == CalculationCatalog.CUSTOM_METHOD_ID) {
            val s = _state.value.settings
            if (s.customFajrAngle == null && s.customIshaAngle == null && s.customIshaInterval == null) {
                settingsStore.setCustomAngles(18.0, 17.0, null)
            }
        }
    }
    fun setMadhab(id: Int) = viewModelScope.launch { settingsStore.setMadhab(id) }
    fun setCustomAngles(fajr: Double?, isha: Double?, interval: Int?) =
        viewModelScope.launch { settingsStore.setCustomAngles(fajr, isha, interval) }
    fun setReciter(id: String) = viewModelScope.launch {
        athanPlayer.stop()
        settingsStore.setReciter(id)
    }
    fun setPerPrayerReciter(prayerKey: String, id: String) = viewModelScope.launch {
        athanPlayer.stop()
        settingsStore.setPerPrayerReciter(prayerKey, id)
    }

    /** Toggle a Settings preview of a reciter's athan (athan only, no dua). */
    fun previewReciter(id: String) {
        if (athanPlayer.isPlaying.value) athanPlayer.stop() else athanPlayer.preview(id)
    }

    /**
     * Delete a custom reciter and drop it everywhere it is selected: reset the
     * global reciter to the default and clear any per-prayer override using it.
     */
    fun removeCustomReciter(id: String) = viewModelScope.launch {
        athanPlayer.stop()
        val s = _state.value.settings
        if (s.reciter == id) settingsStore.setReciter(ReciterCatalog.DEFAULT_ID)
        s.perPrayerReciter.filterValues { it == id }.keys.forEach {
            settingsStore.setPerPrayerReciter(it, "")
        }
        customReciters.remove(id)
    }
    fun setNotificationsEnabled(enabled: Boolean) =
        viewModelScope.launch { settingsStore.setNotificationsEnabled(enabled) }
    fun pin(location: Location) = viewModelScope.launch {
        settingsStore.setPinned(PinnedLocation(location.name, location.latitude, location.longitude, location.zoneId))
    }
    fun useCurrentLocation() = viewModelScope.launch {
        settingsStore.clearPinned()
        resolveDeviceLocation()
    }
    fun completeOnboarding() = viewModelScope.launch { settingsStore.setOnboardingComplete(true) }

    override fun onCleared() {
        super.onCleared()
        athanPlayer.stop()
    }

    private fun formatCountdown(seconds: Long): String {
        val total = seconds.coerceAtLeast(0)
        return "%02d:%02d:%02d".format(total / 3600, (total % 3600) / 60, total % 60)
    }
}

/** Immutable UI state shared by every tab. */
data class MiqaatUiState(
    val settings: AppSettings = AppSettings(),
    val location: Location = Location.DEFAULT,
    val locationState: LocationState = LocationState.RESOLVING,
    val schedule: PrayerSchedule? = null,
    val now: Instant = Instant.now(),
    val next: PrayerTime? = null,
    val countdown: String = "",
    val heading: Float? = null,
    val notificationsGranted: Boolean = false,
) {
    val zone: ZoneId get() = ZoneId.of(location.zoneId)
    val scheduleDay get() = schedule?.let { now.atZone(zone).toLocalDate() }

    /** Solar phase for the hero, from today's markers and [now]. */
    val solarPhase: SolarPhase
        get() {
            val t = schedule?.times
            fun at(p: com.developbettersolutions.miqaat.model.Prayer) =
                t?.firstOrNull { it.prayer == p }?.time
            return SolarPhase.current(
                now,
                at(com.developbettersolutions.miqaat.model.Prayer.FAJR),
                at(com.developbettersolutions.miqaat.model.Prayer.SUNRISE),
                at(com.developbettersolutions.miqaat.model.Prayer.DHUHR),
                at(com.developbettersolutions.miqaat.model.Prayer.ASR),
                at(com.developbettersolutions.miqaat.model.Prayer.MAGHRIB),
                at(com.developbettersolutions.miqaat.model.Prayer.ISHA),
            )
        }

    /** Great-circle Qibla direction + distance from the current location. */
    val qibla: Qibla get() = Qibla.from(location.latitude, location.longitude)

    /** Hijri date for the current instant in the location's zone. */
    val hijri: HijriCalendar.HijriDate get() = HijriCalendar.date(now, zone)
}
