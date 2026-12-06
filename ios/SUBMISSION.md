# App Store submission — Miqāt iOS

A checklist for shipping the app to the App Store. The **codebase** side is
done (see "Already handled" below); everything under "You must do" needs your
Apple Developer account and happens in App Store Connect / Xcode, which can't be
automated from here.

- **Bundle ID:** `com.developbettersolutions.miqaat`
- **Widget bundle ID:** `com.developbettersolutions.miqaat.widget`
- **App Group:** `group.com.developbettersolutions.miqaat`
- **Team:** `96W2TNAB6W` (paid "Youssef Bitar" Developer Team)
- **Version / build:** `1.0.0 (1)` — set in `project.yml`

---

## Already handled in the project

- [x] **App icon** — 1024 brand icon in the asset catalogue (no alpha).
- [x] **Launch screen** — generated (`INFOPLIST_KEY_UILaunchScreen_Generation`).
- [x] **Location usage string** — `NSLocationWhenInUseUsageDescription` set.
- [x] **Privacy manifests** (`PrivacyInfo.xcprivacy`) for the app and the widget:
      declares **Data Not Collected**, no tracking, and the one required-reason
      API in use (UserDefaults — `CA92.1` app data + `1C8F.1` App Group).
- [x] **Export compliance** — `ITSAppUsesNonExemptEncryption = NO` (standard
      HTTPS/TLS only), so no encryption questionnaire on upload.
- [x] **App Transport Security** — every network call is HTTPS (QuranEnc,
      HadeethEnc, the qurango.net radio streams), so **no ATS exceptions** are
      needed.
- [x] **First-release version** — `1.0.0 (1)`.
- [x] **iPhone-only** — `TARGETED_DEVICE_FAMILY = 1` (app + widget), so no iPad
      screenshots or iPad layout pass are needed for 1.0.
- [x] **Archives** with `xcodebuild archive`. Note: the local archive is signed
      with a **development** identity (no distribution account on this machine),
      so `-exportArchive` can't package it as-is — distribution signing /
      re-signing happens at export with a proper App Store profile on the team.

## You must do (App Store Connect / Xcode)

### 1. One-time account setup
- [x] Sign in to [App Store Connect](https://appstoreconnect.apple.com) with the
      team account, accept any pending **Agreements, Tax, and Banking** terms —
      *done; the account's agreements are cleared.*
- [x] Bundle IDs are **already registered** on the account:
      `com.developbettersolutions.miqaat` (`8MBV6VJ28K`) and
      `com.developbettersolutions.miqaat.widget` (`Q4N53TMXU8`), with App Groups.
- [ ] **My Apps → +  → New App**: pick the bundle ID
      `com.developbettersolutions.miqaat`.
- [ ] Set the primary language, the app name (**Miqāt**), and the SKU.

### 2. Signing for distribution
- [ ] In Xcode → Signing & Capabilities, confirm **Automatically manage
      signing** with team `96W2TNAB6W` for both the app and the widget targets.
      (Automatic signing will mint the Distribution profiles on first archive
      upload.) The repo's debug/device builds already use this team.

### 3. Build the archive and upload
- [ ] In Xcode: **Product → Archive** (scheme Miqaat, "Any iOS Device").
- [ ] In the Organizer: **Distribute App → App Store Connect → Upload**.
      (Or export the IPA and use **Transporter**.)
- [ ] Wait for the build to finish **processing** in App Store Connect (a few
      minutes), then attach it to the version.

### 4. Metadata (per the version)
- [ ] **Description**, **keywords**, **promotional text**, **support URL**,
      **marketing URL** (the desktop site works).
- [ ] **Category** — Reference, or Lifestyle. Secondary optional.
- [ ] **Age rating** questionnaire → expect **4+** (no objectionable content).
- [ ] **Screenshots** — required sizes: **6.9"** (iPhone 16 Pro Max /
      1320×2868) and **6.5"** (1242×2688), plus **iPad 13"** if you keep iPad in
      the device family (the target is `1,2` = universal — either add iPad
      screenshots or set `TARGETED_DEVICE_FAMILY` to `1` for iPhone-only).
      Capture Home, Qibla, the daily tabs, Radio, and Settings.
- [ ] **App privacy** — answer the questionnaire as **Data Not Collected**
      (matches the privacy manifest: no analytics/accounts/tracking).

### 5. Submit
- [ ] **Review notes** — see the gotchas below; add a note that location is
      optional and the app works with the Mecca fallback, so no demo account is
      needed.
- [ ] **Submit for Review** (manual or automatic release).

---

## Review gotchas specific to this app

- **Location (5.1.1 / 2.5.4):** location is *optional* — the app falls back to
  Mecca and onboarding lets the user skip it. The usage string explains why
  (local prayer times). Call this out in review notes so the reviewer doesn't
  flag a mandatory permission.
- **External link (Assadissa radio):** one station opens
  `snrtlive.ma` in Safari because it's a WAF/HLS stream AVPlayer can't play
  inline — this is a normal outbound link, not an off-store payment, so it's
  fine. No other external links.
- **No account, no login, no payments** — nothing to review there (the Support
  card opens PayPal / mail in the system apps; no in-app purchase).
- **Religious / Qur'anic content** is permitted; translations are shown with the
  mandatory QuranEnc / HadeethEnc attribution line already in the UI.
- **Athan audio licensing** — the bundled recordings are the same openly-licensed
  files the desktop uses (tracked in `Resources/Audio/LICENSES.md`); keep that
  record in case it's queried.
- **iPad:** the target ships universal (`1,2`). Either provide iPad screenshots
  **and** test the layout on iPad, or drop to iPhone-only before submitting to
  avoid an "iPad screenshots missing" / broken-layout rejection.

## Handy commands

```bash
# Archive for distribution (what Xcode's Organizer does)
cd ios
xcodebuild archive -project Miqaat.xcodeproj -scheme Miqaat \
  -archivePath build/Miqaat.xcarchive -destination 'generic/platform=iOS' \
  -allowProvisioningUpdates DEVELOPMENT_TEAM=96W2TNAB6W

# Export an IPA for Transporter (needs an ExportOptions.plist with
# method: app-store-connect)
xcodebuild -exportArchive -archivePath build/Miqaat.xcarchive \
  -exportPath build/export -exportOptionsPlist ExportOptions.plist
```
