# Miqāt

> *miqāt* (ميقات) — Arabic: "an appointed time." The word names the boundaries
> between prayers, the seasons of the hajj, the moment a shadow equals its height.

A serene, local-first desktop app for prayer times, Qibla, Hijri calendar, and Athan playback. Works offline. Ships at [miqaaat.com](https://miqaaat.com).

[![release](https://img.shields.io/github/v/release/bdevgroup/miqaat?color=d4a86a&label=release)](https://github.com/bdevgroup/miqaat/releases/latest)
[![downloads](https://img.shields.io/github/downloads/bdevgroup/miqaat/total?color=d4a86a&label=downloads)](https://github.com/bdevgroup/miqaat/releases)
![platform](https://img.shields.io/badge/platform-windows%20%7C%20macos%20%7C%20linux-1f1b16)
[![license](https://img.shields.io/github/license/bdevgroup/miqaat?color=d4a86a)](LICENSE)
[![CI](https://img.shields.io/github/actions/workflow/status/bdevgroup/miqaat/ci.yml?branch=main&label=ci)](https://github.com/bdevgroup/miqaat/actions/workflows/ci.yml)

![Miqāt — desktop prayer-time app, Miqāt theme, with Qibla compass and live radio sidebars](docs/img/hero.png)

<p align="center">
  <a href="https://github.com/bdevgroup/miqaat/raw/main/docs/img/hero.mp4"><b>▶&nbsp; Watch the 60-second product tour</b></a>
  &nbsp;·&nbsp; also on <a href="https://miqaaat.com">miqaaat.com</a><br>
  <sub>Prayer dashboard · live location · Fajr focus · Qibla map · Quran reader</sub>
</p>

## Features

| Feature | Details |
| --- | --- |
| Prayer times | Fajr, Sunrise, Dhuhr, Asr, Maghrib, Isha · 12/24h · live countdown |
| Offline-first | Computed locally with [`adhan`](https://www.npmjs.com/package/adhan), synced with Aladhan when online |
| Location | Geolocation + worldwide city search (Nominatim) · saved locations |
| Athan player | Four reciters (Makkah/Madina/Al-Aqsa/Egypt), Dua after Athan, volume, progress |
| Calculation | All Aladhan methods · Shafi / Maliki / Hanbali / Hanafi madhab |
| Hijri | Umm al-Qura via `Intl` (offline) · converter |
| Qibla | Bearing arrow + MapLibre map with line to Makkah |
| Themes | **Miqāt** (default) · Light · Dark · Paper |
| Notifications | Per-prayer toggles · 0/5/10/15/30 min pre-alerts · auto-launch on login |
| Kinetic identity | Wordmark rotates with the Sundial Mark and becomes the Held Note during Athan playback |
| Desktop | Tray, always-on-top widget (`?mode=widget`), auto-updater, ZIP build |
| i18n | English · Français · العربية (with RTL) |

## Brand system

Three faces, one state machine:

| State | Mark |
| --- | --- |
| Idle | **miqāt** wordmark — the macron over the ā is the horizon |
| Rotation | **Sundial Mark** — a dot on an arc, positioned by current time within today's Fajr→Isha window |
| Athan playing | **Held Note** — animated waveform that decays into stillness |

See [docs/brand.md](docs/brand.md) for the full system, palette, and typography.

## Architecture

![Miqāt desktop architecture — Electron main + in-process NestJS + React renderer](docs/img/architecture.webp)

See [docs/architecture.md](docs/architecture.md) for the data flow, in-process NestJS rationale, and theme system.

## Native apps

Beyond the desktop, Miqāt has native mobile apps — native per platform, not a
cross-platform wrapper:

| Platform | Where | Status |
| --- | --- | --- |
| iOS (Swift · SwiftUI) | [`ios/`](ios/README.md) | **[Live on the App Store](https://apps.apple.com/app/id6843912169).** Prayer times (parity-tested to the desktop, to the minute), Qibla, Hijri, athan audio, notifications, live radio and home-screen widgets — plus an **AR Qibla** that points you to the Kaaba through the camera. |
| Android (Kotlin · Compose) | [`android/`](android/README.md) | Native skeleton: the prayer-times UI, theme and launcher icon are in place against stub services; the `adhan` port, location and content clients are the next steps. |

An earlier Expo / React-Native scaffold lives in [`mobile/`](mobile/README.md); it
proved out the shared `@miqaat/content` package but has been **superseded** by the
native apps above.

### The iOS app

Now shipping on the App Store, built in Swift / SwiftUI:

[![Download on the App Store](https://tools.applemediaservices.com/api/badges/download-on-the-app-store/black/en-us?size=180x60)](https://apps.apple.com/app/id6843912169)

| Home | Qibla | Radio | Settings |
| --- | --- | --- | --- |
| ![Miqat iOS home screen with the time-of-day hero, next-prayer countdown, Hijri date and prayer grid](docs/img/ios/home.png) | ![Miqat iOS Qibla screen with a map and a great-circle line to the Kaaba](docs/img/ios/qibla.png) | ![Miqat iOS live radio screen listing Quran and recitation stations](docs/img/ios/radio.png) | ![Miqat iOS settings with location, calculation method and athan reciter](docs/img/ios/settings.png) |

## Install

Grab the latest from [Releases](https://github.com/bdevgroup/miqaat/releases/latest).

| Platform | Asset |
| --- | --- |
| Windows 10/11 | `Miqaat-X.Y.Z-win.zip` |
| macOS 12+ Apple Silicon (M1/M2/M3/M4) | `Miqaat-X.Y.Z-arm64.dmg` |
| macOS 12+ Intel | `Miqaat-X.Y.Z-x64.dmg` |
| Linux | `Miqaat-X.Y.Z-x64.AppImage` or `Miqaat-X.Y.Z-x64.deb` |

### Windows — first-launch workaround

SmartScreen may show *"Windows protected your PC"* on first launch (same root cause: unsigned binary). Click **More info** → **Run anyway**.

### Linux

- AppImage: `chmod +x Miqaat-*.AppImage` then double-click.
- `.deb`: `sudo apt install ./Miqaat-*.deb`.

## Getting started

```bash
npm install
npm run dev           # NestJS :3001 + Vite :5173 + Electron
npm run fetch:audio   # download Athan MP3s to client/public/audio/
npm test              # offline tests (14)
npm run test:online   # adds 250-case Aladhan parity sweep
npm run package       # ZIP build via electron-builder
```

See [docs/getting-started.md](docs/getting-started.md) for setup, [docs/desktop-builds.md](docs/desktop-builds.md) for packaging, [docs/releasing.md](docs/releasing.md) for the release flow (one-shot bump → tag → matrix build → landing refresh), and [docs/auto-updater.md](docs/auto-updater.md) for in-app update behaviour.

What's coming next is in [ROADMAP.md](ROADMAP.md) — Quran integration, more languages, and cloud sync. The native mobile apps now live in [`ios/`](ios/README.md) and [`android/`](android/README.md) (see [Native apps](#native-apps)).

## Stack

- **Backend**: NestJS 10 · SQLite (`better-sqlite3`, raw SQL) · adhan 4 · axios · luxon
- **Frontend**: React 18 · Vite 6 · TanStack Query 5 · Tailwind CSS 4 · shadcn/ui · MapLibre GL · lucide-react · zustand
- **Desktop**: Electron 34 · electron-builder (ZIP) · electron-updater

## Contributing

Issues, PRs, and translation contributions all welcome. The codebase
intentionally stays small and readable — please match the existing
style (TypeScript strict, Tailwind 4, raw SQL with prepared statements
on the server side).

If you're translating: most user-facing strings live in
[`client/src/i18n/dict.ts`](client/src/i18n/dict.ts). Add your locale
alongside `en`/`fr`/`ar` and open a PR.

## Acknowledgments

- Pair-programmed with [Claude](https://claude.com/claude-code) (Anthropic) throughout design, implementation, and review.
- Prayer-time computation: [`adhan`](https://github.com/batoulapps/adhan)
- Online verification: [Aladhan API](https://aladhan.com)
- Geocoding: [OpenStreetMap Nominatim](https://nominatim.openstreetmap.org)
- IP geolocation: [ipapi.co](https://ipapi.co)
- Map tiles: [OpenStreetMap](https://www.openstreetmap.org/copyright)
- Fonts: Instrument Serif, Inter, JetBrains Mono, Caveat, Amiri (all via [Fontsource](https://fontsource.org))
- Brand + product direction: [Develop Better Solutions](https://develop-better-solutions.com)

## License

[MIT](LICENSE) © [Develop Better Solutions](https://develop-better-solutions.com).
