# AUTRIX emulator report

Commit `1c89d69a1a5f7f05a230126b13deac5b825b4297`. Emulated head unit: Android 14, 1280x720, density 320.
An emulator is not a real head unit: timings here are a guide, not a promise.

## Install
- Installed: yes

## Startup
- Cold start: 7276 ms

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
- Total frames rendered: 229
- Janky frames: 228 (99.56%)
- Janky frames (legacy): 229 (100.00%)
- 50th percentile: 150ms
- 90th percentile: 250ms
- 99th percentile: 950ms

## Portrait
- Portrait dock, Nav: opened
- Portrait dock, Home: opened

## Memory
-  TOTAL PSS: 89742 TOTAL RSS: 211204 TOTAL SWAP (KB): 0

## Accessibility (home screen)
- Tappable elements Android sees with no text or label: 3 (Compose buttons often carry their label on a child; the JVM tests check this precisely)

## Crashes
- None
- Still running at the end: yes

## Google accessibility checks (every screen, landscape and portrait)
- Passed: no errors from Google's Accessibility Test Framework

## Startup profile and benchmarks
- Measured startup profile: generated (20500 rules)
