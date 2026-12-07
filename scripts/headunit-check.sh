#!/usr/bin/env bash
# One-command check on a real head unit connected with adb (USB debugging or adb over Wi-Fi).
# Installs AUTRIX, opens it, measures frame times on the home screen, saves screenshots and the
# accessibility tree, and writes everything to headunit-report/. Read-only: changes no car settings.
set -euo pipefail
cd "$(dirname "$0")/.."
PKG=com.autrix.launcher
OUT=headunit-report; mkdir -p "$OUT"
APK="${1:-}"
if [ -z "$APK" ]; then
  if [ -n "${AUTRIX_KEYSTORE:-}" ]; then ./gradlew -q assembleRelease; APK=app/build/outputs/apk/release/app-release.apk
  else ./gradlew -q assembleDebug; APK=app/build/outputs/apk/debug/app-debug.apk; fi
fi
adb get-state >/dev/null || { echo "No head unit found. Connect it and enable USB debugging."; exit 1; }
{
  echo "Device: $(adb shell getprop ro.product.manufacturer | tr -d '\r') $(adb shell getprop ro.product.model | tr -d '\r')"
  echo "Android: $(adb shell getprop ro.build.version.release | tr -d '\r') (SDK $(adb shell getprop ro.build.version.sdk | tr -d '\r'))"
  echo "Low-RAM device: $(adb shell getprop ro.config.low_ram | tr -d '\r')"
  adb shell cat /proc/meminfo | head -1
  adb shell wm size; adb shell wm density
} > "$OUT/device.txt"
echo "Installing $APK"
adb install -r "$APK" > "$OUT/install.txt"
adb shell am force-stop $PKG
adb shell am start -W -n $PKG/com.autrix.MainActivity | tee "$OUT/startup.txt"
sleep 4
adb shell dumpsys gfxinfo $PKG reset >/dev/null
echo "Measuring the home screen for 20 s; touch the screen normally (switch panels, open media, return home)."
sleep 20
adb shell dumpsys gfxinfo $PKG > "$OUT/frames.txt"
adb shell dumpsys meminfo $PKG > "$OUT/memory.txt"
adb exec-out screencap -p > "$OUT/home.png"
adb shell uiautomator dump /sdcard/autrix-ui.xml >/dev/null && adb pull -q /sdcard/autrix-ui.xml "$OUT/accessibility-tree.xml"
echo
grep -E "Total frames rendered|Janky frames|50th percentile|90th percentile|99th percentile" "$OUT/frames.txt" || true
grep -E "TOTAL PSS|TOTAL:" "$OUT/memory.txt" | head -1 || true
grep -E "TotalTime" "$OUT/startup.txt" || true
echo "Report saved in $OUT/. Unlabelled buttons in the accessibility tree:"
grep -o '<node [^>]*clickable="true"[^>]*>' "$OUT/accessibility-tree.xml" | grep 'text="" ' | grep 'content-desc=""' | wc -l
