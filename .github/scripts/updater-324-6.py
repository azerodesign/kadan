"""Verify the published Snapshot channel from the signed Snapshot 5 app."""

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
            # Dismiss only the emulator launcher ANR. Never dismiss a Kadan error.
            if any("Pixel Launcher isn" in n.get("text", "") for n in root.iter("node")):
                wait = next(n for n in root.iter("node") if n.get("text") == "Wait")
                x1, y1, x2, y2 = map(int, re.findall(r"\d+", wait.attrib["bounds"]))
                shell("input", "tap", str((x1+x2)//2), str((y1+y2)//2))
                print("Waiting for emulator Pixel Launcher", flush=True)
                time.sleep(2)
                continue
            for node in root.iter("node"):
                value = f"{node.get('text', '')} {node.get('content-desc', '')}"
                if text in value:
                    if tap:
                        x1, y1, x2, y2 = map(int, re.findall(r"\d+", node.attrib["bounds"]))
                        shell("input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2))
                    return node
            if scroll and attempts >= 1:
                shell("input", "swipe", "530", "1540", "530", "820", "530")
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
    time.sleep(8)  # Allow the launcher to finish changing display density.
    for hostname in ("api.github.com", "github.com"):
        print(shell(f"ping -c 1 -W 1 {hostname} 2>&1 | head -1"), flush=True)
    adb("install", str(baseline))
    package = shell("dumpsys", "package", PACKAGE)
    assert re.search(r"\bversionCode=91\b", package), "Expected Snapshot 5"
    # CI emulator only: allow the production app to hand its verified APK to
    # Android's normal Package Installer confirmation screen.
    shell("appops", "set", PACKAGE, "REQUEST_INSTALL_PACKAGES", "allow")
    shell("am", "start", "-W", "-n", ACTIVITY)
    find("Lewati", tap=True, timeout=40)
    find("1 / 2")
    find("Lewati", tap=True)
    find("Pengaturan", tap=True, timeout=40, scroll=True)
    find("Tentang Kadan", tap=True, scroll=True, timeout=95)
    find("Pembaruan aplikasi", tap=True, scroll=True, timeout=100)
    find("Pembaruan Kadan", scroll=True)
    find("Snapshot", tap=True, scroll=True)
    time.sleep(4)
    for attempt in range(3):
        if maybe_find("Ada v3.2.4-snapshot.6", timeout=12):
            break
        retry = maybe_find("Coba lagi", tap=True, timeout=4)
        if retry is None:
            break
        print("Retry via Kadan update UI", attempt + 1, flush=True)
        time.sleep(4)
    find("Ada v3.2.4-snapshot.6", timeout=60, scroll=True)
    screenshot("snapshot-5-detected-6")
    find("Update ke v3.2.4-snapshot.6", tap=True, timeout=55, scroll=True)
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
        if re.search(r"\bversionCode=92\b", package):
            screenshot("snapshot-5-installed-6")
            print("Snapshot 5 detected, downloaded, verified, and installed Snapshot 5 through Kadan updater.")
            return
        time.sleep(2)
    raise AssertionError("Kadan updater did not install Snapshot versionCode 92")


if __name__ == "__main__":
    try:
        main(Path(sys.argv[1]))
    except Exception:
        screenshot("failure")
        raise
