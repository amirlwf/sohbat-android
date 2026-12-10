# SohBat Android compatibility checklist

Native Kotlin + Compose + LiveKit Android SDK. Desktop is a separate app
and repository; this folder has no desktop or web dependency.

## Platform rules already handled

- minSdk 26, targetSdk 36. APIs newer than minSdk are guarded
  (foreground service type, audio focus request, notification permission).
- Microphone foreground service starts before connecting, while the app is
  in the foreground. Android 14+ restricts starting a microphone FGS from
  the background, and the service declares `microphone` type plus
  `FOREGROUND_SERVICE` and `FOREGROUND_SERVICE_MICROPHONE` permissions.
- Without a foreground service, LiveKit audio can freeze after roughly a
  minute in the background. The service, persistent notification and a
  bounded partial wake lock (12 h max) keep the call alive.
- Mute uses LiveKit `setMicrophoneEnabled`, never
  `AudioManager.isMicrophoneMute` and never repeated publish/unpublish.
- Android 13+ notification permission is requested with the microphone
  explanation. If denied, the call still runs; the notification may be
  hidden by the system.
- Audio focus uses voice-communication attributes; mode returns to normal
  after hangup. Bluetooth/headset routing is left to LiveKit/WebRTC and
  Android communication mode.
- Network changes (Wi-Fi to mobile data), Doze and brief signal loss rely
  on LiveKit reconnect/resume. UI shows reconnecting and weak-network
  states from real connection quality, never invented numbers.
- Weak network profile: Opus, 48 kbps ceiling, DTX and RED enabled,
  echo cancellation, noise suppression, auto gain control. RED/FEC style
  redundancy reduces audible loss; complete packet-loss removal is not
  claimed.
- 16 KB page alignment: release APK must pass
  `zipalign -c -P 16 4`. Native libraries are not legacy-packaged.
- Fixed release signing key is supplied through environment variables.
  CI debug APKs change signature per runner and must not be treated as
  updateable releases.
- Launcher icon choice uses two activity-alias entries; the target alias
  is enabled before the old one is disabled.
- R8/ProGuard: minify is off for 0.1 to avoid LiveKit/WebRTC reflection
  crashes. Enabling it requires a release-device test pass first.

## Samsung and Xiaomi guidance

OEM battery managers can still kill background apps. The app does not
request battery-optimization exemption automatically. If calls drop in
the background on Samsung/Xiaomi, the user should set SohBat battery use
to Unrestricted in system settings and allow background activity.

## Not yet proven on real devices

- Two-person audio hearing end to end.
- Home, other app/game, screen off, Recents swipe, and long calls.
- Samsung and Xiaomi background behavior, Bluetooth route changes.
- Wi-Fi to mobile-data handover during a call.
- Android 16 / Poco install of the native APK (16 KB alignment is checked
  in the release workflow, device install still needs confirmation).
