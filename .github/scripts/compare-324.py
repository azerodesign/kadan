"""Run only on the fresh disposable CI emulator."""
import subprocess, time, re, statistics, json, pathlib, os
assert os.environ.get("GITHUB_ACTIONS") == "true"
pkg = "com.azerostudio.kadan"
def adb(*args):
    return subprocess.check_output(["adb", *args], text=True, timeout=120)
data = {}
summary = []
for code, base in [(91, "prior"), (92, ".")]:
    apk = pathlib.Path(base, "app/build/outputs/apk/debug/app-debug.apk")
    adb("install", str(apk))
    assert f"versionCode={code} " in adb("shell","dumpsys","package",pkg)
    samples = []
    for i in range(4):
        adb("shell","am","force-stop",pkg)
        start = adb("shell","am","start","-W","-n",pkg+"/.MainActivity")
        time.sleep(5)
        mem = adb("shell","dumpsys","meminfo",pkg)
        if i:
            samples.append([int(re.search(r"TotalTime:\s*(\d+)",start)[1]),
                            int(re.search(r"TOTAL PSS:\s*(\d+)",mem)[1])])
    ms, pss = map(statistics.median,zip(*samples))
    data[code] = dict(bytes=apk.stat().st_size, samples=samples)
    summary.append(f"{code} {ms}ms {pss}KiB {apk.stat().st_size}B")
    adb("uninstall",pkg)
pathlib.Path("comparison.json").write_text(json.dumps(data))
pathlib.Path("comparison.txt").write_text("summary="+" vs ".join(summary)+"\n")
