# Building Miqāt mobile with EAS

This is the step-by-step guide for turning the Expo app in `mobile/` into
installable iOS and Android binaries with [EAS Build](https://docs.expo.dev/build/introduction/).

Everything here is run by **you** (the project owner), from the `mobile/` folder,
because every step past the local checks needs **your own** Expo, Apple, and
Google accounts. An agent set up the configuration (`app.json`, `eas.json`,
icons, splash) and verified it builds config-clean locally, but did not and
cannot run anything that touches your credentials.

> No secrets in git. `credentials.json`, `*.p8`, `*.p12`, `*.mobileprovision`,
> `*.keystore`, `*.jks`, `google-services.json`, and `GoogleService-Info.plist`
> are already git-ignored (`mobile/.gitignore`). Keep them that way.

## 0. What is already configured

- `app.json`
  - App name **Miqāt**, slug `miqaat`, scheme `miqaat`.
  - `ios.bundleIdentifier` and `android.package` both
    **`com.developbettersolutions.miqaat`** (matches the desktop electron-builder
    `appId`).
  - `version` `0.1.0`, iOS `buildNumber` `1`, Android `versionCode` `1`.
  - `runtimeVersion` policy `appVersion`.
  - Icon, Android adaptive icon (+ monochrome), and splash wired to the brand
    assets in `mobile/assets/` (see **Brand assets** below).
  - `extra.eas.projectId` is a **placeholder** (`REPLACE_WITH_EAS_PROJECT_ID`) —
    `eas init` fills it in (step 2).
- `eas.json`
  - `cli.version` `>= 27.0.0`, `cli.appVersionSource` `local` (EAS reads the
    `buildNumber` / `versionCode` from `app.json`).
  - Build profiles `development`, `preview`, `production` (details in step 4).

## 1. Install the EAS CLI

The CLI is intentionally **not** a project dependency: `expo-doctor` fails the
build if `eas-cli` is in `package.json` (it can break `expo install --fix`).
Use `npx` (no install, always current) or a global install. `eas.json` pins the
minimum version (`cli.version`), so an older CLI is rejected automatically.

```bash
npx eas-cli@latest --version
```

or, to install it globally:

```bash
npm install -g eas-cli
```

The rest of this guide writes `eas ...`; with the npx approach, run
`npx eas-cli ...` instead.

## 2. Log in and link the project

```bash
cd mobile
eas login
eas init
```

`eas login` uses your Expo (expo.dev) account. `eas init` creates (or links) the
EAS project and writes the real `extra.eas.projectId` into `app.json` — commit
that change. `eas build:configure` is also available if you want EAS to review
the config, but `eas.json` is already present, so `eas init` is enough.

## 3. iOS credentials (Apple Developer)

The same Apple Developer membership that signs the desktop macOS build signs iOS.
The likely team is **`96W2TNAB6W`** (the desktop `appleId` team); confirm it is
the account you log in to below.

- **EAS-managed (recommended).** Let EAS create and store the Distribution
  certificate and provisioning profile:

  ```bash
  eas credentials -p ios
  ```

  or just start a build (step 5) and answer the prompts. Log in with your Apple
  ID when asked. EAS registers the App ID `com.developbettersolutions.miqaat`,
  creates the certificate + profile, and keeps them on Expo's servers.

- **Manual.** Create the App ID, Distribution certificate, and provisioning
  profile in the Apple Developer portal, download the `.p12` + `.mobileprovision`,
  and point a local `credentials.json` at them. Never commit that file.

## 4. Android credentials (Google Play)

- **EAS-managed (recommended).** On the first Android build EAS offers to
  generate and store an upload keystore for you:

  ```bash
  eas credentials -p android
  ```

- **Manual.** Supply your own `.keystore` / `.jks` via `credentials.json`.

`google-services.json` (if you later add Firebase) and all keystores are
git-ignored; keep them local.

## 5. Build

| Profile | Use | iOS output | Android output |
| --- | --- | --- | --- |
| `development` | Dev client for debugging on device/simulator (needs `expo-dev-client`, see note) | dev-client build, simulator allowed | dev-client APK |
| `preview` | Internal testing / sharing a build without the stores | `.ipa`, internal distribution (device) | `.apk` (sideloadable) |
| `production` | Store submission (TestFlight / Play) | `.ipa`, store build, `autoIncrement` | `.aab`, `autoIncrement` |

```bash
# Internal test builds (share a link; no store needed)
eas build -p ios --profile preview
eas build -p android --profile preview

# Production builds (for the stores)
eas build -p ios --profile production
eas build -p android --profile production

# Both platforms at once
eas build --platform all --profile preview
```

Each run uploads the project and builds in the cloud; the CLI prints a link to
the build page where you download the artifact or share it.

> **Development profile note.** The `development` profile sets
> `developmentClient: true`. To actually use it, first add the dev-client
> package: `npx expo install expo-dev-client`. The `preview` and `production`
> profiles do **not** need it.

## 6. Distribute

### iOS

- **TestFlight.** Submit a `production` build:

  ```bash
  eas submit -p ios --profile production --latest
  ```

  You will need App Store Connect access (an app record for
  `com.developbettersolutions.miqaat`) and, the first time, an App Store Connect
  API key or your Apple ID. After processing, add testers in TestFlight.

- **Internal (no TestFlight).** A `preview` build is an ad-hoc `.ipa`; EAS gives
  a shareable install link, but each test device's UDID must be registered first
  (`eas device:create`), then included on the provisioning profile.

### Android

- **Internal distribution.** A `preview` build is a plain `.apk` — download it
  from the build page and sideload it, or share the link.
- **Play Store internal testing.** Submit a `production` `.aab`:

  ```bash
  eas submit -p android --profile production --latest
  ```

  You will need a Google Play Console account and a service-account JSON for
  automated submission (or upload the `.aab` manually the first time).

## 7. Versioning

The mobile app versions **independently** of the desktop app (which uses
`scripts/bump-version.mjs` + a `vX.Y.Z` tag). For mobile:

- Bump `expo.version` in `app.json` for a user-facing version change.
- `cli.appVersionSource` is `local`, so EAS reads `ios.buildNumber` and
  `android.versionCode` from `app.json`. The `production` profile has
  `autoIncrement: true`, so EAS bumps the build number / version code for each
  production build and writes it back. For `preview` builds, bump them by hand if
  you need a fresh number.

## 8. Over-the-air updates (optional, later)

`runtimeVersion` (`appVersion` policy) and the per-profile `channel`s in
`eas.json` are already in place for [EAS Update](https://docs.expo.dev/eas-update/introduction/).
OTA updates are not wired up yet — when you want them, install the package and
publish:

```bash
npx expo install expo-updates
eas update --channel preview
```

## Brand assets

The icons are generated from the shared sunrise brand sources
(`scripts/icon-src/app-icon.svg` + `scripts/icon-src/sunrise-glyph.svg`) by
`scripts/generate-mobile-icons.mjs`, which writes into `mobile/assets/`:

| File | Size | Purpose |
| --- | --- | --- |
| `icon.png` | 1024 | iOS + Android legacy app icon (opaque, full-bleed) |
| `adaptive-icon.png` | 1024 | Android adaptive foreground (gold glyph, safe zone) |
| `adaptive-icon-monochrome.png` | 1024 | Android 13+ themed (monochrome) icon |
| `splash-icon.png` | 1024 | Splash logo on the dark background |

Regenerate them after editing the brand SVGs (run from the **repo root**, which
has `sharp` installed):

```bash
npm run generate:mobile-icons
```

This does **not** touch the kinetic sundial favicon
(`client/public/favicon.svg`) or the desktop/tray icons.

## Local verification (no accounts needed)

These are the only build-related checks that run without your credentials, and
they currently pass:

```bash
cd mobile
npm install
npm run typecheck   # tsc --noEmit
npx expo-doctor     # 18/18 checks
```

Node: the repo's build tooling expects Node >= 22.13. If your default Node is
older, use `nvm use 22` (or newer) before the commands above.
