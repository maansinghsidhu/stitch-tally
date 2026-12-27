#!/usr/bin/env bash
set -euo pipefail
mkdir -p maestro-artifacts/buttons maestro-artifacts/i18n

echo "Installing Maestro CLI..."
curl -Ls "https://get.maestro.mobile.dev" | bash
export PATH="$HOME/.maestro/bin:$PATH"
maestro --version

APP_ID="io.appfactory.stitchtally"
APK=$(find app/build/outputs/apk/foss/debug -name "*.apk" | head -n 1)
echo "Installing $APK (package: $APP_ID)..."
adb install -r "$APK"

# Ensure emulator screen is awake and unlocked (especially on AVD cache restore)
adb shell settings put secure show_first_crash_dialog 0 || true
adb shell settings put global anr_show_background 0 || true
adb shell input keyevent 224 || true
adb shell wm dismiss-keyguard || true
adb shell input keyevent 82 || true
adb shell settings put global window_animation_scale 0 || true
adb shell settings put global transition_animation_scale 0 || true
adb shell settings put global animator_duration_scale 0 || true
adb shell am start -W -n "$APP_ID/.MainActivity" || true
sleep 4
adb shell uiautomator dump /sdcard/uidump.xml >/dev/null 2>&1 || true
if adb shell cat /sdcard/uidump.xml 2>/dev/null | grep -qi "isn't responding"; then
  echo "Dismissing OS ANR dialog before Maestro..."
  COORDS=$(adb shell cat /sdcard/uidump.xml | python3 -c '
import re, sys
xml = sys.stdin.read()
m = re.search(r"text=\"Close app\"[^>]*bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]\"", xml)
if m:
    x1, y1, x2, y2 = map(int, m.groups())
    print(f"{(x1+x2)//2} {(y1+y2)//2}")
' || true)
  if [ -n "$COORDS" ]; then
    adb shell input tap $COORDS
    sleep 2
  fi
fi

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
  echo "::error::No .maestro/*.yaml flows found!"
  MAESTRO_EXIT=1
fi

adb exec-out screencap -p > maestro-artifacts/final-screen.png || true
adb shell pkill -2 screenrecord || true
wait "$REC_PID" || true
sleep 2
adb pull /sdcard/maestro-run.mp4 maestro-artifacts/maestro-run.mp4 || true

# Collect Maestro screenshots from CWD, debug-output, or ~/.maestro/tests into maestro-artifacts/buttons/
find . "$HOME/.maestro" -name "btn_*.png" -exec cp -f {} maestro-artifacts/buttons/ \; 2>/dev/null || true
find . -maxdepth 1 -name "*.png" -exec mv -f {} maestro-artifacts/buttons/ \; 2>/dev/null || true
echo "Collected button screenshots:"
ls -la maestro-artifacts/buttons/ || true

# 13-Language Real Emulator Screenshot Sweep
if [ "$MAESTRO_EXIT" -eq 0 ]; then
  echo "=== Running 13-Language Visual Audit Sweep ==="
  adb shell pm clear "$APP_ID" || true
  LOCALES=(en es pt-BR fr de it ja ko zh-CN hi id tr ar)
  for LOCALE in "${LOCALES[@]}"; do
    echo "--- Capturing locale: $LOCALE ---"
    adb shell am force-stop "$APP_ID" || true
    adb shell cmd locale set-app-locales "$APP_ID" --locales "$LOCALE"
    adb shell am start -W -n "$APP_ID/.MainActivity"
    sleep 2.5
    adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_01_home.png"

    adb shell am start -W -f 0x20000000 -n "$APP_ID/.MainActivity" --es "${APP_ID}.EXTRA_START_TAB" "tools"
    sleep 2.0
    adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_02_tools.png"

    adb shell am start -W -f 0x20000000 -n "$APP_ID/.MainActivity" --es "${APP_ID}.EXTRA_START_TAB" "settings"
    sleep 2.0
    adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_03_settings.png"
  done
  # Reset app locale back to system default
  adb shell cmd locale set-app-locales "$APP_ID" --locales "" || true
fi

# Generate contact sheets using Python Pillow (while preserving all individual PNGs)
if ! python3 -c "import PIL" 2>/dev/null; then
  python3 -m pip install --quiet pillow || (sudo apt-get update -qq && sudo apt-get install -y -qq python3-pil) || true
fi

python3 - << 'PYEOF'
from pathlib import Path
try:
    from PIL import Image, ImageDraw
except ImportError as exc:
    print(f"Skipping contact sheet generation (Pillow unavailable): {exc}")
    raise SystemExit(0)

def make_contact_sheet(paths, out_path, cols=5, thumb_w=320, thumb_h=680):
    paths = sorted(paths)
    if not paths:
        print(f"No images for {out_path}")
        return
    rows = (len(paths) + cols - 1) // cols
    pad = 16
    label_h = 28
    sheet = Image.new("RGB", (cols * (thumb_w + pad) + pad, rows * (thumb_h + label_h + pad) + pad), (24, 24, 28))
    draw = ImageDraw.Draw(sheet)
    for idx, p in enumerate(paths):
        r, c = divmod(idx, cols)
        x = pad + c * (thumb_w + pad)
        y = pad + r * (thumb_h + label_h + pad)
        with Image.open(p) as im:
            im = im.convert("RGB")
            im.thumbnail((thumb_w, thumb_h))
            sheet.paste(im, (x, y))
        draw.text((x + 4, y + thumb_h + 4), p.stem[:40], fill=(240, 240, 240))
    sheet.save(out_path)
    print(f"Saved contact sheet: {out_path} ({len(paths)} images)")

make_contact_sheet(list(Path("maestro-artifacts/buttons").glob("*.png")), Path("maestro-artifacts/buttons_contact_sheet.png"), cols=6)
make_contact_sheet(list(Path("maestro-artifacts/i18n").glob("*_01_home.png")), Path("maestro-artifacts/i18n_contact_sheet.png"), cols=5)
make_contact_sheet(list(Path("maestro-artifacts/i18n").glob("*.png")), Path("maestro-artifacts/i18n_all_screens_contact_sheet.png"), cols=6)
PYEOF

# Capture full logcat and assert zero fatal crashes for our app package
adb logcat -d > maestro-artifacts/logcat.txt || true
CRASH_HITS=$(grep -E "FATAL EXCEPTION|Process: $APP_ID|ANR in $APP_ID" maestro-artifacts/logcat.txt || true)
if echo "$CRASH_HITS" | grep -q "$APP_ID"; then
  echo "::error::Logcat 0-crash assertion FAILED for $APP_ID!"
  grep -A 25 -E "FATAL EXCEPTION|ANR in $APP_ID" maestro-artifacts/logcat.txt | head -n 80
  exit 1
fi
echo "PASS: Logcat 0-crash assertion verified for $APP_ID."

exit $MAESTRO_EXIT
