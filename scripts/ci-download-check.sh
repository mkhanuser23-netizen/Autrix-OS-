#!/usr/bin/env bash
# Runs inside GitHub Actions on an emulator with Google Play (so Play Protect is present).
# Does what a person does on a head unit, five times: open the public download link in Chrome,
# download the APK, open it, install it through Android's installer, start AUTRIX, then remove it.
# Writes docs/download-report/ (REPORT.md and a screenshot of each step).
set -uo pipefail
PKG=com.autrix.launcher
OUT=docs/download-report
rm -rf "$OUT"; mkdir -p "$OUT"
R="$OUT/REPORT.md"
UI="$OUT/.ui.xml"
fail=0
note() { echo "$*" | tee -a "$R"; }
dump_ui() { adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb pull -q /sdcard/ui.xml "$UI" >/dev/null 2>&1 || : > "$UI"; }
texts() { python3 - "$UI" <<'EOF'
import re, sys
xml = open(sys.argv[1], encoding="utf-8", errors="ignore").read()
print(" | ".join(t for t in re.findall(r' text="([^"]+)"', xml)))
EOF
}
tap_any() { # tap the first of the given labels that is on screen; prints the label it tapped
  local l xy
  for l in "$@"; do
    xy=$(python3 scripts/ci-tap.py "$UI" "$l" 2>/dev/null) && { adb shell input tap $xy; echo "$l"; return 0; }
  done; return 1
}
shot() { adb exec-out screencap -p > "$OUT/$1.png"; }

URLS=(
  "https://github.com/${GITHUB_REPOSITORY}/releases/latest/download/autrix.apk"
  "https://github.com/${GITHUB_REPOSITORY}/releases/download/latest-test-build/autrix-test.apk"
)
EXPECT=app/build/outputs/apk/sideload/app-sideload.apk
WANT_SHA=$(sha256sum "$EXPECT" | cut -d' ' -f1); WANT_SIZE=$(stat -c %s "$EXPECT")

note "# AUTRIX download and install check"
note ""
note "Commit \`${GITHUB_SHA:-local}\`. Emulator: Android $(adb shell getprop ro.build.version.release | tr -d '\r') with Google Play and Play Protect, Chrome $(adb shell dumpsys package com.android.chrome | grep -m1 versionName | tr -d '\r ' | sed 's/versionName=//')."
note "Each attempt: open the link in Chrome, download, tap Open, install with Android's installer, start AUTRIX, uninstall."
note "Expected file: $WANT_SIZE bytes, SHA-256 \`$WANT_SHA\` (the APK this commit built)."
note "An emulator with no Google account is not a real head unit: Play Protect's cloud checks may differ on a signed-in device."
note ""

adb shell settings put global package_verifier_enable 1 2>/dev/null || true
adb shell settings put global verifier_verify_adb_installs 1 2>/dev/null || true
adb shell appops set com.android.chrome REQUEST_INSTALL_PACKAGES allow 2>/dev/null || true
adb shell pm grant com.android.chrome android.permission.POST_NOTIFICATIONS 2>/dev/null || true

