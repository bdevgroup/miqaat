# Miqāt Android (Kotlin + Jetpack Compose)

The native Android app for Miqāt, per the mobile platform decision (native per
platform): Kotlin/Compose for Google Play, the counterpart to the live iOS App
Store release. It shows today's prayer schedule with a live next-prayer
highlight and countdown, computed from the device location with the same
prayer-time math as the desktop and iOS apps.

This folder is independent of the desktop npm workspaces and of the `mobile/`
Expo scaffold (which is superseded).

## Requirements

- JDK 17 (Temurin, or the JDK bundled with Android Studio).
- Android SDK with platform 35 and build-tools 35.0.0.

Targets: `compileSdk`/`targetSdk` 35, `minSdk` 26 (Android 8.0). minSdk 26 means
`java.time` is available natively (no desugaring) and the launcher icon is a pure
adaptive vector (no PNG density buckets).

## Open and build

Open the `android/` folder in Android Studio and let it sync, or from the CLI:

```bash
cd android
./gradlew :core:test           # prayer-time parity test (pure JVM, no device)
./gradlew :app:assembleDebug   # debug APK
./gradlew :app:installDebug    # install on a running emulator/device
```

Building and releasing to Google Play, including signing, is documented in
[RELEASE.md](RELEASE.md).

## Layout

```
android/
  settings.gradle.kts, build.gradle.kts, gradle/libs.versions.toml   version catalog
  core/                        pure-Kotlin/JVM module (no Android dependency)
    src/main/.../prayer/        adhan port: Astronomical, SolarTime, PrayerTimes,
                                CalculationMethod/Parameters, AdhanCompute (public API)
    src/test/.../PrayerParityTest.kt   golden-fixture parity test vs the desktop
    src/test/resources/parity-fixtures.json   same golden data the iOS app tests against
  app/
    build.gradle.kts           app module (SDKs, Compose, signing, deps on :core)
    src/main/
      AndroidManifest.xml       location + notification permissions, receivers
      java/com/developbettersolutions/miqaat/
        MainActivity.kt         edge-to-edge Compose host; location + permission flow
        model/                  Prayer, PrayerSchedule, PrayerTime
        service/
          PrayerTimeService.kt  AdhanPrayerTimeService backed by :core
          CalculationSettings.kt method/madhab defaults (settings UI is a next step)
          LocationProvider.kt   Location value type + presets
        location/
          LocationRepository.kt FusedLocationProvider-backed device fix
          SavedLocationStore.kt last-location persistence (SharedPreferences)
        notifications/
          PrayerAlarmScheduler.kt  arms AlarmManager for each upcoming prayer
          PrayerAlarmReceiver.kt   posts the athan notification, re-arms the window
          BootReceiver.kt          re-arms alarms after reboot
          PrayerNotifier.kt        notification channel + post
        ui/
          PrayerTimesScreen.kt  prayer list + next-prayer highlight + countdown
          VerseOfDayCard.kt     placeholder card (content client is a next step)
          theme/                brand colours + Material 3 dark scheme
      res/                      adaptive launcher icon, strings, colours, theme
```

## Prayer-time parity

The prayer math in `:core` is a faithful Kotlin port of adhan-js (v4.4.3), the
same library and version the desktop server uses, including the Aladhan
method -> parameter mapping, the Maghrib depression angle (Tehran, Shia), the
Moonsighting Committee season-adjusted twilight, high-latitude night portions
and minute rounding. `./gradlew :core:test` recomputes the shared golden
fixtures (city x method x date x madhab) and asserts the port agrees with the
desktop canonical to the minute, so Android, iOS, desktop and the Expo scaffold
all match. Run it on any change to the prayer math.

The stock `com.batoulapps:adhan2` Kotlin library was not used: it lacks the
Tehran method and the Maghrib angle, so it would disagree with the other
platforms on those methods. The port keeps full parity.

## Real vs placeholder

| Area | Status |
| --- | --- |
| Prayer-time math (`adhan` port, method mapping, parity test) | Real, verified to the minute vs the desktop |
| Prayer schedule UI + next-prayer highlight + countdown | Real |
| Location (FusedLocationProvider + saved-location fallback) | Real |
| Prayer-time notifications (AlarmManager + channel) | Real (compiles; not yet device-tested here) |
| Release signing + Play bundle config | Real (keystore stays git-ignored, supplied by the owner) |
| Launcher icon (sunrise brand, adaptive vector + monochrome) | Real |
| Settings UI (method/madhab/offsets) | Not started (defaults applied: MWL, Shafi) |
| Verse of the day / content | Stub card; call the content APIs with Retrofit/OkHttp |
| Athan audio, custom athan, Qibla, Hijri | Not started |
| i18n (EN/FR/AR/UR) + app-wide RTL | Not started (English only today) |

## Next steps

1. **Content client.** Fetch the Al-Kahf verse of the day from QuranEnc with the
   enforced attribution line (Retrofit/OkHttp), mirroring the desktop
   `@miqaat/content` contract, plus a persistent cache. Replaces the placeholder
   card.
2. **Settings UI** for calculation method, madhab and per-prayer offsets, with
   persistence, feeding both the schedule and the alarms.
3. **Athan audio** (ExoPlayer) and custom/per-prayer athan, matching iOS.
4. **Qibla** (SensorManager + optional AR), **Hijri** date.
5. **i18n** (EN/FR/AR/UR) with app-wide RTL via the Compose layout direction.
6. On-device testing of notifications (exact-alarm permission, reboot re-arm),
   and R8/shrinking with keep rules for the release build.
