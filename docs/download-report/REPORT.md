# AUTRIX download and install check

Commit `58697136dc183b2955e323d1c9743e268c3e8dc3`. Emulator: Android 14 with Google Play and Play Protect, Chrome 113.0.5672.136.
Each attempt: open the link in Chrome, download, tap Open, install with Android's installer, start AUTRIX, uninstall.
Expected file: 2064630 bytes, SHA-256 `48cba7b00ce1b3ac7d8adabc2b5de46d0a7e4f11d49b7d7007040fb392ba504b` (the APK this commit built).
An emulator with no Google account is not a real head unit: Play Protect's cloud checks may differ on a signed-in device.

## Attempt 1
- Link: https://github.com/mkhanuser23-netizen/Autrix-OS-/releases/latest/download/autrix.apk
- Download: yes, `autrix.apk`, 2064630 bytes, SHA-256 matches (tapped: Use without an account, Download anyway)
- Install: yes, through Android's installer, opened from Chrome's Open button (tapped: Install)
- Starts: yes (versionName=0.2.0), no crash

## Attempt 2
- Link: https://github.com/mkhanuser23-netizen/Autrix-OS-/releases/download/latest-test-build/autrix-test.apk
- Download: yes, `autrix-test.apk`, 2064630 bytes, SHA-256 matches (tapped: Use without an account, Download anyway)
- Install: yes, through Android's installer, opened from Chrome's Open button (tapped: Install)
- Starts: yes (versionName=0.2.0), no crash

## Attempt 3
- Link: https://github.com/mkhanuser23-netizen/Autrix-OS-/releases/latest/download/autrix.apk
- Download: yes, `autrix.apk`, 2064630 bytes, SHA-256 matches (tapped: Use without an account, Download anyway)
- Install: yes, through Android's installer, opened from Chrome's Open button (tapped: Install)
- Starts: yes (versionName=0.2.0), no crash

## Attempt 4
- Link: https://github.com/mkhanuser23-netizen/Autrix-OS-/releases/download/latest-test-build/autrix-test.apk
- Download: yes, `autrix-test.apk`, 2064630 bytes, SHA-256 matches (tapped: Use without an account, Download anyway)
- Install: yes, through Android's installer, opened from Chrome's Open button (tapped: Install)
- Starts: yes (versionName=0.2.0), no crash

## Attempt 5
- Link: https://github.com/mkhanuser23-netizen/Autrix-OS-/releases/latest/download/autrix.apk
- Download: yes, `autrix.apk`, 2064630 bytes, SHA-256 matches (tapped: Use without an account, Download anyway)
- Install: yes, through Android's installer, opened from Chrome's Open button (tapped: Install, More details, Scan app, Install). Play Protect said: Google Play Protect | App scan recommended | AUTRIX | Play Protect hasn’t seen this app before. To protect your device and data, send this app to Google for a security scan. | More details / Google Play Protect | App scan recommended | AUTRIX | Play Protect hasn’t seen this app before. To protect your device and data, send this app to Google for a security scan. | The scan may take a little while. You’ll see results on this screen. How Play Protect works&#10;&#10;Install without scanning / Scanning… | AUTRIX | Scanning the app may take a little while. You’ll see results on this screen.
- Starts: yes (versionName=0.2.0), no crash

## Result
- 5 of 5 attempts downloaded, installed and started.
Result: PASS