passed=0
for i in 1 2 3 4 5; do
  url=${URLS[$(( (i - 1) % 2 ))]}
  note "## Attempt $i"
  note "- Link: $url"
  adb uninstall $PKG >/dev/null 2>&1 || true
  adb shell 'rm -f /sdcard/Download/autrix*' 2>/dev/null || true
  adb shell pm clear com.android.chrome >/dev/null 2>&1 || true
  adb shell appops set com.android.chrome REQUEST_INSTALL_PACKAGES allow 2>/dev/null || true
  adb shell pm grant com.android.chrome android.permission.POST_NOTIFICATIONS 2>/dev/null || true
  adb shell input keyevent KEYCODE_HOME
  adb shell am start -a android.intent.action.VIEW -d "$url" com.android.chrome >/dev/null 2>&1
  # Download: get past Chrome's first-run screens and its "this type of file can harm" question.
  got=""; seen=""
  for t in $(seq 1 60); do
    sleep 3
    f=$(adb shell 'ls /sdcard/Download/ 2>/dev/null' | tr -d '\r' | grep -m1 '^autrix.*\.apk$' || true)
    if [ -n "$f" ] && [ "$(adb shell stat -c %s "/sdcard/Download/$f" 2>/dev/null | tr -d '\r')" = "$WANT_SIZE" ]; then got=$f; break; fi
    # Chrome sometimes starts to its home screen after a reset: ask it again to open the link
    if [ $((t % 8)) = 0 ] && ! adb shell dumpsys activity activities | grep -m1 -i resumedactivity | grep -q chrome; then
      adb shell am start -a android.intent.action.VIEW -d "$url" com.android.chrome >/dev/null 2>&1
    fi
    dump_ui
    tapped=$(tap_any "Use without an account" "Accept & continue" "No thanks" "No, thanks" "Got it" "Continue" \
      "Download anyway" "Keep" "Download" "Download again" "Create new file" "Allow") && seen="$seen, $tapped"
  done
  shot "attempt$i-1-downloaded"
  if [ -z "$got" ]; then
    note "- Download: **failed** (screen: $(texts | cut -c1-300))"; fail=1; note ""; continue
  fi
  sha=$(adb shell sha256sum "/sdcard/Download/$got" | cut -d' ' -f1 | tr -d '\r')
  if [ "$sha" = "$WANT_SHA" ]; then note "- Download: yes, \`$got\`, $WANT_SIZE bytes, SHA-256 matches${seen:+ (tapped: ${seen#, })}"
  else note "- Download: **wrong file** (SHA-256 $sha)"; fail=1; note ""; continue; fi

  # Install the way a person does: Open from Chrome, then Android's installer.
  how="Chrome's Open button"; said=""; taps=""
  from_downloads() {
    how="Downloads folder"
    id=$(adb shell content query --uri content://media/external/downloads --projection _id:_display_name 2>/dev/null \
      | tr -d '\r' | grep "_display_name=$got" | sed -n 's/.*_id=\([0-9]*\).*/\1/p' | head -1)
    [ -n "$id" ] && adb shell am start -a android.intent.action.VIEW -t application/vnd.android.package-archive \
      -d "content://media/external/downloads/$id" --grant-read-uri-permission >/dev/null 2>&1
  }
  dump_ui
  # Chrome can ask again about a download it already finished: say no and open the file instead.
  case "$(texts)" in *"File might be harmful"*) tap_any "Cancel" >/dev/null; sleep 1; from_downloads;; *) tap_any "Open" >/dev/null || from_downloads;; esac
  for t in $(seq 1 40); do
    sleep 3
    dump_ui; s=$(texts)
    case "$s" in *"App installed"*) break;; esac
    case "$s" in *Protect*|*harmful*|*lock*|*nsafe*|*scan*|*Scan*) case "$said" in *"$s"*) ;; *) said="$said / $s";; esac;; esac
    [ "$t" = 2 ] && shot "attempt$i-2-installer"
    # Play Protect's "App scan recommended" box is taller than a 720-pixel screen: its buttons are
    # below the fold, so scroll it first, as a person would.
    case "$s" in *"App scan recommended"*|*"looks safe"*) shot "attempt$i-2-play-protect-$t";; esac
    # Chrome can drift into its own download settings or an empty Downloads list: leave, open the file directly
    case "$s" in *"Download location"*) adb shell input keyevent KEYCODE_BACK; continue;; esac
    case "$s" in *"Files that you download appear here"*) adb shell input keyevent KEYCODE_BACK; sleep 1; from_downloads; continue;; esac
    labels=("Install without scanning" "Install anyway" "Install" "Update" "Continue" "Scan app" "More details" "OK" "$got")
    case "$s" in *"unknown apps"*|*"not allowed"*|*"isn't allowed"*) labels+=("Settings");; esac
    if ! b=$(tap_any "${labels[@]}"); then
      adb shell input swipe 640 560 640 120 400; sleep 1; dump_ui   # its buttons may be below the fold
      b=$(tap_any "${labels[@]}") || b=""
    fi
    [ -n "$b" ] && taps="$taps, $b"
    # "Allow from this source" switch, if Android sent us to settings
    dump_ui; tap_any "Allow from this source" >/dev/null && adb shell input keyevent KEYCODE_BACK || true
  done
  if adb shell pm path $PKG >/dev/null 2>&1; then
    note "- Install: yes, through Android's installer, opened from $how${taps:+ (tapped: ${taps#, })}${said:+. Play Protect said: ${said# / }}"
  else
    note "- Install: **failed** from $how (screen: $(texts | cut -c1-300))${said:+. Play Protect said: ${said# / }}"
    shot "attempt$i-2-install-failed"; fail=1; note ""; continue
  fi
  vc=$(adb shell dumpsys package $PKG | grep -m1 -o 'versionName=[^ ]*' | tr -d '\r')
  adb logcat -c; adb logcat -b crash -c 2>/dev/null
  # Start it the way a person does: "Open" on Android's "App installed" box
  dump_ui; opened="the installer's Open button"
  tap_any "Open" >/dev/null || { opened="the app list"; adb shell am start -n $PKG/com.autrix.MainActivity >/dev/null 2>&1; }
  sleep 10
  shot "attempt$i-3-running"
  if adb shell dumpsys activity activities | grep -i resumedactivity | grep -q $PKG && adb shell pidof $PKG >/dev/null \
     && ! adb logcat -d -b crash,main | grep -A2 "FATAL EXCEPTION" | grep -q "Process: $PKG"; then
    note "- Starts: yes ($vc) from $opened, on screen, no crash"; passed=$((passed + 1))
  else note "- Starts: **no** or crashed"; fail=1; fi
  adb shell am force-stop $PKG
  note ""
