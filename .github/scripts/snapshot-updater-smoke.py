"""Verify the published Snapshot channel from the signed Snapshot 8 app."""

import json
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path

PACKAGE = "com.azerostudio.kadan"
ACTIVITY = f"{PACKAGE}/.MainActivity"
EVIDENCE = Path("snapshot-updater-evidence")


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
            if scroll and attempts in (1, 4, 7, 10, 13, 16, 19):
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
    shell("wm", "size", "1080x1920")
    shell("wm", "density", "360")
    adb("install", str(baseline))
    package = shell("dumpsys", "package", PACKAGE)
    assert re.search(r"\bversionCode=82\b", package), "Expected Snapshot 8"
    # CI emulator only: allow the production app to hand its verified APK to
    # Android's normal Package Installer confirmation screen.
    shell("appops", "set", PACKAGE, "REQUEST_INSTALL_PACKAGES", "allow")
    shell("am", "start", "-W", "-n", ACTIVITY)
    maybe_find("Nanti saja", tap=True, timeout=24)
    maybe_find("Mulai pakai Kadan", tap=True, timeout=8)
    find("Pengaturan", tap=True, timeout=40, scroll=True)
    find("Pembaruan aplikasi", tap=True, scroll=True)
    find("Pembaruan Kadan", scroll=True)
    find("Snapshot", tap=True, scroll=True)
    time.sleep(4)
    find("Ada v3.2.3-snapshot.9", timeout=60, scroll=True)
    screenshot("snapshot-8-detected-9")
    find("Update ke v3.2.3-snapshot.9", tap=True, timeout=55, scroll=True)
    # The app's updater downloads and verifies the official release APK, then
    # opens Android's installer. Confirm the regular update prompt on emulator.
    deadline = time.monotonic() + 100
    while time.monotonic() < deadline:
        try:
            button = next((n for n in ui_nodes().iter("node")
                           if n.get("package", "").endswith(".packageinstaller")
                           and n.get("text", "").strip().lower() in ("install", "update")
                           and n.get("enabled") == "true"), None)
            if button is not None:
                screenshot("android-confirmation")
                x1, y1, x2, y2 = map(int, re.findall(r"\d+", button.attrib["bounds"]))
                shell("input", "tap", str((x1+x2)//2), str((y1+y2)//2))
                break
        except (subprocess.SubprocessError, ET.ParseError):
            pass
        time.sleep(1)
    else:
        raise AssertionError("Android did not offer the installation prompt")
    deadline = time.monotonic() + 90
    while time.monotonic() < deadline:
        package = shell("dumpsys", "package", PACKAGE)
        if re.search(r"\bversionCode=83\b", package):
            screenshot("snapshot-8-installed-9")
            print("Snapshot 8 detected, downloaded, verified, and installed Snapshot 9 through Kadan updater.")
            return
        time.sleep(2)
    raise AssertionError("Kadan updater did not install Snapshot versionCode 83")


if __name__ == "__main__":
    try:
        main(Path(sys.argv[1]))
    except Exception:
        screenshot("failure")
        raise
