# AUTRIX progress

Percentages are **checklist-based**: finished items ÷ all items in that phase. Items differ in size, so treat them as a guide, not a time estimate.

## Phase 1 — Foundation (10/10)
- [x] Inspect development environment (JDK 21, Gradle 8.14.3, Android SDK 36)
- [x] Android project with Gradle Kotlin DSL and version catalog
- [x] Modular architecture: `app`, `core:model`, `core:design`, `core:data`
- [x] AUTRIX design system: colour tokens, type scale, motion tokens (glide, no overshoot), components
- [x] Responsive navigation: NavHost, dock, landscape and portrait layouts
- [x] Initial launcher: HOME intent filter, app drawer that opens installed apps
- [x] Persistence foundation: DataStore preferences, Room database (vehicles, destinations)
- [x] Debug APK builds
- [x] Unit tests pass (13)
- [x] Owner approves mockup v2 visual design

## Phase 2 — Cockpit (9/9)
- [x] Landscape dashboard in the approved v2 design (glass panels, speed dial, GPS heading tape, live OSM preview, horizon glow)
- [x] Portrait dashboard in the approved v2 design
- [x] Dock with gliding highlight
- [x] Night flight / Day flight / Automatic themes with crossfade
- [x] Settings persistence (theme, motion, driving mode, home panels)
- [x] Configurable home panels (show / hide, parked only)
- [x] Panel reordering (Systems → Order on home; parked only)
- [x] Gesture-driven transitions (pull a screen's header down to close; Android predictive back enabled)
- [x] Baseline profile for fast, smooth startup (hand-written startup profile shipped in the release APK; replace with a measured one on hardware)

## Phase 3 — Infotainment (10/10)
- [x] OpenStreetMap map with live GPS position (osmdroid; builds, not yet run on hardware)
- [x] Location permission flow
- [x] Destination search (OpenStreetMap Nominatim, on Go only; result pinned on the map)
- [x] Saved and recent destinations screen
- [x] Basic hand-off to the installed maps app
- [x] Destination hand-off to Google Maps / Waze
- [x] Media session: now playing and controls (from any playing app; not yet run on hardware)
- [x] Notification-access permission flow for media
- [x] AUTRIX CONNECT: Bluetooth and Wi-Fi status (live status chip + Connect screen)
- [x] AUTRIX WEATHER: provider and offline fallback (Open-Meteo, no API key; last report kept and marked when offline)

## Phase 4 — Vehicle systems (7/7)
- [x] AUTRIX VEHICLE screen
- [x] Read-only OBD-II data interface (mode 01/03 only; write commands are refused in code and tested)
- [x] Bluetooth OBD-II adapter connection (paired ELM327; not yet tested with a real adapter)
- [x] Labelled demo mode
- [x] Vehicle profile storage and validation
- [x] AUTRIX GARAGE profiles screen
- [x] Diagnostics (read stored trouble codes; never clears)

## Phase 5 — Intelligence (6/6)
- [x] Assistant screen
- [x] Voice input (Android speech recognizer; not yet tried on the head unit)
- [x] AI provider abstraction
- [x] Secure backend for API keys (backend/, unit-tested; not deployed yet)
- [x] Context-aware suggestions (on-device rules; demo data never triggers car warnings)
- [x] Short spoken responses

## Phase 6 — Finalization (5/9)
- [x] Screenshot rendering tests of the real UI (4 layouts, `docs/screenshots`)
- [x] Compose UI interaction tests (Robolectric: theme, driving lock, dock navigation, 48dp touch targets)
- [x] Room integration tests (in-memory database through the repositories)
- [ ] Performance pass on low-end hardware (prepared: startup profile plus a generator and startup/frame benchmarks for the head unit; low-RAM head units drop looping effects; clock and GPS ticks redraw only what changed; measured startup profile recorded on the emulator and shipped; small 640x360dp screens fixed; real-hardware timings still to do)
- [ ] Accessibility review (started: automated 48dp touch-target and TalkBack-label checks pass, speed dial and heading read as one sentence; all 8 screens now pass these checks with their real view models; TalkBack pass on hardware still to do)
- [x] Security review (docs/SECURITY.md; Android lint: 0 errors)
- [ ] Release signing and release APK (minified release APK builds; signing verified end-to-end with a throwaway key (APK Signature Scheme v2); `scripts/make-keystore.sh` makes your real key)
- [ ] Installation test on a real head unit (emulated 1280x720 head unit passes on every push: installs, every screen opens, rotates, no crashes; see `docs/emulator-report`. A real head unit is still to do; test APK: GitHub Releases → latest-test-build)
- [x] Build and install documentation (README)
