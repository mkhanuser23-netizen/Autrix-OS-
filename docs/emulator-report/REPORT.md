# AUTRIX emulator report

Commit `9679414106cfd68fdcb18aae8ed3a7ec4848a853`. Emulated head unit: Android 14, 1280x720, density 320.
An emulator is not a real head unit: timings here are a guide, not a promise.

## Install
- Installed: yes

## Startup
- Cold start: 3638 ms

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
- Total frames rendered: 284
- Janky frames: 274 (96.48%)
- Janky frames (legacy): 284 (100.00%)
- 50th percentile: 101ms
- 90th percentile: 150ms
- 99th percentile: 550ms

## Portrait
- Portrait dock, Nav: opened
- Portrait dock, Home: opened

## Memory
-  TOTAL PSS: 104553 TOTAL RSS: 233736 TOTAL SWAP (KB): 0

## Accessibility (home screen)
- Tappable elements Android sees with no text or label: 3 (Compose buttons often carry their label on a child; the JVM tests check this precisely)

## Crashes
- None
- Still running at the end: yes

## Google accessibility checks (every screen, landscape and portrait)
- Passed: no errors from Google's Accessibility Test Framework

## Startup profile and benchmarks
- Measured startup profile: generated (20692 rules)
- Benchmarks: ran
- startupWithProfile · timeToInitialDisplayMs: median 1033.2, min 955.8, max 1124.5
- startupWithoutProfile · timeToInitialDisplayMs: median 1070.9, min 976.8, max 1108.4
- everydayJourneyFrames · frameCount: median 246.0, min 222.0, max 258.0
- everydayJourneyFrames · frameDurationCpuMs: p50 81.0, p90 96.9, p99 143.6
- everydayJourneyFrames · frameOverrunMs: p50 97.8, p90 118.9, p99 186.2

Result: PASS
