# AUTRIX emulator report

Commit `eff07994d51c91faed3a729a02d4f6ed96e1bc32`. Emulated head unit: Android 14, 1280x720, density 320.
An emulator is not a real head unit: timings here are a guide, not a promise.

## Install
- Installed: yes

## Startup
- Cold start: 5314 ms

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
- Total frames rendered: 261
- Janky frames: 260 (99.62%)
- Janky frames (legacy): 261 (100.00%)
- 50th percentile: 133ms
- 90th percentile: 200ms
- 99th percentile: 500ms

## Portrait
- Portrait dock, Nav: opened
- Portrait dock, Home: opened

## Memory
-  TOTAL PSS: 92370 TOTAL RSS: 214744 TOTAL SWAP (KB): 0

## Accessibility (home screen)
- Tappable elements Android sees with no text or label: 3 (Compose buttons often carry their label on a child; the JVM tests check this precisely)

## Crashes
- None
- Still running at the end: yes

## Google accessibility checks (every screen, landscape and portrait)
- Passed: no errors from Google's Accessibility Test Framework

## Startup profile and benchmarks
- Measured startup profile: generated (21057 rules)
- Benchmarks: ran
- startupWithProfile · timeToInitialDisplayMs: median 1327.0, min 1229.9, max 1431.4
- startupWithoutProfile · timeToInitialDisplayMs: median 1377.5, min 1316.2, max 1413.0
- everydayJourneyFrames · frameCount: median 200.0, min 193.0, max 205.0
- everydayJourneyFrames · frameDurationCpuMs: p50 93.0, p90 108.0, p99 161.6
- everydayJourneyFrames · frameOverrunMs: p50 116.4, p90 137.3, p99 211.1

Result: PASS
