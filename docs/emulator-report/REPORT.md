# AUTRIX emulator report

Commit `40ad03928a99585c1cd252bcd0cd22f883f848d0`. Emulated head unit: Android 14, 1280x720, density 320.
An emulator is not a real head unit: timings here are a guide, not a promise.

## Install
- Installed: yes

## Startup
- Cold start: 4246 ms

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
- Total frames rendered: 318
- Janky frames: 298 (93.71%)
- Janky frames (legacy): 318 (100.00%)
- 50th percentile: 85ms
- 90th percentile: 150ms
- 99th percentile: 350ms

## Portrait
- Portrait dock, Nav: opened
- Portrait dock, Home: opened

## Memory
-  TOTAL PSS: 91475 TOTAL RSS: 213816 TOTAL SWAP (KB): 0

## Accessibility (home screen)
- Tappable elements Android sees with no text or label: 3 (Compose buttons often carry their label on a child; the JVM tests check this precisely)

## Crashes
- None
- Still running at the end: yes

## Google accessibility checks (every screen, landscape and portrait)
- Passed: no errors from Google's Accessibility Test Framework

## Startup profile and benchmarks
- Measured startup profile: generated (20647 rules)
- Benchmarks: ran
- startupWithProfile · timeToInitialDisplayMs: median 904.7, min 866.3, max 1040.7
- startupWithoutProfile · timeToInitialDisplayMs: median 918.9, min 865.6, max 988.0
- everydayJourneyFrames · frameCount: median 295.0, min 292.0, max 315.0
- everydayJourneyFrames · frameDurationCpuMs: p50 65.5, p90 78.3, p99 114.9
- everydayJourneyFrames · frameOverrunMs: p50 74.9, p90 93.9, p99 147.1

Result: PASS
