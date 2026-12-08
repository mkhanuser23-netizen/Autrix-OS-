# AUTRIX emulator report

Commit `f24d3eaf3a07818949852237522768e1642c8f8d`. Emulated head unit: Android 14, 1280x720, density 320.
An emulator is not a real head unit: timings here are a guide, not a promise.

## Install
- Installed: yes

## Startup
- Cold start: 3467 ms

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
- Total frames rendered: 316
- Janky frames: 289 (91.46%)
- Janky frames (legacy): 316 (100.00%)
- 50th percentile: 89ms
- 90th percentile: 150ms
- 99th percentile: 350ms

## Portrait
- Portrait dock, Nav: opened
- Portrait dock, Home: opened

## Memory
-  TOTAL PSS: 87321 TOTAL RSS: 209916 TOTAL SWAP (KB): 0

## Accessibility (home screen)
- Tappable elements Android sees with no text or label: 3 (Compose buttons often carry their label on a child; the JVM tests check this precisely)

## Crashes
- None
- Still running at the end: yes

## Google accessibility checks (every screen, landscape and portrait)
- Passed: no errors from Google's Accessibility Test Framework

## Startup profile and benchmarks
- Measured startup profile: generated (20481 rules)
- Benchmarks: ran
- startupWithProfile · timeToInitialDisplayMs: median 2085.6, min 1837.9, max 2189.3
- startupWithoutProfile · timeToInitialDisplayMs: median 2597.5, min 2209.5, max 3005.0
- everydayJourneyFrames · frameCount: median 149.0, min 146.0, max 154.0
- everydayJourneyFrames · frameDurationCpuMs: p50 75.2, p90 93.1, p99 126.0
- everydayJourneyFrames · frameOverrunMs: p50 88.0, p90 116.3, p99 165.9

Result: PASS
