# SohBat Android (native)

Native Android client for SohBat, independent from the desktop app.
Kotlin + Jetpack Compose + LiveKit Android SDK (`io.livekit:livekit-android`).

- Default server: `https://sohbat.dpdns.org` (editable in login/settings)
- Voice runs in a microphone foreground service, so leaving the app,
  opening a game, or turning the screen off keeps the call alive as far as
  the system allows. A persistent Persian notification can hang up.
- Weak-network audio: Opus speech profile, 48 kbps ceiling, DTX and RED on,
  echo cancellation, noise suppression and auto gain control. This reduces
  audible packet loss; it cannot remove it completely.
- First account on a server is admin; only admins create communities,
  channels and invites.
- Light launcher icon by default, dark icon selectable in settings.
  Installed name: SohBat. Version 0.1, targetSdk 36, minSdk 26.

## Build

```bash
export JAVA_HOME=/path/to/jdk17
export ANDROID_HOME=/path/to/android-sdk
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

Release APK with the fixed SohBat signing key:

```bash
export SOHBAT_KEYSTORE=/path/to/sohbat-release.jks
export SOHBAT_KEYSTORE_PASSWORD=...
export SOHBAT_KEY_ALIAS=sohbat
./gradlew assembleRelease
# then zipalign -P 16 and apksigner verify before publishing
```

Output: `app/build/outputs/apk/release/app-release.apk`,
staged for release as `dist/SohBat-0.1.apk`.

This folder is self-contained and can be published as its own repository.
It does not depend on the desktop or web apps; it only talks to a SohBat
server over HTTPS and LiveKit.
