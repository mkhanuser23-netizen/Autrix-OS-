# AUTRIX emulator report

Commit `24d67ae40a621fcb03761183f14640d08db4b88d`. Emulated head unit: Android 14, 1280x720, density 320.
An emulator is not a real head unit: timings here are a guide, not a promise.

## Install
- Installed: yes

## Startup
- Cold start: 3614 ms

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
- Total frames rendered: 314
- Janky frames: 292 (92.99%)
- Janky frames (legacy): 314 (100.00%)
- 50th percentile: 93ms
- 90th percentile: 150ms
- 99th percentile: 300ms

## Portrait
- Portrait dock, Nav: opened
- Portrait dock, Home: opened

## Memory
-  TOTAL PSS: 92598 TOTAL RSS: 217792 TOTAL SWAP (KB): 0

## Accessibility (home screen)
- Tappable elements Android sees with no text or label: 3 (Compose buttons often carry their label on a child; the JVM tests check this precisely)

## Crashes
- None
- Still running at the end: yes

## Google accessibility checks (every screen, landscape and portrait)
- Passed: no errors from Google's Accessibility Test Framework

## Startup profile and benchmarks
- Measured startup profile: generated (20468 rules)
- Benchmarks: ran
- startupWithProfile · timeToInitialDisplayMs: median 2018.6, min 1791.4, max 2340.1
- startupWithoutProfile · timeToInitialDisplayMs: median 1856.5, min 1783.8, max 2048.7
- everydayJourneyFrames · frameCount: median 153.0, min 147.0, max 162.0
- everydayJourneyFrames · frameDurationCpuMs: p50 69.6, p90 84.3, p99 118.2
- everydayJourneyFrames · frameOverrunMs: p50 81.8, p90 104.4, p99 149.9

Result: PASS
