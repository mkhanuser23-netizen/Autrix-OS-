#!/usr/bin/env bash
# Runs inside GitHub Actions on an emulated landscape head unit. Read-only: no car settings exist here.
# Writes docs/emulator-report/ (REPORT.md, screenshots, raw dumps) and the measured startup profile.
set -uo pipefail
PKG=com.autrix.launcher
OUT=docs/emulator-report
rm -rf "$OUT"; mkdir -p "$OUT"
R="$OUT/REPORT.md"
fail=0
note() { echo "$*" | tee -a "$R"; }

tap_text() { # tap the first on-screen element whose text is exactly $1
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb pull -q /sdcard/ui.xml "$OUT/ui.xml" >/dev/null 2>&1
  python3 - "$1" "$OUT/ui.xml" <<'PY' | { read -r x y && adb shell input tap "$x" "$y"; }
import re,sys
t,p=sys.argv[1],sys.argv[2]
for m in re.finditer(r'<node [^>]*?text="([^"]*)"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',open(p).read()):
    if m.group(1)==t:
        a,b,c,d=map(int,m.groups()[1:]); print((a+c)//2,(b+d)//2); break
PY
}

note "# AUTRIX emulator report"
note ""
note "Commit \`${GITHUB_SHA:-local}\`. Emulated head unit: Android $(adb shell getprop ro.build.version.release | tr -d '\r'), $(adb shell wm size | tr -d '\r' | sed 's/Physical size: //'), density $(adb shell wm density | tr -d '\r' | sed 's/Physical density: //')."
note "An emulator is not a real head unit: timings here are a guide, not a promise."
note ""

note "## Install"
if adb install -r app/build/outputs/apk/debug/app-debug.apk >/dev/null; then note "- Installed: yes"; else note "- Installed: **NO**"; fail=1; fi
adb shell pm grant $PKG android.permission.ACCESS_FINE_LOCATION 2>/dev/null || true
adb emu geo fix 55.2708 25.2048 >/dev/null 2>&1 || true   # emulator test position (Dubai), only for this check
adb shell settings put system accelerometer_rotation 0
adb shell settings put system user_rotation 1   # landscape
adb logcat -c

note ""; note "## Startup"
adb shell am force-stop $PKG
START=$(adb shell am start -W -n $PKG/com.autrix.MainActivity | tr -d '\r')
note "- Cold start: $(echo "$START" | grep -o 'TotalTime: [0-9]*' | sed 's/TotalTime: //') ms"
sleep 6
adb exec-out screencap -p > "$OUT/home-landscape.png"

note ""; note "## Every screen, tapped through the dock"
adb shell dumpsys gfxinfo $PKG reset >/dev/null
for s in Nav Media Vehicle Assistant Weather Apps Systems Home; do
  tap_text "$s"; sleep 3
  adb exec-out screencap -p > "$OUT/screen-$(echo $s | tr A-Z a-z).png"
  note "- $s: opened"
done
adb shell dumpsys gfxinfo $PKG > "$OUT/frames.txt"
note ""; note "## Smoothness while moving between screens"
grep -E "Total frames rendered|Janky frames|50th percentile|90th percentile|99th percentile" "$OUT/frames.txt" | sed 's/^/- /' | tee -a "$R"

note ""; note "## Portrait"
adb shell settings put system user_rotation 0; sleep 4
adb exec-out screencap -p > "$OUT/home-portrait.png"
note "- Rotated to portrait: screenshot saved"
adb shell settings put system user_rotation 1; sleep 3

note ""; note "## Memory"
adb shell dumpsys meminfo $PKG > "$OUT/memory.txt"
note "- $(grep -E 'TOTAL PSS|TOTAL:' "$OUT/memory.txt" | head -1 | tr -s ' ')"

note ""; note "## Accessibility (home screen)"
adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb pull -q /sdcard/ui.xml "$OUT/accessibility-tree.xml" >/dev/null 2>&1
UNL=$(python3 - "$OUT/accessibility-tree.xml" <<'PY'
import re,sys
s=open(sys.argv[1]).read()
nodes=re.findall(r'<node ([^>]*)>',s)
print(sum(1 for n in nodes if 'clickable="true"' in n and 'text=""' in n and 'content-desc=""' in n))
PY
)
note "- Tappable elements Android sees with no text or label: $UNL (Compose buttons often carry their label on a child; the JVM tests check this precisely)"

note ""; note "## Crashes"
if adb logcat -d | grep -A20 "FATAL EXCEPTION" | grep -q "$PKG"; then
  note "- **Crash found**, see crash.txt"; adb logcat -d | grep -A40 "FATAL EXCEPTION" > "$OUT/crash.txt"; fail=1
else note "- None"; fi
adb shell pidof $PKG >/dev/null && note "- Still running at the end: yes" || { note "- Still running at the end: **NO**"; fail=1; }

note ""; note "## Startup profile and benchmarks"
ARGS=-Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.suppressErrors=EMULATOR,LOW-BATTERY,UNLOCKED
if ./gradlew :app:generateReleaseBaselineProfile $ARGS > "$OUT/profile.log" 2>&1; then
  note "- Measured startup profile: generated ($(wc -l < app/src/release/generated/baselineProfiles/baseline-prof.txt 2>/dev/null || echo 0) rules)"
  mkdir -p "$OUT/profile"; cp -r app/src/release/generated "$OUT/profile/" 2>/dev/null || true
else note "- Measured startup profile: failed, see profile.log"; fi
if ./gradlew :baselineprofile:connectedBenchmarkReleaseAndroidTest $ARGS > "$OUT/benchmark.log" 2>&1; then
  note "- Benchmarks: ran"
else note "- Benchmarks: failed, see benchmark.log"; fi
find baselineprofile/build -name "*benchmarkData.json" -exec cp {} "$OUT/" \; 2>/dev/null
python3 - "$OUT" <<'PY' | tee -a "$R"
import json,glob,sys
for p in glob.glob(sys.argv[1]+"/*benchmarkData.json"):
    for b in json.load(open(p)).get("benchmarks",[]):
        for k,v in b.get("metrics",{}).items():
            print(f"- {b['name']} · {k}: median {v.get('median',0):.1f}, min {v.get('minimum',0):.1f}, max {v.get('maximum',0):.1f}")
        for k,v in b.get("sampledMetrics",{}).items():
            print(f"- {b['name']} · {k}: p50 {v.get('P50',0):.1f}, p90 {v.get('P90',0):.1f}, p99 {v.get('P99',0):.1f}")
PY
rm -f "$OUT/ui.xml"
note ""; note "Result: $([ $fail = 0 ] && echo PASS || echo FAIL)"
exit $fail
