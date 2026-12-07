# AUTRIX emulator report

Commit `a2ab11a13da655819050f4450258e8f0205e801d`. Emulated head unit: Android 14, 1280x720, density 320.
An emulator is not a real head unit: timings here are a guide, not a promise.

## Install
- Installed: yes

## Startup
- Cold start: 4439 ms

## Every screen, tapped through the dock
- Nav: **did not open**
- Media: **did not open**
- Vehicle: **did not open**
- Assistant: **did not open**
- Weather: **did not open**
- Apps: **did not open**
- Systems: **did not open**
- Home: **did not open**

## Smoothness while moving between screens
(The emulator draws with software, not a graphics chip, so these numbers are far slower than real hardware and only useful for spotting big changes.)
- Total frames rendered: 246
- Janky frames: 246 (100.00%)
- Janky frames (legacy): 246 (100.00%)
- 50th percentile: 150ms
- 90th percentile: 250ms
- 99th percentile: 750ms

## Portrait
- Could not rotate to portrait

## Memory
-  TOTAL PSS: 84561 TOTAL RSS: 206180 TOTAL SWAP (KB): 0

## Accessibility (home screen)
- Tappable elements Android sees with no text or label: 12 (Compose buttons often carry their label on a child; the JVM tests check this precisely)

## Crashes
- None
- Still running at the end: yes

## Startup profile and benchmarks
- Measured startup profile: generated (20796 rules)
- Benchmarks: ran
- startupWithProfile · timeToInitialDisplayMs: median 3240.1, min 3213.0, max 3468.0
- startupWithoutProfile · timeToInitialDisplayMs: median 3295.1, min 3233.1, max 3358.5
- everydayJourneyFrames · frameCount: median 58.0, min 54.0, max 65.0
- everydayJourneyFrames · frameDurationCpuMs: p50 109.3, p90 142.7, p99 190.3
- everydayJourneyFrames · frameOverrunMs: p50 141.9, p90 186.9, p99 247.3

Result: FAIL
