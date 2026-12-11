#!/usr/bin/env python3
"""
PhishGuard Quick Scan runner (PC + USB debugging).

Types each phone number from a list into PhishGuard's own Quick Scan box, presses
Scan, saves a screenshot of the result on the PC (and optionally on the phone), and
writes results.csv with the verdict and score shown on screen.

It only ever drives PhishGuard (com.phishguard): before every number it checks that
PhishGuard is the app on screen and stops if it isn't. It never opens or switches apps.

Before you run it:
  1. Phone connected by USB, USB debugging allowed (adb devices shows "device").
  2. PhishGuard open on the Shield tab, with the QUICK SCAN box visible.
  3. Note: every scan adds one entry to PhishGuard's Logs, and Logs keeps the newest
     300 entries, so this script stops at --max numbers (default 250) per run.

Usage (Windows):
  python tools\\phishguard_scan.py numbers.txt
  python tools\\phishguard_scan.py numbers.csv --out scans --also-phone --delay 1.5

numbers.txt: one number per line. numbers.csv: the number in the first column
(a header row is skipped). Spaces and dashes are removed; + and digits are kept.
"""
import argparse
import csv
import datetime as dt
import os
import re
import shutil
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

PACKAGE = "com.phishguard"
VERDICTS = ["Blocked", "Suspicious", "Low risk · allowed", "Safe"]
NUMBER_OK = re.compile(r"^\+?\d{6,15}$")
BOUNDS = re.compile(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]")


def find_adb() -> str:
    adb = shutil.which("adb")
    if adb:
        return adb
    sdk = os.path.join(os.environ.get("LOCALAPPDATA", ""), "Android", "Sdk", "platform-tools", "adb.exe")
    if os.path.exists(sdk):
        return sdk
    sys.exit("adb not found. Install Android platform-tools or add it to PATH.")


