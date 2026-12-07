# AUTRIX emulator report

Commit `4966841ab2d5598e015359881a3a1a00a1e2c41c`. Emulated head unit: Android 14, 1280x720, density 320.
An emulator is not a real head unit: timings here are a guide, not a promise.

## Install
- Installed: yes

## Startup
- Cold start: 5064 ms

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
- Total frames rendered: 311
- Janky frames: 305 (98.07%)
- Janky frames (legacy): 311 (100.00%)
- 50th percentile: 121ms
- 90th percentile: 150ms
- 99th percentile: 500ms

## Portrait
- Portrait dock, Nav: opened
- Portrait dock, Home: opened

## Memory
-  TOTAL PSS: 93366 TOTAL RSS: 215604 TOTAL SWAP (KB): 0

## Accessibility (home screen)
- Tappable elements Android sees with no text or label: 12 (Compose buttons often carry their label on a child; the JVM tests check this precisely)

## Crashes
- None
- Still running at the end: yes

## Google accessibility checks (every screen, landscape and portrait)
- **Found problems** (details in accessibility.log):

## Startup profile and benchmarks
- Measured startup profile: generated (20792 rules)
- Benchmarks: ran
- startupWithProfile · timeToInitialDisplayMs: median 2619.2, min 2490.6, max 2847.9
- startupWithoutProfile · timeToInitialDisplayMs: median 2678.0, min 2496.6, max 2761.4
- everydayJourneyFrames · frameCount: median 67.0, min 60.0, max 81.0
- everydayJourneyFrames · frameDurationCpuMs: p50 92.0, p90 116.8, p99 146.5
- everydayJourneyFrames · frameOverrunMs: p50 117.4, p90 148.0, p99 194.6

Result: FAIL
