"""Smoke-test only a clean, disposable Android CI emulator."""
import glob
import pathlib
import re
import subprocess
import time
import xml.etree.ElementTree as ET

package = "com.ichi2.anki.debug.recall"
out = pathlib.Path("smoke")
out.mkdir(exist_ok=True)


def adb(*args, binary=False):
    return subprocess.check_output(["adb", *args], timeout=55, text=not binary)


def shell(*args):
    return adb("shell", *args).strip()


def snapshot(name):
    (out / (name + ".png")).write_bytes(adb("exec-out", "screencap", "-p", binary=True))


def tap(node):
    x, y, x1, y1 = map(int, re.findall(r"\d+", node["bounds"]))
    shell("input", "tap", str((x + x1) // 2), str((y + y1) // 2))


def wait_for(name, wanted):
    for attempt in range(10):
        time.sleep(2)
        try:
            shell("uiautomator", "dump", "/sdcard/recall-ui.xml")
            root = ET.fromstring(adb("exec-out", "cat", "/sdcard/recall-ui.xml"))
        except (ET.ParseError, subprocess.CalledProcessError):
            continue
        nodes = [node.attrib for node in root.iter("node")]
        labels = [(n["text"], n["content-desc"], n["resource-id"].split("/")[-1]) for n in nodes]
        print(name, [row for row in labels if any(row)][:35], flush=True)
        for node, labels in zip(nodes, labels):
            if node["package"] == package and wanted in labels:
                snapshot(name)
                return node
        for node in nodes:
            if node["resource-id"].endswith("/get_started") or node["text"].lower() in (
                "get started", "not now", "no thanks", "skip", "continue", "don’t allow", "don't allow"
            ):
                tap(node)
                break
    snapshot(name + "-failed")
    raise AssertionError(f"{wanted} missing after {name}")


apk = glob.glob("AnkiDroid/build/outputs/apk/play/debug/*x86_64*.apk")
if not apk:
    apk = glob.glob("AnkiDroid/build/outputs/apk/play/debug/*universal*.apk")
assert apk, "No x86_64 debug APK"
print(adb("install", "-r", apk[0]))
shell("wm", "size", "720x1600")
shell("wm", "density", "320")
shell("am", "start", "-W", "-n", package + "/com.ichi2.anki.IntentHandler",
      "-a", "android.intent.action.MAIN", "-c", "android.intent.category.LAUNCHER")
try:
    wait_for("cover", "Menu")
    shell("wm", "size", "1680x1520")
    wait_for("passport", "LEARNING")
    shell("wm", "size", "1440x1640")
    wait_for("inner", "Decks")
    shell("wm", "size", "720x1600")
    tap(wait_for("folded", "Menu"))
    wait_for("drawer", "Browse")
    shell("input", "keyevent", "KEYCODE_BACK")
    wait_for("closed", "Menu")
    print("Recall startup, resize and navigation verified")
finally:
    print(adb("logcat", "-d", "-b", "crash")[-3500:])
