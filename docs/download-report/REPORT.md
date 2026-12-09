# AUTRIX download and install check

Commit `9682a6c35a3beb37c31fa0312dd8d4e295919cd9`. Emulator: Android 14 with Google Play and Play Protect, Chrome 113.0.5672.136.
Each attempt: open the link in Chrome, download, tap Open, install with Android's installer, start AUTRIX, uninstall.
Expected file: 2097474 bytes, SHA-256 `541c2acf305d9ef2b071b646e1577eac3efa59028389dff06d71cd1dfac621ed` (the APK this commit built).
An emulator with no Google account is not a real head unit: Play Protect's cloud checks may differ on a signed-in device.

## Attempt 1
- Link: https://github.com/mkhanuser23-netizen/Autrix-OS-/releases/latest/download/autrix.apk
- Download: yes, `autrix.apk`, 2097474 bytes, SHA-256 matches (tapped: Use without an account, Download anyway)
- Install: yes, through Android's installer, opened from Chrome's Open button (tapped: Install)
- Starts: yes (versionName=0.4.0) from the installer's Open button, on screen, no crash

## Attempt 2
- Link: https://github.com/mkhanuser23-netizen/Autrix-OS-/releases/download/latest-test-build/autrix-test.apk
- Download: yes, `autrix-test.apk`, 2097474 bytes, SHA-256 matches (tapped: Use without an account, Download anyway)
- Install: yes, through Android's installer, opened from Chrome's Open button (tapped: Install)
- Starts: yes (versionName=0.4.0) from the installer's Open button, on screen, no crash

## Attempt 3
- Link: https://github.com/mkhanuser23-netizen/Autrix-OS-/releases/latest/download/autrix.apk
- Download: yes, `autrix.apk`, 2097474 bytes, SHA-256 matches (tapped: Use without an account, Download anyway)
- Install: yes, through Android's installer, opened from Chrome's Open button (tapped: Install)
- Starts: yes (versionName=0.4.0) from the installer's Open button, on screen, no crash

## Attempt 4
- Link: https://github.com/mkhanuser23-netizen/Autrix-OS-/releases/download/latest-test-build/autrix-test.apk
- Download: yes, `autrix-test.apk`, 2097474 bytes, SHA-256 matches (tapped: Use without an account, Download anyway)
- Install: yes, through Android's installer, opened from Chrome's Open button (tapped: Install)
- Starts: yes (versionName=0.4.0) from the installer's Open button, on screen, no crash

## Attempt 5
- Link: https://github.com/mkhanuser23-netizen/Autrix-OS-/releases/latest/download/autrix.apk
- Download: yes, `autrix.apk`, 2097474 bytes, SHA-256 matches (tapped: Use without an account, Download anyway)
- Install: yes, through Android's installer, opened from Chrome's Open button (tapped: Install, More details, Scan app, Install). Play Protect said: Google Play Protect | App scan recommended | AUTRIX | Play Protect hasn’t seen this app before. To protect your device and data, send this app to Google for a security scan. | More details / Google Play Protect | App scan recommended | AUTRIX | Play Protect hasn’t seen this app before. To protect your device and data, send this app to Google for a security scan. | The scan may take a little while. You’ll see results on this screen. How Play Protect works&#10;&#10;Install without scanning
- Starts: yes (versionName=0.4.0) from the installer's Open button, on screen, no crash

## Update from inside AUTRIX
- Installed an older-numbered copy: versionName=0.0.1
- AUTRIX found the new release by itself: Update chip shown
- Steps: Download and install, Allow from this source, installer: Update
- Updated itself to 0.4.0 from the release page and started: **yes**

## Result
- 5 of 5 attempts downloaded, installed and started.
Result: PASS
