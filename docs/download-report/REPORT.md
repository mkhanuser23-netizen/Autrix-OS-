# AUTRIX download and install check

Commit `1c89d69a1a5f7f05a230126b13deac5b825b4297`. Emulator: Android 14 with Google Play and Play Protect, Chrome 113.0.5672.136.
Each attempt: open the link in Chrome, download, tap Open, install with Android's installer, start AUTRIX, uninstall.
Expected file: 2064630 bytes, SHA-256 `09aeb76d0bf7d0e0c97ab2af90bedbda61efd26b827a01538d7eefe207bbe309` (the APK this commit built).
An emulator with no Google account is not a real head unit: Play Protect's cloud checks may differ on a signed-in device.

## Attempt 1
- Link: https://github.com/mkhanuser23-netizen/Autrix-OS-/releases/latest/download/autrix.apk
- Download: yes, `autrix.apk`, 2064630 bytes, SHA-256 matches (tapped: Use without an account, Download anyway)
- Install: yes, through Android's installer, opened from Chrome's Open button (tapped: Install)
- Starts: yes (versionName=0.2.0), no crash

## Attempt 2
- Link: https://github.com/mkhanuser23-netizen/Autrix-OS-/releases/download/latest-test-build/autrix-test.apk
- Download: yes, `autrix-test.apk`, 2064630 bytes, SHA-256 matches (tapped: Use without an account, Download anyway)
- Install: **failed** from Chrome's Open button (screen: Downloads | Download location | Downloads /storage/emulated/0/Android/data/com.android.chrome/files/Download | Ask where to save files | On)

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
- 4 of 5 attempts downloaded, installed and started.
Result: FAIL
