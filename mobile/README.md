# Miqāt mobile (Expo + React Native)

A first scaffold of the Miqāt mobile app: a clean, self-contained Expo app that
reuses the desktop project's shared, platform-agnostic logic. It lives in this
`mobile/` folder and is **independent of the desktop npm workspaces** on purpose
(so the Metro bundler never fights the desktop Vite/Electron toolchains over one
`node_modules`). This is a foundation, not a finished app — see **Real vs
placeholder** and **Next steps**.

## What it is today

- **Expo SDK 54** (React Native 0.81, React 19), TypeScript strict, single-stack
  app (no router yet — one screen).
- A working **Prayer Times screen**:
  - Computes today's Fajr / Sunrise / Dhuhr / Asr / Maghrib / Isha with the
    **`adhan`** library, pinned to the same version the desktop uses (`4.4.3`),
    using the **same Aladhan-method → adhan-parameter mapping** as the desktop
    server (`server/src/prayer-times/adhan-compute.ts`), so results match.
  - A live **next-prayer** banner (highlight + countdown) that mirrors the
    desktop `useNextPrayer` logic, including the "all passed → tomorrow's Fajr"
    rollover.
  - `luxon` for time/date formatting, rendered in the location's civil timezone.
  - **RTL-aware** (Arabic): row direction, text alignment, and writing direction
    flip with the language toggle.
  - Location is **hardcoded** (Mecca by default, London preset included).
    Geolocation comes later.
- A **Verse of the day** card that proves the shared `@miqaat/content` package
  runs unchanged on mobile (see below).

## Run it

```bash
cd mobile
npm install
npx expo start
```

Then press `i` (iOS simulator), `a` (Android emulator), or scan the QR with Expo
Go. First run after `npm install` may ask to install the correct native runtime.

Type-check only (no device needed):

```bash
cd mobile
npm run typecheck   # tsc --noEmit
```

If dependency versions ever drift, let Expo reconcile them:

```bash
npx expo install --fix
npx expo-doctor
```

## Wiring in `@miqaat/content`

The shared package (`../packages/content`, `@miqaat/content`) declares two
injection seams — `HttpClient` and `ContentCache` — and imports nothing
platform-specific. Mobile supplies its own adapters and consumes the package
**unchanged**:

- `src/content/httpClient.ts` — `HttpClient` built on React Native `fetch`
  (rejects on non-2xx / network error / bad JSON, as the contract requires).
- `src/content/cache.ts` — in-memory `ContentCache` (write-through, keeps
  attribution with the value). The persistent `expo-sqlite` version is a next
  step; it satisfies the same interface, so swapping it in is a one-line change.
- `src/content/clients.ts` — calls `createContentClients({ http, cache })`.
- `src/content/useVerseOfDay.ts` + `src/components/VerseOfDay.tsx` — fetch and
  render an Al-Kahf ayah with its enforced `Attributed<T>` source line.

### How the import resolves without building the package

The package ships TypeScript **source** (`packages/content/src`). Rather than
require a build step, the mobile app resolves the bare import `@miqaat/content`
straight to that source, in two matching places:

1. **Metro** (`metro.config.js`): `watchFolders` includes `../packages/content`,
   and `resolver.extraNodeModules['@miqaat/content']` points at
   `../packages/content/src`. Metro transpiles the TS source directly.
2. **TypeScript** (`tsconfig.json`): `paths` maps `@miqaat/content` →
   `../packages/content/src/index.ts` so `tsc` and the editor resolve the same
   way.

**Why not `file:../packages/content`?** A `file:` dependency resolves to the
package's `main`, which is `dist/index.js` — and `dist/` only exists after the
package is built (`npm run build` in `packages/content`). Building it was out of
scope for this scaffold (it would touch files outside `mobile/`). The
source-resolution approach above needs no build and proves the package runs
as-is on React Native. If you later prefer the built artifact, build the package
and swap the two mappings above for a `"@miqaat/content": "file:../packages/content"`
dependency plus `watchFolders` on `packages/content/dist`.

## EAS / build + signing

EAS Build is configured: `eas.json` has `development` / `preview` / `production`
profiles, and `app.json` carries the real bundle identifier
(`com.developbettersolutions.miqaat`, matching the desktop app), versions, icons,
and splash. All credential setup and cloud builds use **your own** Expo, Apple,
and Google accounts, so they are left to you.

**See [`BUILD.md`](./BUILD.md)** for the exact, copy-paste commands: `eas login`
/ `eas init`, iOS (Apple team `96W2TNAB6W`) and Android credentials, the build
and submit commands per profile, and the TestFlight / internal-distribution
paths.

> The `eas-cli` is deliberately **not** a project dependency — `expo-doctor`
> fails when it is (it can break `expo install --fix`). Run it with
> `npx eas-cli@latest`, or install it globally; `eas.json`'s `cli.version` pins
> the minimum version for everyone.

## Real vs placeholder

| Area | Status |
| --- | --- |
| Prayer-time math (`adhan`, method/madhab mapping) | **Real** — mirrors desktop server |
| Next-prayer highlight + countdown | **Real** |
| Time/date formatting (`luxon`, per-timezone) | **Real** |
| RTL (Arabic) layout | **Real** (per-component; no app-wide `I18nManager` restart yet) |
| `@miqaat/content` wire-up (fetch + verse + attribution) | **Real** — package consumed unchanged |
| Location | **Placeholder** — hardcoded Mecca/London, no geolocation |
| Content cache | **Placeholder** — in-memory, not persisted across launches |
| i18n dictionary | **Partial** — small EN/FR/AR subset, not the full desktop dict / Urdu |
| EAS build config (`eas.json`, bundle ids, versions) | **Real** — profiles + ids set; credentials/builds are yours to run (see `BUILD.md`) |
| App icon / adaptive icon / splash assets | **Real** — generated from the sunrise brand (`npm run generate:mobile-icons`) |
| Notifications, Qibla, Hijri, Athan audio, full UI | **Not started** |
| EAS credentials / signing (Apple, Google) | **Placeholder** — your accounts, not committed |

## How it relates to the desktop app

- **Shared now:** `@miqaat/content` (QuranEnc / HadeethEnc / IslamHouse clients),
  consumed through the same injection seams the desktop server uses.
- **Copied-with-intent now:** the `adhan` compute and next-prayer logic are a
  small, dependency-free copy of the desktop canonicals so results match today.
- **Shared later:** that prayer logic and the desktop i18n dictionary should be
  lifted into a shared package (e.g. `@miqaat/core`) and imported by both
  `client/src/lib/*` and this app, replacing the copies here.

## Next steps

1. **Geolocation** — `expo-location` for device position + a location picker and
   persistence (replace the hardcoded preset).
2. **Persistent cache** — `expo-sqlite` `ContentCache` adapter mirroring the
   desktop better-sqlite3 cache, so content survives offline.
3. **Notifications** — `expo-notifications` for prayer reminders and the Thursday
   Al-Kahf reminder, matching desktop behaviour.
4. **Unify shared logic** — extract prayer calc + i18n into a shared package;
   delete the copies in `src/prayer/*` and `src/i18n/dict.ts`.
5. **Full UI** — Qibla compass, Hijri date, Athan audio, settings (method/madhab,
   calculation offsets), and the richer theming the desktop has.
6. **App-wide RTL** — adopt `I18nManager.forceRTL` with the documented reload
   caveat.
7. **Ship it** — run the EAS builds in [`BUILD.md`](./BUILD.md) (preview for
   internal testing, production for TestFlight / Play), and optionally wire up
   EAS Update for OTA.
