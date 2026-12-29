"""Verify the published stable updater from the production v3.2.2 app."""

import json
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path

PACKAGE = "com.azerostudio.kadan"
ACTIVITY = f"{PACKAGE}/.MainActivity"
EVIDENCE = Path("stable-updater-evidence")


def adb(*args, timeout=65):
    return subprocess.check_output(["adb", *args], timeout=timeout)


def shell(*args):
    return adb("shell", *args).decode(errors="replace").strip()


def ui_nodes():
    shell("uiautomator", "dump", "/sdcard/kadan-updater.xml")
    return ET.fromstring(adb("exec-out", "cat", "/sdcard/kadan-updater.xml"))


def find(text, tap=False, timeout=30, scroll=False):
    deadline = time.monotonic() + timeout
    attempts = 0
    while time.monotonic() < deadline:
        try:
            root = ui_nodes()
            for node in root.iter("node"):
                value = f"{node.get('text', '')} {node.get('content-desc', '')}"
                if text in value:
                    if tap:
                        x1, y1, x2, y2 = map(int, re.findall(r"\d+", node.attrib["bounds"]))
                        shell("input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2))
                    return node
            if scroll and attempts in (1, 4):
                shell("input", "swipe", "530", "1550", "530", "720", "350")
        except (subprocess.SubprocessError, ET.ParseError):
            pass
        attempts += 1
        time.sleep(1)
    raise AssertionError(f"Missing UI text: {text}")


def maybe_find(text, tap=False, timeout=8):
    try:
        return find(text, tap=tap, timeout=timeout)
    except AssertionError:
        return None


def screenshot(name):
    EVIDENCE.mkdir(exist_ok=True)
    (EVIDENCE / f"{name}.png").write_bytes(adb("exec-out", "screencap", "-p"))


def main(baseline):
    adb("root")
    adb("wait-for-device")
    adb("install", str(baseline))
    package = shell("dumpsys", "package", PACKAGE)
    assert re.search(r"\bversionCode=71\b", package), "Expected production v3.2.2 baseline"
    # CI emulator only: allow the production app to hand its verified APK to
    # Android's normal Package Installer confirmation screen.
    shell("appops", "set", PACKAGE, "REQUEST_INSTALL_PACKAGES", "allow")
    shell("am", "start", "-W", "-n", ACTIVITY)
    maybe_find("Nanti saja", tap=True, timeout=24)
    maybe_find("Mulai pakai Kadan", tap=True, timeout=8)
    find("Pengaturan", tap=True, timeout=40, scroll=True)
    find("Cek update", tap=True, timeout=30, scroll=True)
    find("Ada v3.2.3", timeout=60, scroll=True)
    screenshot("v3.2.2-detected-v3.2.3")
    find("Update ke v3.2.3", tap=True, timeout=30, scroll=True)
    # The app's updater downloads and verifies the official release APK, then
    # opens Android's installer. Confirm the regular update prompt on emulator.
    try:
        find("Install", tap=True, timeout=90)
    except AssertionError:
        find("Update", tap=True, timeout=15)
    deadline = time.monotonic() + 90
    while time.monotonic() < deadline:
        package = shell("dumpsys", "package", PACKAGE)
        if re.search(r"\bversionCode=80\b", package):
            screenshot("v3.2.2-updater-installed-v3.2.3")
            print("v3.2.2 detected, downloaded, verified, and installed stable v3.2.3 through Kadan updater.")
            return
        maybe_find("Install", tap=True, timeout=2)
        time.sleep(2)
    raise AssertionError("Kadan updater did not install stable versionCode 80")


if __name__ == "__main__":
    main(Path(sys.argv[1]))
