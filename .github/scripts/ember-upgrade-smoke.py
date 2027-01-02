"""Verify a signed upgrade on a disposable rootable Android CI emulator."""

from contextlib import closing
import datetime
import json
import os
import re
import sqlite3
import subprocess
import sys
import tempfile
import time
import xml.etree.ElementTree as ET
from zoneinfo import ZoneInfo
from pathlib import Path

PACKAGE = "com.azerostudio.kadan"
DATA = f"/data/user/0/{PACKAGE}"
ACTIVITY = f"{PACKAGE}/.MainActivity"
TITLE = "Ember upgrade fixture"
TABLES = ("tasks", "notes", "custom_categories")
REPORT = Path("upgrade-evidence")


def adb(*args, **kwargs):
    return subprocess.check_output(["adb", *args], timeout=65, **kwargs)


def shell(*args):
    return adb("shell", *args).decode().strip()


def bounds(node):
    x1, y1, x2, y2 = map(int, re.findall(r"\d+", node.attrib["bounds"]))
    return (x1 + x2) // 2, (y1 + y2) // 2


def find(text, tap=False, scroll=False, exact=False):
    for trial in range(18):
        try:
            shell("uiautomator", "dump", "/sdcard/kadan-ci.xml")
            tree = ET.fromstring(adb("exec-out", "cat", "/sdcard/kadan-ci.xml"))
            if any("Pixel Launcher isn" in n.get("text", "") for n in tree.iter("node")):
                button=next((n for n in tree.iter("node") if n.get("text")=="Wait"),None)
                if button is not None:
                    shell("input","tap",*map(str,bounds(button)))
                    time.sleep(2)
                    continue
            for node in tree.iter("node"):
                if any(
                    (text == node.get(attr, "")) if exact else (text in node.get(attr, ""))
                    for attr in ("text", "content-desc")
                ):
                    if tap:
                        shell("input", "tap", *map(str, bounds(node)))
                    return
            if scroll and trial in (1, 3, 5, 7, 9):
                shell("input", "swipe", "530", "1550", "530", "720", "358")
        except (subprocess.SubprocessError, ET.ParseError):
            pass
        time.sleep(2)
    raise AssertionError(f"Missing screen element: {text}")


def maybe_find(text, tap=False, exact=False, timeout=8):
    """Find an optional, version-dependent onboarding control."""
    deadline = time.monotonic() + timeout
    while time.monotonic() < deadline:
        try:
            shell("uiautomator", "dump", "/sdcard/kadan-ci.xml")
            tree = ET.fromstring(adb("exec-out", "cat", "/sdcard/kadan-ci.xml"))
            if any("Pixel Launcher isn" in n.get("text", "") for n in tree.iter("node")):
                button=next((n for n in tree.iter("node") if n.get("text")=="Wait"),None)
                if button is not None:
                    shell("input","tap",*map(str,bounds(button)))
                    time.sleep(2)
                    continue
            for node in tree.iter("node"):
                if any(
                    (text == node.get(attr, "")) if exact else (text in node.get(attr, ""))
                    for attr in ("text", "content-desc")
                ):
                    if tap:
                        shell("input", "tap", *map(str, bounds(node)))
                    return True
        except (subprocess.SubprocessError, ET.ParseError):
            pass
        time.sleep(1)
    return False


def launch():
    shell("am", "start", "-W", "-n", ACTIVITY)


def copy_database(directory):
    directory.mkdir()
    for suffix in ("", "-wal", "-shm"):
        source = f"{DATA}/databases/kadan.db{suffix}"
        if shell(f"if test -f {source}; then echo yes; fi") == "yes":
            adb("pull", source, str(directory / f"kadan.db{suffix}"))
    return directory / "kadan.db"


def snapshot(database):
    with closing(sqlite3.connect(database)) as db:
        return {
            "schema": db.execute("PRAGMA user_version").fetchone()[0],
            "rows": {table: db.execute(f"SELECT * FROM {table} ORDER BY id").fetchall() for table in TABLES},
        }


