# AUTRIX emulator report

Commit `9682a6c35a3beb37c31fa0312dd8d4e295919cd9`. Emulated head unit: Android 14, 1280x720, density 320.
An emulator is not a real head unit: timings here are a guide, not a promise.

## Install
- Installed: yes

## Startup
- Cold start: 5968 ms

## Every screen, tapped through the dock
- Nav: opened (dock shows it selected)
- Media: opened (dock shows it selected)
- Vehicle: opened (dock shows it selected)
- Assistant: opened (dock shows it selected)
- Weather: opened (dock shows it selected)
- Apps: opened (dock shows it selected)
- Systems: opened (dock shows it selected)
- Home: opened (dock shows it selected)

## Smoothness while moving between screens
(The emulator draws with software, not a graphics chip, so these numbers are far slower than real hardware and only useful for spotting big changes.)
- Total frames rendered: 258
- Janky frames: 257 (99.61%)
- Janky frames (legacy): 258 (100.00%)
- 50th percentile: 117ms
- 90th percentile: 200ms
- 99th percentile: 700ms

## Portrait
- Portrait dock, Nav: opened
- Portrait dock, Home: opened

## Memory
-  TOTAL PSS: 105654 TOTAL RSS: 237400 TOTAL SWAP (KB): 0

## Accessibility (home screen)
- Tappable elements Android sees with no text or label: 3 (Compose buttons often carry their label on a child; the JVM tests check this precisely)

## Crashes
- None
- Still running at the end: yes

## Google accessibility checks (every screen, landscape and portrait)
- Passed: no errors from Google's Accessibility Test Framework

## Startup profile and benchmarks
- Measured startup profile: generated (20972 rules)
- Benchmarks: ran
- startupWithProfile · timeToInitialDisplayMs: median 1419.4, min 1267.7, max 1603.8
- startupWithoutProfile · timeToInitialDisplayMs: median 1339.8, min 1254.7, max 1495.5
- everydayJourneyFrames · frameCount: median 200.0, min 189.0, max 219.0
- everydayJourneyFrames · frameDurationCpuMs: p50 94.6, p90 112.6, p99 167.3
- everydayJourneyFrames · frameOverrunMs: p50 118.3, p90 142.7, p99 217.2

Result: PASS