class Phone:
    def __init__(self, adb: str):
        self.adb = adb

    def run(self, *args: str, binary: bool = False):
        out = subprocess.run([self.adb, *args], capture_output=True, timeout=60)
        if out.returncode != 0:
            raise RuntimeError(out.stderr.decode(errors="replace").strip() or f"adb {' '.join(args)} failed")
        return out.stdout if binary else out.stdout.decode(errors="replace")

    def shell(self, *args: str) -> str:
        return self.run("shell", *args)

    def connected(self) -> bool:
        lines = self.run("devices").splitlines()[1:]
        return any(l.strip().endswith("\tdevice") for l in lines)

    def foreground_is_phishguard(self) -> bool:
        text = self.shell("dumpsys", "window")
        focus = [l for l in text.splitlines() if "mCurrentFocus" in l or "mFocusedApp" in l]
        return any(PACKAGE in l for l in focus)

    def ui(self) -> ET.Element:
        self.shell("uiautomator", "dump", "/sdcard/pg_scan_ui.xml")
        xml = self.run("exec-out", "cat", "/sdcard/pg_scan_ui.xml", binary=True)
        return ET.fromstring(xml)

    def tap(self, node: ET.Element):
        x1, y1, x2, y2 = map(int, BOUNDS.match(node.get("bounds")).groups())
        self.shell("input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2))

    def keyboard_shown(self) -> bool:
        return "mInputShown=true" in self.shell("dumpsys", "input_method")

    def screenshot(self, path: str):
        png = self.run("exec-out", "screencap", "-p", binary=True)
        with open(path, "wb") as f:
            f.write(png)


def read_numbers(path: str) -> list:
    numbers = []
    with open(path, newline="", encoding="utf-8-sig") as f:
        rows = csv.reader(f) if path.lower().endswith(".csv") else ([l] for l in f)
        for row in rows:
            if not row:
                continue
            n = re.sub(r"[\s\-()]", "", row[0])
            if NUMBER_OK.match(n):
                numbers.append(n)
    return numbers


def nodes(root: ET.Element):
    return root.iter("node")


def box(node):
    return tuple(map(int, BOUNDS.match(node.get("bounds")).groups()))


def find_quick_scan(root):
    """The Quick Scan box and its Scan button, or (None, None) if they aren't both on screen.
    The box is the text field just above the Scan button (not the Logs search box)."""
    texts = [n.get("text") or "" for n in nodes(root)]
    if "QUICK SCAN" not in texts:
        return None, None
    button = find_scan_button(root)
    if button is None:
        return None, None
    top = box(button)[1]
    fields = [n for n in nodes(root) if n.get("class") == "android.widget.EditText" and box(n)[3] <= top]
    if not fields:
        return None, None
    return max(fields, key=lambda n: box(n)[3]), button


def find_scan_button(root):
    for n in nodes(root):
        if n.get("text") == "Scan" or n.get("content-desc") == "Scan":
            return n
    return None


def read_result(root):
    texts = [n.get("text") or "" for n in nodes(root)]
    verdict = next((t for t in texts if t in VERDICTS), "")
    score = next((t for t in texts if re.fullmatch(r"\d{1,3}(\.\d)?%", t.strip())), "")
    return verdict, score


def main():
    ap = argparse.ArgumentParser(description="Run phone numbers through PhishGuard's Quick Scan and screenshot each result.")
    ap.add_argument("numbers", help="numbers.txt (one per line) or numbers.csv (number in first column)")
    ap.add_argument("--out", default=None, help="folder for screenshots and results.csv (default scans\\<date-time>)")
    ap.add_argument("--delay", type=float, default=1.2, help="seconds to wait for the result (default 1.2)")
    ap.add_argument("--max", type=int, default=250, help="most numbers per run (default 250; Logs keeps 300)")
    ap.add_argument("--also-phone", action="store_true", help="also save each screenshot on the phone in Pictures/PhishGuardScans")
    args = ap.parse_args()

    numbers = read_numbers(args.numbers)
    if not numbers:
        sys.exit("No phone numbers found in the file.")
    if len(numbers) > args.max:
        print(f"{len(numbers)} numbers found; scanning the first {args.max} (use --max to change, mind the 300-entry log).")
        numbers = numbers[: args.max]

    phone = Phone(find_adb())
    if not phone.connected():
        sys.exit("No phone found. Connect by USB and allow USB debugging (adb devices must show 'device').")
    if not phone.foreground_is_phishguard():
        sys.exit("PhishGuard is not the app on screen. Open PhishGuard on the Shield tab, then run again. (This script never opens apps.)")

    if find_quick_scan(phone.ui())[0] is None:
        sys.exit("Can't see PhishGuard's QUICK SCAN box with its Scan button. Open the Shield tab, scroll it into view, then run again.")

    out = args.out or os.path.join("scans", dt.datetime.now().strftime("%Y-%m-%d_%H%M%S"))
    os.makedirs(out, exist_ok=True)
    if args.also_phone:
        phone.shell("mkdir", "-p", "/sdcard/Pictures/PhishGuardScans")

    results_path = os.path.join(out, "results.csv")
    with open(results_path, "w", newline="", encoding="utf-8") as rf:
        w = csv.writer(rf)
        w.writerow(["#", "number", "verdict", "score", "screenshot", "time"])
        for i, number in enumerate(numbers, 1):
            if not phone.foreground_is_phishguard():
                print("Stopped: PhishGuard is no longer the app on screen.")
                break
            root = phone.ui()
            field, _ = find_quick_scan(root)
            if field is None:
                print("Stopped: can't see the QUICK SCAN box with its Scan button. Go to the Shield tab and scroll it into view.")
                break

            # clear the box, type the number
            phone.tap(field)
            old = field.get("text") or ""
            try:   # select all + delete (works for text that wraps over several lines)
                phone.shell("input", "keycombination", "KEYCODE_CTRL_LEFT", "KEYCODE_A")
                phone.shell("input", "keyevent", "KEYCODE_DEL")
            except RuntimeError:   # older Android without keycombination
                phone.shell("input", "keyevent", "KEYCODE_MOVE_END")
                phone.shell("input", "keyevent", *(["KEYCODE_DEL"] * (len(old) + 5)))
            phone.shell("input", "text", number)   # number is checked: only + and digits

            # hide the keyboard (only if it is showing, so Back never leaves the screen), then press Scan
            if phone.keyboard_shown():
                phone.shell("input", "keyevent", "KEYCODE_BACK")
                time.sleep(0.3)
            _, button = find_quick_scan(phone.ui())
            if button is None:
                print("Stopped: can't find the Scan button.")
                break
            phone.tap(button)
            time.sleep(args.delay)

            verdict, score = read_result(phone.ui())
            name = f"{i:04d}_{number.lstrip('+')}.png"
            phone.screenshot(os.path.join(out, name))
            if args.also_phone:
                phone.shell("screencap", "-p", f"/sdcard/Pictures/PhishGuardScans/{name}")
            w.writerow([i, number, verdict, score, name, dt.datetime.now().strftime("%H:%M:%S")])
            rf.flush()
            print(f"{i}/{len(numbers)}  {number}  {verdict or '?'} {score}")

    print(f"Done. Screenshots and results.csv are in {os.path.abspath(out)}")


if __name__ == "__main__":
    try:
        main()
    except KeyboardInterrupt:
        print("\nStopped by you.")
    except (RuntimeError, subprocess.TimeoutExpired) as e:
        sys.exit(f"adb error: {e}")
