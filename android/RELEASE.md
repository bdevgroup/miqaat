# Miqāt Android: building and releasing to Google Play

This covers building the app and preparing a signed release for the Play Store.
It is the Android counterpart to the live iOS App Store release.

## Toolchain

- JDK 17 (Temurin or the JDK bundled with Android Studio).
- Android SDK with platform 35 and build-tools 35.0.0.
- From the CLI, point the build at your SDK with either `ANDROID_HOME` /
  `ANDROID_SDK_ROOT` or a git-ignored `android/local.properties`:

  ```
  sdk.dir=/Users/you/Library/Android/sdk
  ```

## Build and test

```bash
cd android
./gradlew :core:test        # prayer-time parity test (pure JVM, no device)
./gradlew :app:assembleDebug # debug APK: app/build/outputs/apk/debug/
```

`:core:test` recomputes the shared golden fixtures (the same ones the iOS app
tests against) and asserts the Kotlin adhan port agrees with the desktop to the
minute. Run it on any prayer-math change.

## Signing

Signing material is yours and is never committed. The build picks it up from a
git-ignored `android/keystore.properties` (preferred locally) or from the
`MIQAAT_KEYSTORE`, `MIQAAT_KEYSTORE_PASSWORD`, `MIQAAT_KEY_ALIAS` and
`MIQAAT_KEY_PASSWORD` environment variables (CI). When none is present the
release build is produced unsigned.

1. Create your upload keystore once (keep the `.jks` somewhere safe and backed
   up; losing it means you cannot update the app without Play's key reset):

   ```bash
   keytool -genkeypair -v -keystore miqaat-upload.jks \
     -alias miqaat -keyalg RSA -keysize 2048 -validity 10000
   ```

2. Copy `keystore.properties.example` to `keystore.properties` and fill in the
   store path and passwords.

3. Build the signed artifacts:

   ```bash
   ./gradlew :app:bundleRelease     # AAB for Play: app/build/outputs/bundle/release/
   ./gradlew :app:assembleRelease   # APK, if you need one for sideloading
   ```

## Play Console

1. Create the app in the Play Console under the package id
   `com.developbettersolutions.miqaat`.
2. Enable Play App Signing and upload the AAB from `bundleRelease`. Play holds
   the app signing key; your keystore above is the upload key.
3. Fill in the store listing, content rating, data-safety form (the app uses
   coarse or fine location only to compute local prayer times, kept on device)
   and the privacy policy, then roll out to internal testing first.
4. Bump `versionCode` (and `versionName`) in `app/build.gradle.kts` for each
   upload.

## Notes

- `minSdk` is 26 (Android 8.0), so `java.time` is available with no desugaring.
- R8/shrinking is off for the release build today. Turn it on later with keep
  rules once the dependency set settles.
