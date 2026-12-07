# AUTRIX emulator report

Commit `fe5dedd597cc7c2bf99e8a0dacfa9a5e1a93df6e`. Emulated head unit: Android 14, 1280x720, density 320.
An emulator is not a real head unit: timings here are a guide, not a promise.

## Install
- Installed: yes

## Startup
- Cold start: 4526 ms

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
- Total frames rendered: 251
- Janky frames: 242 (96.41%)
- Janky frames (legacy): 251 (100.00%)
- 50th percentile: 125ms
- 90th percentile: 200ms
- 99th percentile: 700ms

## Portrait
- Portrait dock, Nav: opened
- Portrait dock, Home: opened

## Memory
-  TOTAL PSS: 95735 TOTAL RSS: 221732 TOTAL SWAP (KB): 0

## Accessibility (home screen)
- Tappable elements Android sees with no text or label: 12 (Compose buttons often carry their label on a child; the JVM tests check this precisely)

## Crashes
- None
- Still running at the end: yes

## Google accessibility checks (every screen, landscape and portrait)
- **Found problems** (full results in accessibility-results/):
  - everyScreenLandscape: <failure>com.google.android.apps.common.testing.accessibility.framework.integrations.espresso.AccessibilityViewCheckException: There was 1 accessibility result:
  - everyScreenLandscape: View with bounds: [32,192][523,504]: This item may not have a label readable by screen readers. Reported by com.google.android.apps.common.testing.accessibility.framework.checks.SpeakableTextPresentCheck
  - everyScreenPortrait: <failure>com.google.android.apps.common.testing.accessibility.framework.integrations.espresso.AccessibilityViewCheckException: There were 4 accessibility results:
  - everyScreenPortrait: View with bounds: [32,192][472,295]: This item may not have a label readable by screen readers. Reported by com.google.android.apps.common.testing.accessibility.framework.checks.SpeakableTextPresentCheck,
  - everyScreenPortrait: View with bounds: [127,544][204,648]: This item's width is 39dp. Consider making the width of this touch target 48dp or larger. Reported by com.google.android.apps.common.testing.accessibility.framework.checks.TouchTargetSizeCheck,
  - everyScreenPortrait: View with bounds: [204,544][281,648]: This item's width is 39dp. Consider making the width of this touch target 48dp or larger. Reported by com.google.android.apps.common.testing.accessibility.framework.checks.TouchTargetSizeCheck,
  - everyScreenPortrait: View with bounds: [281,544][358,648]: This item's width is 39dp. Consider making the width of this touch target 48dp or larger. Reported by com.google.android.apps.common.testing.accessibility.framework.checks.TouchTargetSizeCheck

## Startup profile and benchmarks
- Measured startup profile: generated (20712 rules)
- Benchmarks: ran
- startupWithProfile · timeToInitialDisplayMs: median 2900.2, min 2628.6, max 3091.2
- startupWithoutProfile · timeToInitialDisplayMs: median 2817.7, min 2594.8, max 2889.3
- everydayJourneyFrames · frameCount: median 60.0, min 53.0, max 72.0
- everydayJourneyFrames · frameDurationCpuMs: p50 93.7, p90 118.2, p99 144.0
- everydayJourneyFrames · frameOverrunMs: p50 118.3, p90 154.2, p99 185.7

Result: FAIL
