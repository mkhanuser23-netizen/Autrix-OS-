# AUTRIX download and install check

Commit `da430a5b54a7f4e710639f28ce0a996c6b75fee9`. Emulator: Android 14 with Google Play and Play Protect, Chrome 113.0.5672.136.
Each attempt: open the link in Chrome, download, tap Open, install with Android's installer, start AUTRIX, uninstall.
Expected file: 2064630 bytes, SHA-256 `bb5b8a6a31088be1447687f55cb30184ddd7ea66c5095b18f2ef931dca1d792e` (the APK this commit built).
An emulator with no Google account is not a real head unit: Play Protect's cloud checks may differ on a signed-in device.

## Attempt 1
- Link: https://github.com/mkhanuser23-netizen/Autrix-OS-/releases/latest/download/autrix.apk
- Download: yes, `autrix.apk`, 2064630 bytes, SHA-256 matches (tapped: Use without an account, Download anyway)
- Install: yes, through Android's installer, opened from Chrome's Open button (tapped: Install)
- Starts: yes (versionName=0.2.0), no crash

## Attempt 2
- Link: https://github.com/mkhanuser23-netizen/Autrix-OS-/releases/download/latest-test-build/autrix-test.apk
- Download: **failed** (screen: Mon, Dec 7 | Camera | Chrome | Play Store | Messages | Phone)

## Attempt 3
- Link: https://github.com/mkhanuser23-netizen/Autrix-OS-/releases/latest/download/autrix.apk
- Download: yes, `autrix.apk`, 2064630 bytes, SHA-256 matches (tapped: Use without an account, Download anyway)
- Install: **failed** from Chrome's Open button (screen: This app looks safe | AUTRIX | You can continue to install it). Play Protect said: Google Play Protect | App scan recommended | AUTRIX | Play Protect hasn’t seen this app before. To protect your device and data, send this app to Google for a security scan. | More details

## Attempt 4
- Link: https://github.com/mkhanuser23-netizen/Autrix-OS-/releases/download/latest-test-build/autrix-test.apk
- Download: yes, `autrix-test.apk`, 2064630 bytes, SHA-256 matches (tapped: Use without an account, Download anyway)
- Install: yes, through Android's installer, opened from Chrome's Open button (tapped: Install)
- Starts: yes (versionName=0.2.0), no crash

## Attempt 5
- Link: https://github.com/mkhanuser23-netizen/Autrix-OS-/releases/latest/download/autrix.apk
- Download: yes, `autrix.apk`, 2064630 bytes, SHA-256 matches (tapped: Use without an account, Download anyway)
- Install: yes, through Android's installer, opened from Chrome's Open button (tapped: Install)
- Starts: yes (versionName=0.2.0), no crash

## Result
- 3 of 5 attempts downloaded, installed and started.
Result: FAIL
