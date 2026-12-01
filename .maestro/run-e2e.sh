#!/usr/bin/env bash
set -euo pipefail
mkdir -p maestro-artifacts

echo "Installing Maestro CLI..."
curl -Ls "https://get.maestro.mobile.dev" | bash
export PATH="$HOME/.maestro/bin:$PATH"
maestro --version

APK=$(find app/build/outputs/apk/foss/debug -name "*.apk" | head -n 1)
echo "Installing $APK..."
adb install -r "$APK"

# Ensure emulator screen is awake and unlocked (especially on AVD cache restore)
adb shell input keyevent 224 || true
adb shell wm dismiss-keyguard || true
adb shell input keyevent 82 || true
adb shell settings put global window_animation_scale 0 || true
adb shell settings put global transition_animation_scale 0 || true
adb shell settings put global animator_duration_scale 0 || true

# Clear logcat buffer before E2E run for strict 0-crash assertion
adb logcat -c

# Start background screen recording (max 180s) for PR visual review
adb shell screenrecord --time-limit 180 /sdcard/maestro-run.mp4 &
REC_PID=$!

MAESTRO_EXIT=0
if [ -d ".maestro" ] && [ -n "$(find .maestro -maxdepth 1 \( -name '*.yaml' -o -name '*.yml' \))" ]; then
  maestro test .maestro/ \
    --format junit \
    --output maestro-artifacts/maestro-report.xml \
    --debug-output maestro-artifacts/debug || MAESTRO_EXIT=$?
else
  echo "::error::No .maestro/*.yaml flows found! PR #2 requires 3 Maestro E2E flows."
  MAESTRO_EXIT=1
fi

adb exec-out screencap -p > maestro-artifacts/final-screen.png || true
adb shell pkill -2 screenrecord || true
wait "$REC_PID" || true
sleep 2
adb pull /sdcard/maestro-run.mp4 maestro-artifacts/maestro-run.mp4 || true

# Copy Maestro screenshots into maestro-artifacts/ for easy inspection
cp -f ./*.png maestro-artifacts/ 2>/dev/null || true

# Capture full logcat and assert zero fatal crashes for our app package
adb logcat -d > maestro-artifacts/logcat.txt || true
CRASH_HITS=$(grep -E "FATAL EXCEPTION|Process: io.appfactory.stitchtally|ANR in io.appfactory.stitchtally" maestro-artifacts/logcat.txt || true)
if echo "$CRASH_HITS" | grep -q "io.appfactory.stitchtally"; then
  echo "::error::Logcat 0-crash assertion FAILED for io.appfactory.stitchtally!"
  grep -A 25 -E "FATAL EXCEPTION|ANR in io.appfactory.stitchtally" maestro-artifacts/logcat.txt | head -n 80
  exit 1
fi
echo "PASS: Logcat 0-crash assertion verified for io.appfactory.stitchtally."

exit $MAESTRO_EXIT
