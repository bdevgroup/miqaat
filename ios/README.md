# Miqāt iOS (Swift + SwiftUI)

A native iOS app for Miqāt, per the mobile platform decision (native per
platform): Swift/SwiftUI for the App Store. Prayer-time computation is **real**
(ported from the desktop canonical and parity-tested) and location is **real**
(CoreLocation, reverse-geocoded for the city name and time zone); content is
still stubbed, with the remaining work marked by `TODO`s.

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

## Tests

```bash
xcodebuild test -project Miqaat.xcodeproj -scheme Miqaat \
  -destination 'platform=iOS Simulator,name=iPhone 17 Pro' \
  CODE_SIGNING_ALLOWED=NO
```

`MiqaatTests/PrayerParityTests.swift` is a **parity test**: it recomputes a
matrix of city x method x date x madhab with the Swift port and asserts every
prayer matches the desktop canonical (adhan-js) to the minute. The golden values
in `MiqaatTests/Fixtures/parity-fixtures.json` are generated from
`server/src/prayer-times/adhan-compute.ts`:

```bash
# from the repo root
TZ=UTC node scripts/gen-ios-parity-fixtures.mjs > ios/MiqaatTests/Fixtures/parity-fixtures.json
```

Regenerate them if the desktop mapping changes, then re-run the test.

## Layout

```
ios/
  project.yml                 XcodeGen spec (bundle id, version, Adhan package, test target)
  Miqaat/
    MiqaatApp.swift           @main App entry
    ContentView.swift         root screen (prayer times + verse card)
    Theme.swift               brand colours (gold on near-black)
    Models/                   Prayer, PrayerSchedule, PrayerTime, CalculationSettings
    Services/
      AdhanMapping.swift       Aladhan method -> Adhan params (port of the canonical)
      PrayerTimeService.swift  protocol + AdhanPrayerTimeService (Adhan Swift)
      LocationProvider.swift   Location value + fallback provider (Mecca)
      LocationManager.swift    CoreLocation-backed live position (reverse-geocoded)
    Features/
      PrayerTimes/            view + view model (live next-prayer + countdown)
      VerseOfDay/             placeholder card (TODO: content client)
    Resources/Assets.xcassets AppIcon (sunrise brand) + AccentColor (gold)
  MiqaatTests/
    PrayerParityTests.swift   parity vs the desktop canonical
    Fixtures/parity-fixtures.json  golden values generated from the desktop
```

Prayer-time math uses the [Adhan Swift](https://github.com/batoulapps/adhan-swift)
package (pinned in `project.yml`) — the sibling of the desktop's adhan-js, by the
same authors. `AdhanMapping` is a one-to-one port of the desktop's Aladhan
method mapping, so results match.

## Real vs placeholder

| Area | Status |
| --- | --- |
| App structure, navigation, theme | **Real** |
| Prayer schedule UI + next-prayer highlight + countdown | **Real** |
| **Prayer-time math** | **Real** — Adhan Swift + the ported method mapping, parity-tested vs the desktop to the minute |
| App icon (sunrise brand, 1024) | **Real** |
| Location | **Real** — CoreLocation fix, reverse-geocoded for name + time zone; Mecca fallback before the first fix / when denied. TODO: saved-location picker |
| Verse of the day / content | **Stub** — card only; call the content APIs with URLSession |
| Notifications, Qibla, Hijri, athan audio | Not started |

## Next steps

1. **Saved-location picker** so the user can pin a city instead of using the
   live CoreLocation fix (the service already takes any `Location`).
2. **Content client** (URLSession) for the Al-Kahf verse with the enforced
   attribution line.
3. **UserNotifications** for prayer and Thursday Al-Kahf reminders.
4. **Settings UI** to choose method/madhab (the mapping already supports all
   Aladhan methods and both madhabs).
5. Qibla (CoreMotion), Hijri date, athan audio (AVFoundation), widgets.
6. Mirror this port and parity test on Android (Kotlin) so both native apps and
   the desktop agree.
