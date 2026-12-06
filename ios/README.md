# Miqāt iOS (Swift + SwiftUI)

A native iOS app for Miqāt, per the mobile platform decision (native per
platform): Swift/SwiftUI for the App Store. The home screen mirrors the desktop
in the canonical `.miqat` brand theme: an ambient, time-of-day tinted hero with
the sundial, the prayer grid, the Hijri clock and the Qibla compass. Prayer-time
math, location, the Hijri date, the Qibla direction, notifications, athan audio
and the daily verse are all **real**: the math, location, Hijri and Qibla are
computed on device, and the verse of the day is fetched from QuranEnc and cached.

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

### Athan audio

The bundled athan MP3s are the same openly-licensed recordings the desktop uses,
so they are **gitignored** rather than committed (licenses are tracked in
`Miqaat/Resources/Audio/LICENSES.md`). Populate them once after cloning, before
building, otherwise the app runs with no athan sound:

```bash
# from the repo root
npm run fetch:audio          # downloads into client/public/audio/
ios/scripts/copy-audio.sh    # copies them in + derives the .caf notification clips
```

`copy-audio.sh` also trims each athan to a short (≤30s) `.caf` clip (needs
`ffmpeg`) for the closed-app prayer notifications; without `ffmpeg` it skips
them and those notifications fall back to the default sound.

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
    ContentView.swift         tab shell (Home + Qibla + Live radio) over one shared view model
    BuildInfo.swift           reads the version/build + stamped git SHA & build date (Settings footer)
    Theme.swift               .miqat brand tokens (exact desktop HSL) + HSL/hex Color inits
    Models/                   Prayer (+ SF Symbols), PrayerSchedule, PrayerTime, CalculationSettings,
                              CalculationMethods (selectable methods + madhabs), Reciter (athan catalog),
                              CustomReciter (user-uploaded athans + their store),
                              Content (Ayah + Attribution + QuranEnc catalogue),
                              RadioStation (live-stream catalogue)
    Services/
      AdhanMapping.swift       Aladhan method -> Adhan params (port of the canonical)
      PrayerTimeService.swift  protocol + AdhanPrayerTimeService (Adhan Swift)
      LocationProvider.swift   Location value + fallback provider (Mecca)
      LocationManager.swift    CoreLocation-backed position + compass heading
      Geocoder.swift           forward geocoding + offline city presets (saved-location picker)
      HijriCalendar.swift      offline Umm al-Qura Hijri date (EN + AR months)
      Qibla.swift              bearing + distance to the Kaaba (port of the server)
      NotificationScheduler.swift  pre-scheduled prayer + Al-Kahf/Jumu'ah reminders
      AthanPlayer.swift        AVAudioPlayer athan + dua playback (foreground)
      AthanConverter.swift     decodes a user-uploaded athan to a ≤30s PCM CAF (notification sound)
      QuranEncClient.swift     QuranEnc ayah fetch (URLSession) + offline cache + attribution
      HadeethEncClient.swift   HadeethEnc one-hadith fetch (URLSession) + offline cache + attribution
      RadioPlayer.swift        AVPlayer live-stream player (playback session, background audio)
    Resources/Audio/          bundled athan MP3s + short .caf alert clips (gitignored; see below) + LICENSES.md
    Features/
      Home/                   HomeView (composition), SolarPhase, SunArcView
      PrayerTimes/            view model (shared), NextPrayerHero, PrayerGridView
      Hijri/                  HijriCardView (clock + Gregorian + Hijri)
      Qibla/                  QiblaView (AR-first tab + map fallback), QiblaARView (ARKit scene + heading/lock-in controller),
                              QiblaCardView (compass rose + needle), QiblaMapView (MapKit fallback tab)
      Settings/               SettingsView (location + method/madhab + custom angles)
      VerseOfDay/             daily Al-Kahf ayah card (QuranEnc + attribution)
      Content/                DailyTabsView (Qibla / verse / surah / hadith of the day) + the surah & hadith of-day stores
      Support/                SupportCardView (donate + Zakat/Sadaqa contact, mirrors the desktop SupportDialog)
      Radio/                  RadioView (live-radio tab: Qur'an streams + external Assadissa)
      Onboarding/             OnboardingView (first-launch: language / madhab / location) + its model
    i18n/                     Localization (I18n store + curated strings, EN/FR/AR/UR)
    Shared/                   WidgetShared (App Group snapshot the widget reads)
    Resources/Assets.xcassets AppIcon (sunrise brand) + AccentColor (gold)
  MiqaatWidget/               home-screen widget extension (WidgetKit)
    MiqaatWidgetBundle.swift  the widget + its families (small, medium)
    PrayerWidgetProvider.swift timeline from the App Group snapshot (same Adhan math)
    PrayerWidgetViews.swift   the small + medium views (brand-styled, RTL-aware)
  MiqaatTests/
    PrayerParityTests.swift   parity vs the desktop canonical
    Fixtures/parity-fixtures.json  golden values generated from the desktop
```

The widget extension shares the app's location + calculation settings through
an App Group (`group.com.developbettersolutions.miqaat`): the app publishes a
compact snapshot whenever they change, and the widget computes its own schedule
with the same `AdhanPrayerTimeService`, so the widget always matches the app.

Prayer-time math uses the [Adhan Swift](https://github.com/batoulapps/adhan-swift)
package (pinned in `project.yml`) — the sibling of the desktop's adhan-js, by the
same authors. `AdhanMapping` is a one-to-one port of the desktop's Aladhan
method mapping, so results match.

## Real vs placeholder

| Area | Status |
| --- | --- |
| App structure, theme (`.miqat` brand) | **Real** |
| Ambient hero (time-of-day solar phase + sundial) | **Real** — ported from the desktop `solarPhase` / `NextPrayerBanner` |
| Prayer grid (next / current / passed states, Jumu'ah relabel) | **Real** |
| **Prayer-time math** | **Real** — Adhan Swift + the ported method mapping, parity-tested vs the desktop to the minute |
| Hijri date | **Real** — computed on device (Umm al-Qura), English + Arabic month names |
| Qibla direction | **Real** — bearing + distance ported from the server, with a live compass (CoreLocation heading) |
| AR Qibla | **Real** — the Qibla tab is AR-first: ARKit world tracking aligned to true north (gravity + heading) places a 3D Kaaba marker and a gold light beam in the real-world direction; a HUD arrow + "turn left/right N°" guides you, and facing the Qibla triggers a gold lock-in with a success haptic. Camera used on device only — nothing recorded or transmitted, so App Privacy stays Data Not Collected |
| Qibla map (fallback) | **Real** — a full-screen MapKit view centred on you with the great-circle (geodesic) line to Makkah. Always reachable from the AR view, and the automatic mode when the camera is denied, permission is undetermined, or ARKit/compass heading are unavailable (e.g. the Simulator), so the tab is never dead |
| App icon (sunrise brand, 1024) | **Real** |
| Location | **Real** — CoreLocation fix, reverse-geocoded for name + time zone; Mecca fallback before the first fix / when denied; a saved-location picker to pin a city |
| Notifications | **Real** — per-prayer reminders + Thursday Al-Kahf and Friday Jumu'ah reminders, pre-scheduled so they fire with the app closed (UserNotifications). Prayer alerts play a short athan clip (the selected reciter) as their sound; the reminders keep the default sound. Titles and bodies are localised (EN/FR/AR/UR) |
| Settings | **Real** — pick the location (GPS, searched city, or a preset), calculation method, madhab, custom twilight angles, and a per-prayer athan override (each prayer can follow the default reciter or pick its own — e.g. a distinct Fajr athan, mirroring the desktop `reciter_<prayer>`); persisted |
| Athan audio | **Real** — the adhan (+ the short dua after) plays when a prayer arrives while the app is open; reciter picker, same openly-licensed MP3s as the desktop. For the closed-app case, each athan is also trimmed to a ≤30s CAF (by `copy-audio.sh`) used as the prayer notification's sound |
| Custom athan | **Real** — upload your own recording (any audio file) from Settings → Athan; it joins the reciter picker with a ★, plays in-app, and is auto-converted on device to a ≤30s Linear-PCM CAF (AVFoundation) so it can also sound the closed-app prayer alert. Mirrors the desktop's custom reciters; the original lives in `Documents/custom-athans`, the clip in `Library/Sounds` |
| Verse of the day | **Real** — a daily Al-Kahf ayah fetched from QuranEnc (URLSession), cached offline, shown with the mandatory attribution line |
| Daily tabs (home) | **Real** — a single card with a segmented tab bar (Qibla / verse / surah / hadith of the day), mirroring the desktop `QiblaDailyTabs`; keeps the home column short so the compass stays reachable. The Hijri card was densified to one row for the same reason |
| Surah of the day | **Real** — today's surah (same day-index + pool as the desktop `content.service`) with its first ayah as a teaser, from QuranEnc, cached offline, with attribution |
| Hadith of the day | **Real** — today's hadith (same day-index + pool as the desktop) fetched from HadeethEnc (URLSession) in the chosen language, cached offline, shown with Arabic + translation + grade and the mandatory attribution line |
| Support card | **Real** — a card at the foot of the home screen mirroring the desktop `SupportDialog`: an optional one-time PayPal tip and a Zakat / Sadaqa email contact (opens PayPal / mail; no money moves in the app) |
| Live radio | **Real** — a bottom-nav tab (after Qibla) mirroring the desktop `RadioPlayer`: the same curated qurango.net Qur'an streams played in-app with AVPlayer (plays with the silent switch on and keeps going when backgrounded, via the `audio` background mode), plus the external-only Assadissa (Radio Mohammed VI), which opens in the system browser. Passive listening; never fired at prayer time |
| Onboarding | **Real** — a first-launch flow (language, madhab, location) shown once, gated by an `onboarding_complete` default, so the app opens already set to the user's preference. Every choice writes straight to the live settings (language re-localises the flow in place, RTL included) and stays changeable later in Settings; the location step falls back to Mecca until granted |
| Localisation | **Real** — the whole UI in English, French, Arabic and Urdu, from the desktop's canonical dictionary; a language picker in Settings; full right-to-left layout for Arabic and Urdu. The verse translation follows the chosen language, and the closed-app notification titles and bodies are localised too — resolved at scheduling time and re-booked whenever the language changes |
| Home-screen widgets | **Real** — a WidgetKit extension with a small and a medium widget: the next prayer with a live countdown, and (medium) the day's six times with the next highlighted. Computed on device from the App Group snapshot, localised and laid out for the app's language (RTL included) |
| Version footer | **Real** — the bottom of Settings shows the marketing version, build number, short git SHA and UTC build time, stamped into the built `Info.plist` by a post-build script. The timestamp changes every build, so it's a quick way to confirm a device actually picked up a new build |

## Next steps

1. **More content** — the full Al-Kahf / surah reader and the IslamHouse
   library, reusing the same attribution contract (the surah and hadith of the
   day currently show a teaser; the readers open the full text).
2. Mirror this port and parity test on Android (Kotlin) so both native apps and
   the desktop agree.
