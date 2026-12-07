# AUTRIX download and install check

Commit `1f6cd3558fd3ae8bd8c28c5049e3eff5abd1bcc9`. Emulator: Android 14 with Google Play and Play Protect, Chrome 113.0.5672.136.
Each attempt: open the link in Chrome, download, tap Open, install with Android's installer, start AUTRIX, uninstall.
Expected file: 2064630 bytes, SHA-256 `deb9958e1b4a5007d588e8eefbf5dc2ce6cb297274cc4a7171dd7af4b0c0fff9` (the APK this commit built).
An emulator with no Google account is not a real head unit: Play Protect's cloud checks may differ on a signed-in device.

## Attempt 1
- Link: https://github.com/mkhanuser23-netizen/Autrix-OS-/releases/latest/download/autrix.apk
- Download: yes, `autrix.apk`, 2064630 bytes, SHA-256 matches (tapped: Use without an account, Download anyway)
- Install: yes, through Android's installer, opened from Chrome's Open button (tapped: Install)
- Starts: **no** or crashed

## Attempt 2
- Link: https://github.com/mkhanuser23-netizen/Autrix-OS-/releases/download/latest-test-build/autrix-test.apk
- Download: yes, `autrix-test.apk`, 2064630 bytes, SHA-256 matches (tapped: Use without an account, Download anyway)
- Install: **failed** from Chrome's Open button (screen: Downloads | Using 0.00 KB of 5.80 GB | Files that you download appear here)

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
- Install: yes, through Android's installer, opened from Chrome's Open button (tapped: Install)
- Starts: yes (versionName=0.2.0), no crash

## Result
- 3 of 5 attempts downloaded, installed and started.
Result: FAIL
