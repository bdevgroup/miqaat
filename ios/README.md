# Miqāt iOS (Swift + SwiftUI)

A native iOS skeleton for Miqāt, per the mobile platform decision (native per
platform): Swift/SwiftUI for the App Store. It renders the prayer-times screen and a
verse-of-the-day card against **stub** services, so the structure and the UX are
in place and the real work is clearly marked with `TODO`s.

This folder is independent of the desktop npm workspaces and of the `mobile/`
Expo scaffold.

## Requirements

- Xcode 16+ (built and verified against Xcode 26.5, Swift 6.3, iOS SDK 26.5)
- [XcodeGen](https://github.com/yonaskolb/XcodeGen) (`brew install xcodegen`)

The `.xcodeproj` is **generated**, not committed (standard XcodeGen workflow).

## Generate and run

```bash
cd ios
xcodegen generate       # writes Miqaat.xcodeproj from project.yml
open Miqaat.xcodeproj    # then Run (Cmd+R) on a simulator
```

Build from the command line (no signing needed for the simulator):

```bash
xcodebuild build -project Miqaat.xcodeproj -scheme Miqaat \
  -destination 'platform=iOS Simulator,name=iPhone 17 Pro' \
  CODE_SIGNING_ALLOWED=NO
```

To run on a device, set your Apple Developer team (**96W2TNAB6W**) in Xcode's
Signing & Capabilities, or add `DEVELOPMENT_TEAM` in `project.yml` and
regenerate.

## Layout

```
ios/
  project.yml                 XcodeGen spec (bundle id, version, settings)
  Miqaat/
    MiqaatApp.swift           @main App entry
    ContentView.swift         root screen (prayer times + verse card)
    Theme.swift               brand colours (gold on near-black)
    Models/                   Prayer, PrayerSchedule, PrayerTime
    Services/
      PrayerTimeService.swift  protocol + StubPrayerTimeService (TODO: port adhan)
      LocationProvider.swift   protocol + StubLocationProvider (hardcoded Mecca)
    Features/
      PrayerTimes/            view + view model (live next-prayer + countdown)
      VerseOfDay/             placeholder card (TODO: content client)
    Resources/Assets.xcassets AppIcon (sunrise brand) + AccentColor (gold)
```

## Real vs placeholder

| Area | Status |
| --- | --- |
| App structure, navigation, theme | **Real** |
| Prayer schedule UI + next-prayer highlight + countdown | **Real** (against stub data) |
| App icon (sunrise brand, 1024) | **Real** |
| Prayer-time math | **Stub** — fixed times; port `adhan` + the desktop method mapping |
| Location | **Stub** — hardcoded Mecca; add CoreLocation + picker |
| Verse of the day / content | **Stub** — card only; call the content APIs with URLSession |
| Notifications, Qibla, Hijri, athan audio | Not started |

## Next steps

1. **Prayer math parity.** Port `server/src/prayer-times/adhan-compute.ts` and the
   `adhan` algorithm to Swift; add a parity test against the canonical fixtures so
   iOS, Android, desktop, and the Expo scaffold agree to the minute.
2. **CoreLocation** for device position + a saved-location picker.
3. **Content client** (URLSession) for the Al-Kahf verse with the enforced
   attribution line.
4. **UserNotifications** for prayer and Thursday Al-Kahf reminders.
5. Qibla (CoreMotion), Hijri date, athan audio (AVFoundation), widgets.
