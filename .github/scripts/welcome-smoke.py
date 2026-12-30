"""Run on an isolated API 34 AVD with no existing installation."""
from importlib import import_module
from pathlib import Path
import sys
import tempfile
import time

ci = import_module("ember-upgrade-smoke")
ci.REPORT = Path("welcome-evidence")
ci.REPORT.mkdir(exist_ok=True)

def restart():
    ci.shell("am", "force-stop", ci.PACKAGE)
    (ci.REPORT / "startup.txt").write_text(ci.shell("am", "start", "-W", "-n", ci.ACTIVITY))

def check(apk, mode):
    ci.adb("root")
    ci.adb("wait-for-device")
    ci.shell("wm", "size", "1080x1920")
    ci.shell("wm", "density", "420")
    ci.shell("cmd", "uimode", "night", "yes")
    assert ci.PACKAGE not in ci.shell("pm", "list", "packages", ci.PACKAGE)
    ci.adb("install", apk)
    (ci.REPORT / "startup.txt").write_text(ci.shell("am", "start", "-W", "-n", ci.ACTIVITY))
    titles = ["Welcome to Kadan", "Organize your day", "Stay focused",
              "Capture your thoughts", "Build your consistency", "Make Kadan yours"]
    for index, title in enumerate(titles):
        ci.find(title, exact=True)
        ci.screenshot(f"welcome-{index+1}")
        if mode == "skip":
            ci.find("Lewati", tap=True)
            break
        if index == 1:
            ci.find("Baca satu bab", tap=True, scroll=True)
            ci.find("Kembali", tap=True)
            ci.find(titles[0])
            ci.find("Lanjut", tap=True)
            ci.find(title)
        if index == 2:
            restart()
            ci.find(title)
            ci.find("Coba blokir", tap=True, scroll=True)
            ci.find("Media sosial diblokir")
        if index == 3:
            ci.find("Sematkan", tap=True, exact=True, scroll=True)
            ci.find("Disematkan")
        if index == 4:
            ci.find("Percikan · 1 hari", tap=True, scroll=True)
            ci.find("Nyala · 7 hari")
        if index == 5:
            ci.find("Terang", tap=True, scroll=True)
            ci.find("Kurangi animasi", exact=True, scroll=True)
            def motion_switch():
                ci.shell("uiautomator", "dump", "/sdcard/kadan-ci.xml")
                tree = ci.ET.fromstring(ci.adb("exec-out", "cat", "/sdcard/kadan-ci.xml"))
                return next(n for n in tree.iter("node") if n.get("content-desc") == "Kurangi animasi" and n.get("checkable") == "true")
            switch = motion_switch()
            if switch.get("checked") != "true":
                ci.shell("input", "tap", *map(str, ci.bounds(switch)))
                time.sleep(1)
            assert motion_switch().get("checked") == "true"
            ci.screenshot("personalized")
            ci.find("Mulai pakai Kadan", tap=True)
        else:
            ci.find("Lanjut", tap=True)
    ci.find("1 / 2", exact=True)
    ci.find("Lewati", exact=True)
    ci.screenshot("tour-home")
    ci.find("Lewati", tap=True, exact=True)
    ci.find("Belum ada tugas", exact=True)
    ci.find("Langkah awal", tap=True, scroll=True)
    ci.find("Buat tugas pertama", scroll=True)
    ci.screenshot("checklist")
    ci.screenshot("home")
    restart()
    ci.find("Belum ada tugas", exact=True)
    ci.screenshot("home-restart")
    assert not ci.maybe_find("Lewati", timeout=4)
    (ci.REPORT / "memory.txt").write_text(ci.shell("dumpsys", "meminfo", ci.PACKAGE))
    ci.find("Pengaturan", tap=True)
    ci.screenshot("settings-hub")
    ci.find("Panduan Kadan", tap=True, scroll=True)
    ci.find("Ulangi Onboarding", exact=True)
    ci.screenshot("guide-center")
    original = ci.shell("cat", f"{ci.DATA}/shared_prefs/kadan_access_setup.xml")
    ci.find("Ulangi Onboarding", tap=True)
    ci.find(titles[0], exact=True)
    for i in range(5):
        ci.find("Lanjut", tap=True)
        ci.find(titles[i+1], exact=True)
    ci.find("Gelap", tap=True, scroll=True)
    ci.find("Mulai pakai Kadan", tap=True)
    ci.find("Ulangi Onboarding", exact=True)
    assert ci.shell("cat", f"{ci.DATA}/shared_prefs/kadan_access_setup.xml") == original
    ci.find("Ulangi Tutorial", tap=True)
    ci.find("Lanjut", tap=True)
    ci.find("2 / 2")
    ci.find("Kembali", tap=True, exact=True)
    ci.find("1 / 2")
    ci.find("Lanjut", tap=True)
    ci.find("Selesai", tap=True, exact=True)
    time.sleep(1)
    assert 'name="Home">done' in ci.shell("cat", f"{ci.DATA}/shared_prefs/kadan_tutorials.xml")
    prefs = ci.shell("cat", f"{ci.DATA}/shared_prefs/kadan_access_setup.xml")
    assert 'name="complete" value="true"' in prefs and 'welcome_step' not in prefs
    # Select the first (app) row, not the second widget override.
    if mode == "complete":
        ci.shell("am", "force-stop", ci.PACKAGE)
        ci.shell("am", "start", "-W", "-n", ci.ACTIVITY)
        ci.find("Pengaturan", tap=True)
        ci.find("Tampilan", tap=True, scroll=True)
        ci.find("Monokrom", tap=True, exact=True, scroll=True)
        ci.find("Silver Edition")
        time.sleep(1)
        ci.screenshot("silver-picker")
        ci.shell("am", "force-stop", ci.PACKAGE)
        ci.shell("am", "start", "-W", "-n", ci.ACTIVITY)
        ci.find("Belum ada tugas", exact=True)
        ci.screenshot("silver-restart")
        ci.find("Pengaturan", tap=True)
        ci.find("Tampilan", tap=True, scroll=True)
        ci.find("Silver Edition", scroll=True)
    ci.shell("am", "force-stop", ci.PACKAGE)
    with tempfile.TemporaryDirectory() as folder:
        data = ci.snapshot(ci.copy_database(Path(folder) / "fresh"))
        assert not data["rows"]["tasks"] and not data["rows"]["notes"]
    print("PASS fresh install, " + mode + ", restart, no tasks or notes")

try:
    check(*sys.argv[1:])
except Exception:
    ci.screenshot("failure")
    raise
