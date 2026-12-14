#!/usr/bin/env bash
set -euo pipefail
mkdir -p captures
capture() { adb exec-out screencap -p > "captures/$1.png"; }
trap 'capture last; adb logcat -d -t 400 > captures/log.txt' EXIT
adb shell wm size 1080x1920
adb shell wm density 420
adb shell settings put secure show_ime_with_hard_keyboard 1
adb install android/apk/debug/app-debug.apk
ime=dev.reflex.keyboard/.KeyboardService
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
dump
tap android.widget.EditText
sleep 7
capture keyboard
dump
tap q
sleep 1
dump
grep -q 'text="q"' captures/view.xml
adb shell input keyevent KEYCODE_DEL
adb shell input text 'git%sswitch%s-c%sreflex'
sleep 1
capture typing
dump
tap Settings
sleep 1
capture settings
