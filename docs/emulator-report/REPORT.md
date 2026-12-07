# AUTRIX emulator report

Commit `74a7adf09ebba7986723a17d2cea26a251d77105`. Emulated head unit: Android 14, 1280x720, density 320.
An emulator is not a real head unit: timings here are a guide, not a promise.

## Install
- Installed: yes

## Startup
- Cold start: 5842 ms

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
- Total frames rendered: 296
- Janky frames: 296 (100.00%)
- Janky frames (legacy): 296 (100.00%)
- 50th percentile: 150ms
- 90th percentile: 200ms
- 99th percentile: 850ms

## Portrait
- Portrait dock, Nav: opened
- Portrait dock, Home: opened

## Memory
-  TOTAL PSS: 89793 TOTAL RSS: 211276 TOTAL SWAP (KB): 0

## Accessibility (home screen)
- Tappable elements Android sees with no text or label: 11 (Compose buttons often carry their label on a child; the JVM tests check this precisely)

## Crashes
- None
- Still running at the end: yes

## Google accessibility checks (every screen, landscape and portrait)
- **Found problems** (full results in accessibility-results/):
  - everyScreenLandscape: <failure>com.google.android.apps.common.testing.accessibility.framework.integrations.espresso.AccessibilityViewCheckException: There was 1 accessibility result:
  - everyScreenLandscape: View with bounds: [112,352][450,439]: This item's height is 44dp. Consider making the height of this touch target 48dp or larger. Reported by com.google.android.apps.common.testing.accessibility.framework.checks.TouchTargetSizeCheck
  - everyScreenPortrait: <failure>com.google.android.apps.common.testing.accessibility.framework.integrations.espresso.AccessibilityViewCheckException: There was 1 accessibility result:
  - everyScreenPortrait: View with bounds: [500,440][780,512]: This item's height is 36dp. Consider making the height of this touch target 48dp or larger. Reported by com.google.android.apps.common.testing.accessibility.framework.checks.TouchTargetSizeCheck

## Startup profile and benchmarks
- Measured startup profile: generated (20786 rules)
- Benchmarks: ran
- startupWithProfile · timeToInitialDisplayMs: median 3491.3, min 3320.0, max 3784.2
- startupWithoutProfile · timeToInitialDisplayMs: median 3421.9, min 3385.8, max 3585.2
- everydayJourneyFrames · frameCount: median 62.0, min 42.0, max 65.0
- everydayJourneyFrames · frameDurationCpuMs: p50 109.1, p90 139.8, p99 180.6
- everydayJourneyFrames · frameOverrunMs: p50 141.8, p90 187.7, p99 245.2

Result: FAIL