def seed(database):
    now = int(time.time() * 1000)
    day = (datetime.datetime.now(ZoneInfo("Asia/Jakarta")).date() - datetime.date(1970, 1, 1)).days
    with closing(sqlite3.connect(database)) as db, db:
        db.execute(
            """INSERT INTO tasks
            (title, category, notes, dueDate, dueTimeMinutes, isDone,
             isRecurring, createdAt, priority, recurrence, reminderOffsetMinutes)
            VALUES (?, ?, ?, ?, ?, 0, 1, ?, 2, 'harian', 15)""",
            (TITLE, "Ember fixture category", "Retain reminder and recurrence", day, 540, now),
        )
        # Baseline v3.2.2 sudah schema 8 (notes.attachments NOT NULL
        # tanpa default di DB fresh); baseline lama schema 7.
        cols = [r[1] for r in db.execute("PRAGMA table_info(notes)")]
        if "attachments" in cols:
            db.execute(
                """INSERT INTO notes
                (title, body, pinned, createdAt, updatedAt, colorIndex, label, icon,
                 archived, trashedAt, reminderAt, imagePath, attachments)
                VALUES (?, ?, 1, ?, ?, -1, '', '', 0, 0, 0, '', '')""",
                ("Ember fixture note", "Retain **Knote** content.", now, now),
            )
        else:
            db.execute(
                """INSERT INTO notes
                (title, body, pinned, createdAt, updatedAt, colorIndex, label, icon,
                 archived, trashedAt, reminderAt, imagePath)
                VALUES (?, ?, 1, ?, ?, -1, '', '', 0, 0, 0, '')""",
                ("Ember fixture note", "Retain **Knote** content.", now, now),
            )
        db.execute(
            "INSERT INTO custom_categories (label, icon, createdAt) VALUES (?, ?, ?)",
            ("Ember fixture category", "task", now),
        )
    with closing(sqlite3.connect(database)) as db:
        db.execute("PRAGMA journal_mode=DELETE")


def screenshot(name):
    (REPORT / f"{name}.png").write_bytes(adb("exec-out", "screencap", "-p"))


def apk_version_code(apk):
    """Read versionCode straight from the candidate APK with aapt."""
    import glob as _glob
    tools = sorted(_glob.glob(os.environ.get("ANDROID_HOME", "/usr/local/lib/android/sdk")
                              + "/build-tools/*/aapt"), key=lambda p: [int(x) for x in re.findall(r"\d+", p.split("/build-tools/")[-1].split("/")[0])])
    if not tools:
        raise AssertionError("aapt not found under $ANDROID_HOME/build-tools")
    out = subprocess.run([tools[-1], "dump", "badging", str(apk)],
                         capture_output=True, text=True, check=True).stdout
    match = re.search(r"versionCode='(\d+)'", out)
    assert match, f"versionCode missing from {apk}"
    return int(match.group(1))


def benchmark(code):
    samples = []
    for index in range(4):
        shell("am", "force-stop", PACKAGE)
        result = shell("am", "start", "-W", "-n", ACTIVITY)
        time.sleep(5)
        info = shell("dumpsys", "meminfo", PACKAGE)
        if index:
            samples.append(dict(startMs=int(re.search(r"TotalTime:\s*(\d+)", result)[1]),
                                pssKiB=int(re.search(r"TOTAL PSS:\s*(\d+)", info)[1])))
    (REPORT / f"benchmark-{code}.json").write_text(json.dumps(samples))
    print("Measured cold launches", code, samples)
    shell("am", "force-stop", PACKAGE)


