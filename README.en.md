[فارسی](README.md)

<p align="center"><img src="assets/logo.png" alt="SohBat" width="520"></p>

# SohBat — Android

The Android client for **SohBat**, a Persian-first voice chat app for gaming.
Fully native (Kotlin + Jetpack Compose, no WebView) so the call stays alive
when you leave the app, open a game, or turn the screen off.

**Version 0.1** · Installed name: `SohBat` · Android 8+

## Download

Get the latest APK from [Releases](https://github.com/amirlwf/sohbat-android/releases).

## How to connect

1. Install and open the app; microphone permission is requested on entry.
2. The default server is `https://sohbat.dpdns.org`, editable on the login
   screen or in settings.
3. Register or sign in. The first account on a server becomes its admin.
4. The admin creates communities and voice channels and shares invite codes;
   everyone else joins with an invite.
5. Join a voice channel and talk. Leaving the app does not end the call;
   hang up from the persistent notification.

Only admins can create communities, channels and invites or manage roles.

## Voice quality on weak networks

- Opus speech profile with a 48 kbps ceiling
- DTX and RED enabled to soften audible packet loss
- Echo cancellation, noise suppression and auto gain control
- Automatic reconnect and real connection-quality display
- Microphone foreground service started before connecting, so Android
  does not kill the call in the background

Final quality depends on your connection and distance to the server; RED
reduces audible loss, it cannot remove it completely.

## Build from source

```bash
export JAVA_HOME=/path/to/jdk17
export ANDROID_HOME=/path/to/android-sdk
./gradlew testDebugUnitTest assembleDebug
```

See [COMPATIBILITY.md](COMPATIBILITY.md) for device compatibility notes.

## Related repositories

- [SohBat Desktop](https://github.com/amirlwf/sohbat-desktop)
- [SohBat](https://github.com/amirlwf/sohbat) — server, panel and one-command installer
