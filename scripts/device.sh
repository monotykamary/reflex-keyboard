#!/usr/bin/env bash
set -euo pipefail
mkdir -p captures
capture() { adb exec-out screencap -p > "captures/$1.png"; }
trap 'capture last; adb logcat -d -t 400 > captures/log.txt' EXIT
# Allow the launcher to settle before changing display metrics.
timeout 20 adb shell am wait-for-broadcast-idle || sleep 3
adb shell cmd uimode night no
adb shell wm size 1080x1920
adb shell wm density 420
adb shell settings put secure show_ime_with_hard_keyboard 1
adb install android/apk/debug/app-debug.apk
ime=dev.reflex.keyboard/.KeyboardService
for attempt in {1..30}; do
  if adb shell ime list -a -s | tr -d '\r' | grep -Fx "$ime"; then break; fi
  sleep 1
done
adb shell ime enable "$ime"
adb shell ime set "$ime"
adb shell am start -W -n dev.reflex.keyboard/.SetupActivity
sleep 3
capture setup
dump() {
  adb shell uiautomator dump /sdcard/view.xml >/dev/null
  adb exec-out cat /sdcard/view.xml > captures/view.xml
}
tap() {
  read -r x y < <(python3 - "$1" <<'PY'
import sys,re,xml.etree.ElementTree as E
for n in E.parse('captures/view.xml').iter('node'):
    if sys.argv[1] in [n.get(k) for k in ('class','content-desc','text')]:
        x,y,r,b=map(int,re.findall(r'\d+',n.get('bounds')))
        print((x+r)//2,(y+b)//2)
        break
PY
)
  adb shell input tap "$x" "$y"
}
for attempt in {1..8}; do
  dump
  if grep -q 'Pixel Launcher isn' captures/view.xml; then
    tap 'Close app'
  elif grep -q 'android.widget.EditText' captures/view.xml; then
    break
  fi
  sleep 2
done
tap android.widget.EditText
# UIAutomator exposes the editor window but not the IME WebView.
# Locate the number row before sending real taps on this emulator.
for attempt in {1..24}; do
  sleep 1
  capture keyboard
  if top=$(python3 - <<'PY'
from PIL import Image
im=Image.open("captures/keyboard.png").convert("RGB")
for y in range(1040,1650):
    if all(min(im.getpixel((x,y)))>245 for x in (45,157,260,370,480,600,704,811,920,1025)):
        print(y)
        break
else:
    raise SystemExit(1)
PY
  ); then break; fi
done
test -n "$top"
adb shell input tap 55 "$((top+180))"
sleep 1
dump
grep -q 'text="q"' captures/view.xml
adb shell input keyevent KEYCODE_DEL
adb shell input text 'git%sswitch%s-c%sreflex'
sleep 1
capture typing
adb shell input swipe 208 "$((top+539))" 148 "$((top+587))" 160
sleep 1
capture settings
adb shell am start -W -n dev.reflex.keyboard/.SettingsActivity
sleep 2
capture preferences