def main(baseline, candidate):
    REPORT.mkdir(exist_ok=True)
    adb("root")
    adb("wait-for-device")
    assert shell("id", "-u") == "0", "The CI emulator must support adb root"
    shell("wm", "size", "1080x1920")
    shell("wm", "density", "360")
    adb("install", str(baseline))
    baseline_version = re.search(r"\bversionCode=(\d+)", shell("dumpsys", "package", PACKAGE))
    assert baseline_version and baseline_version[1] in ("63", "64", "68", "69", "70", "71", "72", "79", "80", "81", "82", "83", "84", "87", "88", "89", "90", "91", "92")
    launch()
    if baseline_version[1] in ("83", "84", "87", "88", "89", "90", "91", "92"):
        find("Lewati", tap=True)
        if baseline_version[1] in ("84", "87", "88", "89", "90", "91", "92"):
            find("1 / 2", exact=True)
            find("Lewati", tap=True, exact=True)
            find("Belum ada tugas", exact=True)
            tutorial_before = shell("cat", f"{DATA}/shared_prefs/kadan_tutorials.xml")
            assert 'name="Home"' in tutorial_before
    else:
        maybe_find("Nanti saja", tap=True, timeout=24)
    # Historical installs vary: some show a second access-setup page after
    # the welcome prompt, while others go straight to Home. Handle both.
    maybe_find("Mulai pakai Kadan", tap=True, timeout=8)
    # Home semua baseline menampilkan brand "Kadan" di header
    # ("Daftar tugas" hanya ada di halaman Tasks v3.2.x).
    find("Kadan", scroll=True)
    shell("am", "force-stop", PACKAGE)

    preference = f"{DATA}/shared_prefs/kadan_access_setup.xml"
    had_preference = shell(f"if test -f {preference}; then echo yes; fi") == "yes"
    original_pref = adb("exec-out", "cat", preference) if had_preference else None
    if had_preference:
        assert b'name="complete" value="true"' in original_pref
    with tempfile.TemporaryDirectory() as directory:
        folder = Path(directory)
        fixture = copy_database(folder / "before")
        seed(fixture)
        if baseline_version[1] in ("83", "84", "87", "88", "89", "90", "91", "92"):
            with closing(sqlite3.connect(fixture)) as db, db:
                db.execute("UPDATE notes SET attachments='fixture.png:half' WHERE title='Ember fixture note'")
            image = f"{DATA}/files/knote_images/fixture.png"
            shell(f"mkdir -p {DATA}/files/knote_images && screencap -p > {image}")
            digest = shell("sha256sum", image)
        expected = snapshot(fixture)
        assert expected["schema"] in (7, 8), expected["schema"]
        adb("push", str(fixture), "/data/local/tmp/kadan-ember-fixture.db")
        db = f"{DATA}/databases/kadan.db"
        shell(f"cat /data/local/tmp/kadan-ember-fixture.db > {db} && rm -f {db}-wal {db}-shm")
        if baseline_version[1] in ("90", "91", "92"):
            benchmark(int(baseline_version[1]))
        adb("install", "-r", str(candidate))
        # Candidate versionCode is whatever CI built; read it from the
        # APK so the snapshot pipeline never has to edit this script.
        expected_code = apk_version_code(candidate)
        assert expected_code > int(baseline_version[1]), (
            f"candidate versionCode {expected_code} must exceed baseline {baseline_version[1]}"
        )
        assert re.search(rf"\bversionCode={expected_code}\b", shell("dumpsys", "package", PACKAGE))
        # Migrasi Room jalan saat database dibuka: launch sekali,
        # tunggu, force-stop, baru snapshot sesudah upgrade.
        launch()
        time.sleep(8)
        shell("am", "force-stop", PACKAGE)
        if baseline_version[1] in ("90", "91", "92"):
            benchmark(expected_code)
        if had_preference:
            assert original_pref == adb("exec-out", "cat", preference)
        else:
            assert shell(f"if test -f {preference}; then echo yes; fi") != "yes"
        if baseline_version[1] in ("83", "84", "87", "88", "89", "90", "91", "92"):
            assert shell("sha256sum", image) == digest
        after = snapshot(copy_database(folder / "after"))
        # v3.2.2: Room 7 -> 8 menambah notes.attachments default ''.
        # Semua baris lama harus utuh persis selain kolom baru itu.
        assert after["schema"] == 8, after["schema"]
        assert after["rows"]["tasks"] == expected["rows"]["tasks"]
        assert after["rows"]["custom_categories"] == expected["rows"]["custom_categories"]
        if expected["schema"] == 7:
            assert [row[:-1] for row in after["rows"]["notes"]] == expected["rows"]["notes"]
            assert all(row[-1] == "" for row in after["rows"]["notes"])
        else:
            assert after["rows"]["notes"] == expected["rows"]["notes"]
        print(f"Signed in-place upgrade from versionCode {baseline_version[1]} preserved fixtures (Room 7->8 attachments).")

    prefs = shell("cmd", "uimode", "night", "yes")
    print(prefs)
    launch()
    # The release dialog can appear before its first tap is accepted.
    if maybe_find("Mulai pakai Kadan", tap=True, timeout=24):
        time.sleep(2)
        maybe_find("Mulai pakai Kadan", tap=True, timeout=5)
    def guide(name):
        find("Lewati", exact=True)
        if baseline_version[1] in ("83", "84", "87", "88", "89", "90", "91", "92"):
            screenshot("guide-" + name)
            find("Lanjut", tap=True, exact=True)
            find("2 / 2", exact=True)
            time.sleep(1)
            screenshot("guide-" + name + "-2")
            find("Selesai", tap=True, exact=True)
        else:
            find("Lewati", tap=True, exact=True)
        time.sleep(1)
    if baseline_version[1] in ("84", "87", "88", "89", "90", "91", "92"):
        assert tutorial_before == shell("cat", f"{DATA}/shared_prefs/kadan_tutorials.xml")
        assert not maybe_find("Lewati", exact=True, timeout=4)
    else:
        guide("home")
    find(TITLE)
    screenshot("home-dark")
    # Halaman Streaks dari indikator Home.
    find("hari", tap=True)
    guide("streak")
    find("Streaks", exact=True)
    find("Aktivitas", exact=True)
    find("Milestone", exact=True)
    screenshot("streaks-dark")
    shell("input", "keyevent", "4")
    time.sleep(2)
    find(TITLE)
    # Swipe dua arah urutan Home-Tasks-Calendar-Knote-Session.
    # Regresi v3.2.1: swipe ke Calendar membuka Knote (Dialog).
    def swipe_left():
        shell("input", "swipe", "950", "1000", "130", "1000", "500")
        time.sleep(2)
    def swipe_right():
        shell("input", "swipe", "130", "1000", "950", "1000", "500")
        time.sleep(2)
    swipe_left(); guide("tasks"); find("Daftar tugas", exact=True); screenshot("swipe-tasks")
    swipe_left(); guide("calendar"); find("Tugas terjadwal", exact=True); screenshot("swipe-calendar")
    swipe_left(); guide("knote"); find("Harian hari ini"); screenshot("swipe-knote")
    if baseline_version[1] in ("81", "82", "83", "84", "87", "88", "89", "90", "91", "92"):
        shell("settings", "put", "secure", "show_ime_with_hard_keyboard", "1")
        find("Ember fixture note", tap=True, scroll=True)
        find("Mode Tulis", tap=True)
        find("Tebal", exact=True)
        time.sleep(2)
        guide("editor")
        if baseline_version[1] in ("83", "84", "87", "88", "89", "90", "91", "92"):
            # The attachment step scrolls the horizontal toolbar to the image action.
            find("Gambar", exact=True)
            tree = ET.fromstring(adb("exec-out", "cat", "/sdcard/kadan-ci.xml"))
            y = str(bounds(next(n for n in tree.iter("node") if n.get("content-desc") == "Gambar"))[1])
            for _ in range(2):
                shell("input", "swipe", "120", y, "960", y, "350")
                time.sleep(1)
        def check_editor(stage):
            find("Tebal", exact=True)
            tree = ET.fromstring(adb("exec-out", "cat", "/sdcard/kadan-ci.xml"))
            labels = {node.get("content-desc") for node in tree.iter("node")}
            assert "Semua tugas" not in labels and "Home" not in labels, labels
            screenshot(stage)
        check_editor("knote-editor-ime")
        assert "mInputShown=true" in shell("dumpsys", "input_method")
        shell("input", "keyevent", "4")
        time.sleep(2)
        check_editor("knote-editor-no-ime")
        assert "mInputShown=true" not in shell("dumpsys", "input_method")
        find("Kembali", tap=True, exact=True)
        find("Harian hari ini")
    swipe_left(); guide("focus"); screenshot("swipe-session")
    swipe_right(); find("Harian hari ini")
    swipe_right(); find("Tugas terjadwal", exact=True)
    swipe_right(); find("Daftar tugas", exact=True)
    swipe_right(); find(TITLE); screenshot("swipe-back-home")
    # Snapshot 5 dedicated Feature Demo page: assert the live, opt-in
    # test center is reachable and every requested entry is rendered.
    find("Pengaturan", tap=True)
    find("Personalisasi", tap=True, scroll=True)
    find("Pusat uji fitur", tap=True, scroll=True)
    find("Pusat uji fitur", exact=True)
    guide("access")
    screenshot("feature-demo-dark")
    missing = {
        "Alarm", "Notification", "Dynamic Island", "Fullscreen Reminder",
        "Focus Session", "App Blocking", "Sound", "Vibration",
        "Streak animation", "Splash Screen", "Widget preview"
    }
    # Read all headings in each overlapping viewport. Short, slow drags
    # avoid flinging past headings on the taller tier and splash cards.
    for step in range(32):
        try:
            shell("uiautomator", "dump", "/sdcard/kadan-ci.xml")
            tree = ET.fromstring(adb("exec-out", "cat", "/sdcard/kadan-ci.xml"))
        except (subprocess.SubprocessError, ET.ParseError):
            time.sleep(1)
            continue
        visible = {n.get(attr) for n in tree.iter("node") for attr in ("text", "content-desc")}
        if "Lewati" in visible:
            guide("widget" if "Widget preview" in visible else "island")
        for title in ("Streak animation", "Splash Screen", "Widget preview"):
            if title in missing and title in visible:
                screenshot("demo-" + title.split()[0].lower())
        missing.difference_update(visible)
        if not missing:
            break
        print("Demo scan", step, sorted(missing), flush=True)
        try:
            shell("input", "swipe", "220", "1540", "220", "920", "530")
        except subprocess.CalledProcessError as exc:
            print("Gesture rejected:", exc.output[:600], flush=True)
            time.sleep(2)
        time.sleep(0.65)
    if missing:
        screenshot("missing-demo")
        raise AssertionError(f"Missing demo headings: {sorted(missing)}")
    if baseline_version[1] in ("83", "84", "87", "88", "89", "90", "91", "92"):
        if maybe_find("Lewati", timeout=3):
            guide("widget")
        states = shell("cat", f"{DATA}/shared_prefs/kadan_tutorials.xml")
        if baseline_version[1] == "83":
            assert 'name="Home">done' in states
        for name in ("Tasks","Calendar","Focus","Knote","Editor","Streak","Widget","Island","Access"):
            assert f'name="{name}">done' in states, states
    maybe_find("Lewati", tap=True, timeout=3)
    shell("input", "keyevent", "4")
    time.sleep(2)
    find("Pengaturan", tap=True)
    find("Tentang Kadan", tap=True, scroll=True)
    find("Pembaruan aplikasi", tap=True, scroll=True)
    find("Pembaruan Kadan", exact=True)
    find("RELEASE CHANNEL", exact=True, scroll=True)
    find("Stable", exact=True, scroll=True)
    find("Release Candidate", exact=True, scroll=True)
    find("Snapshot", exact=True, scroll=True)
    find("Periksa update di latar belakang", exact=True, scroll=True)
    screenshot("updates-dark")
    if baseline_version[1] in ("90", "91", "92"):
        shell("am", "force-stop", PACKAGE)
        shell("appops", "set", PACKAGE, "SYSTEM_ALERT_WINDOW", "allow")
        shell("settings", "put", "global", "animator_duration_scale", "1")
        launch()
        find("Pengaturan", tap=True)
        find("Suara & Notifikasi", tap=True, scroll=True)
        time.sleep(1)
        screenshot("sounds")
        shell("am", "force-stop", PACKAGE)
        launch()
        find("Pengaturan", tap=True)
        find("Personalisasi", tap=True, scroll=True)
        find("Pusat uji fitur", tap=True, scroll=True)
        find("Tampilkan pill demo", tap=True, scroll=True)
        # Non-focusable overlay windows do not belong to the activity accessibility tree.
        def pill():
            time.sleep(1.3)
            windows = shell("dumpsys", "window", "windows")
            for chunk in re.split(r"Window #\d+ Window", windows):
                if PACKAGE in chunk and "ty=APPLICATION_OVERLAY" in chunk:
                    frame = re.search(r"frame=\[(\d+),(\d+)\]\[(\d+),(\d+)\]", chunk)
                    if frame:
                        return tuple(map(int, frame.groups()))
            raise AssertionError("Missing demo overlay frame")
        x, y, right, bottom = pill()
        screenshot("island-closed")
        def usage():
            pid=shell("pidof", "-s", PACKAGE)
            fields=shell("cat",f"/proc/{pid}/stat").rsplit(")",1)[1].split()
            return [time.monotonic(), int(fields[11])+int(fields[12])]
        ticks=int(shell("getconf CLK_TCK 2>/dev/null || echo 100"))
        begin=usage()
        shell("dumpsys", "gfxinfo", PACKAGE, "reset")
        shell("input", "tap", str((x+right)//2), str((y+bottom)//2))
        expanded = pill()
        screenshot("island-open")
        assert expanded[3] > bottom, (expanded, bottom)
        shell("input", "tap", str((x+right)//2), str((y+bottom)//2))
        assert pill()[3] == bottom
        end=usage()
        info=shell("dumpsys","meminfo",PACKAGE)
        (REPORT / "island-usage.json").write_text(json.dumps(dict(
            processCorePercent=100*(end[1]-begin[1])/ticks/(end[0]-begin[0]),
            seconds=end[0]-begin[0],pssKiB=int(re.search(r"TOTAL PSS:\s*(\d+)",info)[1]))))
        (REPORT / "island-frames.txt").write_text(shell("dumpsys", "gfxinfo", PACKAGE, "framestats"))
    (REPORT / "result.json").write_text(json.dumps({
        "baselineVersionCode": int(baseline_version[1]),
        "candidateVersionCode": expected_code,
        "preserved": ["tasks", "notes (+attachments default)", "custom categories", "onboarding preference"],
        "verified": ["Home", "Streaks heatmap", "swipe Tasks/Calendar/Knote/Session dua arah", "Settings Feature Demo 11 sections", "update page, three channel choices, and background-check setting"],
    }, indent=2) + "\n")


if __name__ == "__main__":
    try:
        main(*map(Path, sys.argv[1:]))
    except Exception:
        print(shell("logcat", "-b", "crash", "-d", "-t", "50")[-4000:])
        print(shell("pidof", PACKAGE))
        screenshot("failure")
        raise