done

# ---- Update from inside AUTRIX: an older-numbered copy finds the release and updates itself ----
NEW=$(sed -n 's/.*versionName = .*"\([0-9.]*\)".*/\1/p' app/build.gradle.kts)
upd=0
resumed() { adb shell dumpsys activity activities | grep -m1 -i resumedactivity | tr -d '\r'; }
note "## Update from inside AUTRIX"
if [ -f old/autrix-0.0.1.apk ]; then
  adb uninstall $PKG >/dev/null 2>&1 || true
  adb install old/autrix-0.0.1.apk >/dev/null && note "- Installed an older-numbered copy: $(adb shell dumpsys package $PKG | grep -m1 -o 'versionName=[^ ]*' | tr -d '\r')"
  adb shell am start -n $PKG/com.autrix.MainActivity >/dev/null 2>&1; sleep 8
  dump_ui; tap_any "Driving" >/dev/null && sleep 2   # installing is offered only when Parked
  chip=""
  for t in $(seq 1 20); do dump_ui; if python3 scripts/ci-tap.py "$UI" "Update" >/dev/null; then chip=yes; break; fi; sleep 3; done
  shot "update-1-chip"
  if [ -n "$chip" ]; then
    note "- AUTRIX found the new release by itself: Update chip shown"
    tap_any "Update" >/dev/null; sleep 3
    asked=""; steps=""
    for t in $(seq 1 60); do
      v=$(adb shell dumpsys package $PKG | grep -m1 -o 'versionName=[^ ]*' | tr -d '\r')
      [ "$v" = "versionName=$NEW" ] && { upd=1; break; }
      dump_ui; s=$(texts); r=$(resumed)
      case "$r" in
        *ackageinstaller*|*Settings*|*settings*)
          case "$s" in *"Allow from this source"*) b=$(tap_any "Allow from this source") && { steps="$steps, $b"; sleep 1; adb shell input keyevent KEYCODE_BACK; }; continue;; esac
          case "$s" in *"App scan recommended"*|*"looks safe"*) shot "update-2-play-protect";; esac
          b=$(tap_any "Update" "Install" "Install anyway" "Install without scanning" "Scan app" "Continue" "OK") || { adb shell input swipe 640 560 640 120 400; sleep 1; dump_ui; b=$(tap_any "Update" "Install" "Scan app" "Install without scanning") || b=""; }
          [ -n "$b" ] && steps="$steps, installer: $b"; [ "$t" -lt 30 ] && shot "update-3-installer"
          ;;
        *$PKG*)
          b=$(tap_any "Allow installs" "Download and install") || { adb shell input swipe 640 450 640 300 300; sleep 1; dump_ui; b=$(tap_any "Allow installs" "Download and install") || b=""; }
          [ -n "$b" ] && steps="$steps, $b"
          ;;
        *) adb shell am start -n $PKG/com.autrix.MainActivity >/dev/null 2>&1 ;;
      esac
      sleep 3
    done
    note "- Steps: ${steps#, }"
    if [ $upd = 1 ]; then
      adb shell am start -n $PKG/com.autrix.MainActivity >/dev/null 2>&1; sleep 8; shot "update-4-done"
      if adb shell pidof $PKG >/dev/null; then note "- Updated itself to $NEW from the release page and started: **yes**"; else note "- Updated to $NEW but did not start"; upd=0; fi
    else note "- Update to $NEW: **did not finish** (screen: $(texts | cut -c1-200))"; shot "update-failed"; fi
  else note "- **No Update chip** after 60 s"; fi
else note "- Skipped: no older-numbered copy was built"; fi
[ $upd = 1 ] || fail=1
note ""

note "## Result"
note "- $passed of 5 attempts downloaded, installed and started."
[ $fail = 0 ] && note "Result: PASS" || note "Result: FAIL"
rm -f "$UI"
exit $fail
