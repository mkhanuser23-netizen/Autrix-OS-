# AUTRIX emulator report

Commit `249a5cafc930f027855efdf76f3e5ae198466bd1`. Emulated head unit: Android 14, 1280x720, density 320.
An emulator is not a real head unit: timings here are a guide, not a promise.

## Install
- Installed: yes

## Startup
- Cold start: 7254 ms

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
- Total frames rendered: 260
- Janky frames: 258 (99.23%)
- Janky frames (legacy): 260 (100.00%)
- 50th percentile: 125ms
- 90th percentile: 250ms
- 99th percentile: 1050ms

## Portrait
- Portrait dock, Nav: opened
- Portrait dock, Home: opened

## Memory
-  TOTAL PSS: 92467 TOTAL RSS: 214096 TOTAL SWAP (KB): 0

## Accessibility (home screen)
- Tappable elements Android sees with no text or label: 3 (Compose buttons often carry their label on a child; the JVM tests check this precisely)

## Crashes
- None
- Still running at the end: yes

## Google accessibility checks (every screen, landscape and portrait)
- Passed: no errors from Google's Accessibility Test Framework

## Startup profile and benchmarks
- Measured startup profile: generated (20982 rules)
- Benchmarks: ran
- startupWithProfile · timeToInitialDisplayMs: median 1295.9, min 1264.2, max 1506.9
- startupWithoutProfile · timeToInitialDisplayMs: median 1366.3, min 1279.9, max 1493.8
- everydayJourneyFrames · frameCount: median 203.0, min 188.0, max 219.0
- everydayJourneyFrames · frameDurationCpuMs: p50 92.7, p90 110.6, p99 157.3
- everydayJourneyFrames · frameOverrunMs: p50 116.8, p90 142.6, p99 213.0

Result: PASS
