"""Verify a signed upgrade on a disposable rootable Android CI emulator."""

from contextlib import closing
import datetime
import json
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
    for trial in range(12):
        try:
            shell("uiautomator", "dump", "/sdcard/kadan-ci.xml")
            tree = ET.fromstring(adb("exec-out", "cat", "/sdcard/kadan-ci.xml"))
            for node in tree.iter("node"):
                if any(
                    (text == node.get(attr, "")) if exact else (text in node.get(attr, ""))
                    for attr in ("text", "content-desc")
                ):
                    cx, cy = bounds(node)
                    if not (0 <= cx <= 1080 and 0 <= cy <= 1920):
                        continue
                    print(f"find {text!r} at {cx},{cy} bounds={node.attrib.get('bounds')}")
                    if tap:
                        shell("input", "tap", str(cx), str(cy))
                    return
            if scroll and trial in (1, 4, 7):
                shell("input", "swipe", "530", "1550", "530", "720", "358")
        except (subprocess.SubprocessError, ET.ParseError):
            pass
        time.sleep(2)
    raise AssertionError(f"Missing screen element: {text}")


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


def main(baseline, candidate):
    REPORT.mkdir(exist_ok=True)
    adb("root")
    adb("wait-for-device")
    assert shell("id", "-u") == "0", "The CI emulator must support adb root"
    shell("wm", "size", "1080x1920")
    shell("wm", "density", "360")
    adb("install", str(baseline))
    baseline_version = re.search(r"\bversionCode=(\d+)", shell("dumpsys", "package", PACKAGE))
    assert baseline_version and baseline_version[1] in ("63", "64", "68", "69")
    launch()
    find("Nanti saja", tap=True, scroll=True)
    find("Mulai pakai Kadan", tap=True)
    find("Daftar tugas", scroll=True)
    shell("am", "force-stop", PACKAGE)

    preference = f"{DATA}/shared_prefs/kadan_access_setup.xml"
    original_pref = adb("exec-out", "cat", preference)
    assert b'name="complete" value="true"' in original_pref
    with tempfile.TemporaryDirectory() as directory:
        folder = Path(directory)
        fixture = copy_database(folder / "before")
        seed(fixture)
        expected = snapshot(fixture)
        assert expected["schema"] == 7
        adb("push", str(fixture), "/data/local/tmp/kadan-ember-fixture.db")
        db = f"{DATA}/databases/kadan.db"
        shell(f"cat /data/local/tmp/kadan-ember-fixture.db > {db} && rm -f {db}-wal {db}-shm")
        adb("install", "-r", str(candidate))
        assert re.search(r"\bversionCode=70\b", shell("dumpsys", "package", PACKAGE))
        assert original_pref == adb("exec-out", "cat", preference)
        assert snapshot(copy_database(folder / "after")) == expected
        print(f"Signed in-place upgrade from versionCode {baseline_version[1]} preserved Room v7 fixtures and onboarding settings.")

    # Pager Compose butuh animator scale normal untuk settle.
    shell("settings", "put", "global", "window_animation_scale", "1.0")
    shell("settings", "put", "global", "transition_animation_scale", "1.0")
    shell("settings", "put", "global", "animator_duration_scale", "1.0")
    prefs = shell("cmd", "uimode", "night", "yes")
    print(prefs)
    launch()
    find("Mulai pakai Kadan", tap=True)
    # v3.2.1: Home 3 bagian langsung (label Pratinjau sudah dihapus).
    find("Tugas berikutnya")
    screenshot("ember-home-dark")
    # Swipe pager 5 halaman: Home -> Tasks -> Calendar -> Knote -> Session.
    for header, shot in [
        ("Daftar tugas", "ember-tasks-dark"),
        ("Tugas terjadwal", "ember-calendar-dark"),
        ("Knote baru", "ember-knote-dark"),
        ("KADAN SESSION", "ember-session-dark"),
    ]:
        shell("input", "swipe", "950", "960", "100", "960", "800")
        find(header)
        screenshot(shot)
    # Kembali ke Tasks lewat navbar, buka editor fixture.
    find("Home", tap=True, exact=True)
    find("Tugas berikutnya")
    find("Semua tugas", tap=True, exact=True)
    find("Daftar tugas")
    find(TITLE, tap=True)
    find("Ubah tugas")
    screenshot("compose-edit-handoff")
    (REPORT / "result.json").write_text(json.dumps({
        "baselineVersionCode": int(baseline_version[1]),
        "candidateVersionCode": 70,
        "preserved": ["tasks", "notes", "custom categories", "onboarding preference"],
        "verified": ["Ember Home 3 bagian", "Swipe Tasks", "Swipe Calendar", "Swipe Knote", "Swipe Session", "Compose edit handoff"],
    }, indent=2) + "\n")


if __name__ == "__main__":
    main(*map(Path, sys.argv[1:]))
