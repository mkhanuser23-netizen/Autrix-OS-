# AUTRIX emulator report

Commit `4c6c9a7dd01297e70059864e01a7645f041a9cce`. Emulated head unit: Android 14, 1280x720, density 320.
An emulator is not a real head unit: timings here are a guide, not a promise.

## Install
- Installed: yes

## Startup
- Cold start: 6980 ms

## Every screen, tapped through the dock
- Nav: opened
- Media: opened
- Vehicle: opened
- Assistant: opened
- Weather: opened
- Apps: opened
- Systems: opened
- Home: opened

## Smoothness while moving between screens
- Total frames rendered: 935
- Janky frames: 933 (99.79%)
- Janky frames (legacy): 935 (100.00%)
- 50th percentile: 150ms
- 90th percentile: 150ms
- 99th percentile: 300ms

## Portrait
- Rotated to portrait: screenshot saved

## Memory
-  TOTAL PSS: 85441 TOTAL RSS: 205848 TOTAL SWAP (KB): 0

## Accessibility (home screen)
- Tappable elements Android sees with no text or label: 10 (Compose buttons often carry their label on a child; the JVM tests check this precisely)

## Crashes
- None
- Still running at the end: yes

## Startup profile and benchmarks
- Measured startup profile: generated (17494 rules)
- Benchmarks: failed, see benchmark.log
- startupWithProfile · timeToInitialDisplayMs: median 3657.3, min 3336.6, max 3768.3
- startupWithoutProfile · timeToInitialDisplayMs: median 3258.9, min 3045.4, max 3500.8

Result: PASS
