# Miqāt Android (Kotlin + Jetpack Compose)

A native Android skeleton for Miqāt, per the mobile platform decision (native per
platform): Kotlin/Compose for Google Play. It renders the prayer-times screen and a
verse-of-the-day card against **stub** services, so the structure and the UX are
in place and the real work is clearly marked with `TODO`s.

This folder is independent of the desktop npm workspaces and of the `mobile/`
Expo scaffold.

## Requirements

- Android Studio (Ladybug or newer) with Android SDK 35
- JDK 17

Targets: `compileSdk`/`targetSdk` 35, `minSdk` 26 (Android 8.0). minSdk 26 means
`java.time` is available natively (no desugaring) and the launcher icon is a pure
adaptive vector (no PNG density buckets).

## Open and build

Open the `android/` folder in Android Studio and let it sync, or from the CLI:

```bash
cd android
./gradlew assembleDebug        # build a debug APK
./gradlew installDebug         # install on a running emulator/device
```

> **Gradle wrapper jar.** `gradle/wrapper/gradle-wrapper.jar` is a binary and is
> not committed by the scaffold. Android Studio adds it automatically on first
> sync. To provision it from the CLI instead, run `gradle wrapper` once (needs a
> local Gradle), which fills in the jar pinned to the version in
> `gradle-wrapper.properties` (Gradle 8.11.1). After that, `./gradlew` works.

> **Not built on the scaffolding machine.** This skeleton was written and
> structurally validated (every XML parses; Kotlin package paths check out) but
> **not compiled** here, because that machine had no JDK or Android SDK. First
> build is expected in Android Studio. The iOS app in `../ios`, by contrast, was
> compiled clean.

## Layout

```
android/
  settings.gradle.kts, build.gradle.kts, gradle/libs.versions.toml   version catalog
  app/
    build.gradle.kts          app module (namespace, SDKs, Compose, deps)
    src/main/
      AndroidManifest.xml
      java/com/developbettersolutions/miqaat/
        MainActivity.kt        edge-to-edge Compose host
        model/                 Prayer, PrayerSchedule, PrayerTime
        service/
          PrayerTimeService.kt  interface + StubPrayerTimeService (TODO: port adhan)
          LocationProvider.kt   interface + StubLocationProvider (hardcoded Mecca)
        ui/
          PrayerTimesScreen.kt  prayer list + next-prayer highlight + countdown
          VerseOfDayCard.kt     placeholder card (TODO: content client)
          theme/                brand colours + Material 3 dark scheme
      res/
        drawable/ic_launcher_foreground.xml   sunrise brand glyph (vector)
        drawable/ic_launcher_monochrome.xml   Android 13+ themed icon
        mipmap-anydpi-v26/                     adaptive launcher icons
        values/                                strings, colours, theme
```

## Real vs placeholder

| Area | Status |
| --- | --- |
| App structure, Compose host, theme | **Real** |
| Prayer schedule UI + next-prayer highlight + countdown | **Real** (against stub data) |
| Launcher icon (sunrise brand, adaptive vector + monochrome) | **Real** |
| Prayer-time math | **Stub** — fixed times; port `adhan` + the desktop method mapping |
| Location | **Stub** — hardcoded Mecca; add FusedLocationProvider + picker |
| Verse of the day / content | **Stub** — card only; call the content APIs with Retrofit/OkHttp |
| Notifications, Qibla, Hijri, athan audio | Not started |

## Next steps

1. **Prayer math parity.** Port `server/src/prayer-times/adhan-compute.ts` and the
   `adhan` algorithm to Kotlin; add a parity test against the canonical fixtures
   so Android, iOS, desktop, and the Expo scaffold agree to the minute.
2. **FusedLocationProvider** for device position + a saved-location picker.
3. **Content client** (Retrofit/OkHttp) for the Al-Kahf verse with the enforced
   attribution line.
4. **Notifications** (AlarmManager + notification channels) for prayer and
   Thursday Al-Kahf reminders.
5. Qibla (SensorManager), Hijri date, athan audio (ExoPlayer), app widgets.
