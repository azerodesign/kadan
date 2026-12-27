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
adb shell am start -n "$PKG/.MainActivity" || exit 1
sleep 8
adb exec-out screencap -p > emulator-screenshots/01-launch.png

# Tap teks pertama yang cocok (mis. "Nanti saja"/"Lanjut" di onboarding,
# lalu "Knote" di home). Gagal menemukan teks = lanjut saja.
tap_text() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || return 1
  adb pull /sdcard/ui.xml /tmp/ui.xml >/dev/null 2>&1 || return 1
  python3 - "$@" <<'PY'
import re, subprocess, sys
xml = open("/tmp/ui.xml", encoding="utf-8", errors="replace").read()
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
for i in 1 2 3 4 5; do
  if tap_text "Nanti saja" "Lanjut" "Mulai"; then sleep 3; break; fi
  adb shell input swipe 720 2000 720 700 300
  sleep 2
done
sleep 4
# Dialog catatan rilis ("Mulai pakai Kadan") muncul di atas Home.
if tap_text "Mulai pakai Kadan"; then sleep 3; fi
adb exec-out screencap -p > emulator-screenshots/02-home.png

echo "== swipe pager 5 halaman (best-effort, bukti v3.2.1) =="
# Pager Compose butuh animator scale normal untuk settle sesudah fling;
# emulator-runner mematikannya (disable-animations) untuk stabilitas tap.
adb shell settings put global window_animation_scale 1.0
adb shell settings put global transition_animation_scale 1.0
adb shell settings put global animator_duration_scale 1.0
# Dari Home: geser kiri berurutan Tasks -> Calendar -> Knote -> Session.
# Swipe horizontal di tengah layar; pager mengikuti jari + snap.
for shot in 04-swipe-tasks 05-swipe-calendar 06-swipe-knote 07-swipe-session; do
  adb shell input swipe 1250 1280 150 1280 800
  sleep 3
  adb exec-out screencap -p > "emulator-screenshots/$shot.png"
done
# Kembali ke Home lewat navbar untuk screenshot Knote tap di bawah.
tap_text "Home" || true
sleep 2

echo "== buka Knote (best-effort) =="
if tap_text "Knote"; then
  sleep 4
  adb exec-out screencap -p > emulator-screenshots/03-knote.png
fi

echo "== verifikasi foreground =="
adb shell dumpsys window windows > /tmp/windows.txt 2>&1 || true
grep -m1 -i "mCurrentFocus\|mFocusedApp" /tmp/windows.txt || true
if grep -qi "$PKG" /tmp/windows.txt; then
  echo "OK: $PKG ada di window stack"
else
  echo "GAGAL: $PKG tidak ditemukan di dumpsys window"
  adb logcat -d -t 200 > emulator-screenshots/logcat.txt || true
  exit 1
fi
ls -lh emulator-screenshots/
