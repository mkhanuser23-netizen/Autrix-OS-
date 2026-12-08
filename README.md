# AUTRIX — Automotive Intelligence System

*Inspired by aviation. Engineered for the road.*

AUTRIX is an Android launcher and infotainment layer for touchscreen head units. It runs on top of Android; it does not replace Android or any vehicle control system. Vehicle data is read-only and is never invented.

Status: Phase 1 (foundation). See [PROGRESS.md](PROGRESS.md).

## Stack
Kotlin · Jetpack Compose · Material 3 (custom AUTRIX theme) · Navigation Compose (type-safe routes) · MVVM · Coroutines/Flow · Hilt · Room · DataStore · Gradle Kotlin DSL with a version catalog.

| | |
|---|---|
| minSdk | 26 (Android 8.0) |
| compile/target SDK | 36 |
| AGP / Gradle / Kotlin | 8.13.2 / 8.14.3 / 2.2.21 |
| Maps (Phase 3) | OpenStreetMap, no API key |

## Modules
- `app` — launcher shell, navigation, feature screens (`feature/home`, `feature/module`, `feature/systems`, `feature/apps`).
- `core:model` — plain Kotlin models (preferences, modules, vehicles, destinations, `Reading` for live / demo / unavailable data).
- `core:design` — colour tokens (Night flight, Day flight), type scale, **motion tokens** (`AutrixMotion`: calm glide easing, no overshoot), components (glass panels, dock, segmented control, buttons, icons, cockpit background).
- `core:data` — DataStore preferences, Room database, repositories, Hilt modules.

Visual design and motion live only in `core:design`, so the approved mockup can be applied without touching feature logic.

## What works today
| Module | Status |
|---|---|
| CORE | Launcher/HOME app, cockpit dashboard, Night/Day flight themes, driving/parked mode, app drawer, panel show/hide and reorder |
| NAV | OpenStreetMap map with your position, place search, favorites and recents, hand-off to Google Maps / Waze |
| MEDIA | Now playing from any app (track, art, progress, play/pause/skip) via notification access |
| VEHICLE | Read-only OBD-II over a paired Bluetooth ELM327 adapter, labelled demo mode, trouble-code reading |
| INTELLIGENCE | Voice and text assistant, on-device commands, suggestions, spoken replies; open questions through [backend/](backend) |
| CONNECT | Live Wi‑Fi / mobile / Bluetooth status |
| WEATHER | Open‑Meteo forecast (no key), offline fallback clearly marked |
| GARAGE | Vehicle profiles, active vehicle |
| SYSTEMS | Theme, motion, driving mode, home panels, default-launcher shortcut, reset |

Not yet tested on a real head unit. See [PROGRESS.md](PROGRESS.md) and [docs/SECURITY.md](docs/SECURITY.md).

## Screenshots
Rendered from the real app by `CockpitScreenshotTest` (Robolectric): see [docs/screenshots](docs/screenshots).

## Build
Requirements: JDK 17+ and the Android SDK (platform 36, build-tools 36).

```bash
echo "sdk.dir=/path/to/android-sdk" > local.properties
./gradlew assembleDebug            # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest :core:model:test   # also writes app/build/screenshots/*.png
```

Release builds (`./gradlew assembleRelease`) are minified and include a startup profile. To sign them, set `AUTRIX_KEYSTORE`, `AUTRIX_KEYSTORE_PASSWORD`, `AUTRIX_KEY_ALIAS` and `AUTRIX_KEY_PASSWORD`; otherwise the APK is unsigned.

## Install on a head unit
**Already have 0.4.0 or newer?** Update from inside AUTRIX: when a new version is out an **Update** chip appears in the top bar. Tap it (or **Systems → Updates → Check for updates**), switch to **Parked**, tap **Download and install**, and confirm in Android's installer. The first time, Android asks you to allow installs from AUTRIX.

**Easiest (no computer):** in the head unit's browser open
https://github.com/mkhanuser23-netizen/Autrix-OS-/releases/latest/download/autrix.apk
1. Chrome asks "File might be harmful. Download anyway?" (it asks this for every APK): tap **Download anyway**.
2. Tap **Open**. If Android asks, allow installing from this source (**Settings → Allow from this source**, then back).
3. Play Protect may show **"App scan recommended"**. On a short screen its buttons are below the edge: **scroll inside the box**, tap **Scan app** (it reports "This app looks safe") or **Install without scanning**, then **Install**.

CI checks this exactly, five times per build: `docs/download-report/REPORT.md` (Chrome on Android 14 with Play Protect, 1280x720).
That installable edition leaves out notification access: Google Play Protect blocks apps installed from the web that ask for it, so "now playing" is not shown (the media panel explains this). Everything else works. The full edition (`autrix-full-debug.apk`) has "now playing" and is installed with a computer:

### With a computer
1. Enable developer options and USB debugging on the head unit.
2. `adb install -r app/build/outputs/apk/debug/app-debug.apk`
3. Open AUTRIX, then **Systems → Choose default home app** and pick AUTRIX. Some head units lock their own launcher; AUTRIX still works as a normal app there.

### One-command head-unit check
With the head unit connected over adb, run `scripts/headunit-check.sh` (or pass an APK path). It installs AUTRIX, opens it, records startup time, frame times and memory on the home screen for 20 seconds, takes a screenshot, saves the accessibility tree and counts unlabelled buttons. Everything goes to `headunit-report/` (not committed). It changes no car settings.

### Measured startup profile and benchmarks
The `baselineprofile` module runs on a connected head unit (Android 9 or newer), never during a normal build:
- `./gradlew :app:generateReleaseBaselineProfile` records a measured startup profile for the release build.
- `./gradlew :baselineprofile:connectedBenchmarkReleaseAndroidTest` measures cold start with and without the profile, and frame timings while moving between screens.

### Release signing
Run `scripts/make-keystore.sh` once. It creates your keystore in `~/.autrix/` (outside the repository) and prints the four variables to export before `./gradlew assembleRelease`. Keep the keystore and password safe: every future update must be signed with the same key.

## Safety rules built in
- Driving mode is chosen by the driver and is the default. It keeps controls simple and locks layout changes and resets.
- Motion is brief and calm; "Reduce motion" and Android's "Remove animations" switch it off.
- Modules not built yet say so and name their phase instead of showing sample data.
