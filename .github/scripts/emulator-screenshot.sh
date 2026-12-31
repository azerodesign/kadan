#!/usr/bin/env bash
# Emulator smoke test Kadan (test harness 2026-12-23).
# Dijalankan DI DALAM android-emulator-runner (emulator sudah booted):
# install APK debug -> launch -> screenshot onboarding/home -> coba
# masuk Knote -> screenshot. Screenshot di-upload sebagai artefak CI.
# Tap berbasis teks uiautomator (bukan koordinat tebak) dan bersifat
# best-effort: yang wajib lolos cuma install + launch + app di foreground.
set -u
mkdir -p emulator-screenshots
PKG="com.azerostudio.kadan"
APK="app/build/outputs/apk/debug/app-debug.apk"

echo "== install =="
adb install -r "$APK" || exit 1

echo "== launch =="
adb shell am start -W -n "$PKG/.MainActivity" || exit 1
APP_PID="$(adb shell pidof "$PKG" | tr -d '\r')"
echo "launch PID: ${APP_PID:-none}"
sleep 8
echo "PID after startup settle: $(adb shell pidof "$PKG" | tr -d '\r')"
adb shell dumpsys activity activities | grep -E -m 8 "$PKG|mResumedActivity|topResumedActivity" || true
adb exec-out screencap -p > emulator-screenshots/01-launch.png

# Tap teks pertama yang cocok (mis. "Nanti saja"/"Lanjut" di onboarding,
# lalu "Knote" di home). Gagal menemukan teks = lanjut saja.
tap_text() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || return 1
  adb pull /sdcard/ui.xml /tmp/ui.xml >/dev/null 2>&1 || return 1
  python3 - "$@" <<'PY'
import re, subprocess, sys
xml = open("/tmp/ui.xml", encoding="utf-8", errors="replace").read()
# Android may serialize the flame as a numeric character reference.
import html
xml = re.sub(r"&#(?:x[0-9a-fA-F]+|[0-9]+);", lambda m: html.unescape(m.group()), xml)
for needle in sys.argv[1:]:
    # Exact text saja: substring pernah kena kata "lanjut" di paragraf
    # onboarding (tap no-op, screenshot home = onboarding lagi).
    m = re.search(
        r'(?:text|content-desc)="' + re.escape(needle) + r'"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',
        xml, re.IGNORECASE)
    if m:
        x = (int(m.group(1)) + int(m.group(3))) // 2
        y = (int(m.group(2)) + int(m.group(4))) // 2
        print(f"tap '{needle}' di {x},{y}")
        subprocess.run(["adb", "shell", "input", "tap", str(x), str(y)])
        sys.exit(0)
print("teks tidak ditemukan:", sys.argv[1:])
sys.exit(1)
PY
}

echo "== lewati onboarding (best-effort) =="
# Tombol Lanjut di bawah fold (onboarding bisa di-scroll): swipe dulu.
for i in 1 2 3; do
  if tap_text "Lewati" "Nanti saja" "Lanjut" "Mulai"; then break; fi
  adb shell input swipe 720 2000 720 700 300
  sleep 1
done
sleep 4
# Dialog catatan rilis ("Mulai pakai Kadan") muncul di atas Home.
if tap_text "Mulai pakai Kadan"; then sleep 3; fi
# Each feature may show its own first-use spotlight. Close only that
# overlay before capturing the feature, never skip the signed tour tests.
close_tour() {
  if tap_text "Lewati"; then sleep 2; fi
}
close_tour
adb exec-out screencap -p > emulator-screenshots/02-home.png

# Only the opt-in source harness exposes the unfinished account flow.
if [ "${VERIFY_IDENTITY_ENTRY:-}" = true ]; then
  tap_text "Pengaturan" || exit 1
  sleep 2
  tap_text "Akun" || exit 1
  sleep 2
  adb exec-out screencap -p > emulator-screenshots/identity-login.png
  tap_text "Buat akun" || exit 1
  sleep 1
  adb shell uiautomator dump /sdcard/identity.xml >/dev/null || exit 1
  adb exec-out cat /sdcard/identity.xml | grep -q 'Buat akun · Kirim kode' || exit 1
  adb exec-out screencap -p > emulator-screenshots/identity-register.png
  tap_text "Kembali" || exit 1
  sleep 2
  adb shell input keyevent 4
  sleep 2
fi

# Open before the pager tour while Home is still the active page.
if tap_text " 0 hari ›" "0 hari ›" "🔥 0 hari ›" "0 hari"; then
  sleep 3
  close_tour
  adb shell uiautomator dump /sdcard/streak.xml >/dev/null
  if adb exec-out cat /sdcard/streak.xml | grep -q 'text="Streaks"'; then
    adb exec-out screencap -p > emulator-screenshots/08-streaks.png
    adb shell input keyevent 4
    sleep 2
  fi
fi

echo "== swipe Tasks -> Calendar -> Knote (best-effort) =="
adb shell input swipe 1250 1200 200 1200 500; sleep 3
close_tour
adb exec-out screencap -p > emulator-screenshots/04-swipe-tasks.png
adb shell input swipe 1250 1200 200 1200 500; sleep 3
close_tour
adb exec-out screencap -p > emulator-screenshots/05-swipe-calendar.png
adb shell input swipe 1250 1200 200 1200 500; sleep 3
close_tour
adb exec-out screencap -p > emulator-screenshots/06-swipe-knote.png
adb shell input swipe 1250 1200 200 1200 500; sleep 3
close_tour
adb exec-out screencap -p > emulator-screenshots/07-swipe-session.png
# Balik ke Home.
for i in 1 2 3 4; do adb shell input swipe 200 1200 1250 1200 500; sleep 2; done
echo "== verifikasi foreground =="
adb shell dumpsys window windows > /tmp/windows.txt 2>&1 || true
grep -m1 -i "mCurrentFocus\|mFocusedApp" /tmp/windows.txt || true
if grep -qi "$PKG" /tmp/windows.txt; then
  echo "OK: $PKG ada di window stack"
else
  echo "GAGAL: $PKG tidak ditemukan di dumpsys window"
  adb logcat -d -t 200 > emulator-screenshots/logcat.txt || true
  echo "== Android runtime errors =="
  adb logcat -d -b crash || true
  if [ -n "$APP_PID" ]; then adb logcat -d -b all --pid="$APP_PID" || true; fi
  adb logcat -d -b all -t 2000 | grep -Ei 'com\.azerostudio\.kadan|MainActivity|FATAL EXCEPTION|am_crash|fatal signal|AndroidRuntime' | tail -n 150 || true
  adb logcat -d -t 500 | tail -n 160 || true
  echo "== activity state =="
  adb shell dumpsys activity activities | tail -n 100 || true
  adb shell dumpsys package "$PKG" | grep -E 'versionName=|versionCode=|stopped=|enabled=' | head -n 20 || true
  echo "== package process =="
  adb shell pidof "$PKG" || true
  exit 1
fi
ls -lh emulator-screenshots/
