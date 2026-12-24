# GameHub: Game Booster & Gaming Hub

Native Android (Kotlin, Jetpack Compose, MVVM, Coroutines/StateFlow). minSdk 26, targetSdk 35.

## Build
1. Open the `GameHub` folder in Android Studio (Ladybug or newer).
2. Use JDK 17. Sync Gradle, then run the `app` configuration on a device or emulator.

## What it does, with real data only
- Telemetry: RAM % from ActivityManager, battery % and temperature from the battery broadcast.
- Latency: TCP connect time to 1.1.1.1:443. It is labelled as network latency, not game ping.
- Game detection: installed apps in the game category, plus Free Fire / Free Fire MAX, plus manual add/remove.
- Game Modes: Do Not Disturb, rotation lock and manual brightness mode, each applied only when the user has granted the matching permission. Original values are saved and can be restored.
- Floating overlay: foreground service with a low-priority notification. Collapsed edge handle, draggable, expands to RAM and battery gauges, temperature, latency, session timer and mode switch. Mode tint is a non-touchable accent overlay.
- Game Notes: per-game text notes. Game files and memory are never touched.

## Deliberate limits (Play Store and accuracy)
- No root, no CPU/GPU overclocking, no fake FPS or GPU percentages, no cooling or bypass-charging claims.
- No system colour filter (needs Accessibility, which Play restricts for this use). The app uses its own tint overlay.
- No game-server ping. Android does not expose it.
- `QUERY_ALL_PACKAGES` needs a Play Console declaration. You can narrow it to `<queries>` if you only target a fixed list of games.
- Radar chart values are design profiles, not measurements, and the UI says so.

## Not yet included
- Game Notes screenshot attachments.
- Esports mode is a list view. It has no per-game HUD presets yet.
- Unit and instrumentation tests.
- Launcher icon resources. Add a `mipmap` icon before release.

## Verify before release
This code has not been compiled or run on a device. Build it once, then test on a budget device with 3 GB RAM and on a Samsung and a Xiaomi device if possible, since background-kill behaviour differs by brand.
