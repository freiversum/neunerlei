# SPDX-FileCopyrightText: 2026 Christoph Langner
# SPDX-License-Identifier: GPL-3.0-or-later
"""Gemeinsame Helfer der Gerätetests: tippen, Oberfläche lesen, Spielstand lesen."""
import json, os, re, subprocess, sys, time
PKG = os.environ.get("PKG", "de.linuxundich.neunerlei.debug"); OUT = sys.argv[1] if len(sys.argv) > 1 else "."
def adb(*a, **k): return subprocess.run(["adb", *a], capture_output=True, timeout=25, **k).stdout
def sh(c): return adb("shell", c).decode()
def data(): return json.loads(adb("exec-out", f"run-as {PKG} cat files/neunerlei.json"))
def shot(n): open(f"{OUT}/{n}.png", "wb").write(adb("exec-out", "screencap", "-p"))
def ui():
    """Alle Bedienelemente mit Mitte, nach Beschreibung oder Text."""
    x = sh("uiautomator dump /data/local/tmp/ui.xml >/dev/null; cat /data/local/tmp/ui.xml; rm /data/local/tmp/ui.xml"); r = {}
    for n in re.findall(r"<node [^>]*>", x):
        g = lambda k: re.search(rf' {k}="([^"]*)"', n)[1]
        a, b, c, d = map(int, re.findall(r"\d+", g("bounds")))
        for t in {g("content-desc"), g("text")} - {""}: r.setdefault(t, ((a + c) // 2, (b + d) // 2))
    return r
def tap(*ps, gap=.12): sh("; ".join(f"input tap {x} {y}; sleep {gap}" for x, y in ps))
def check(what, ok): print(("ok      " if ok else "FEHLER  ") + what); assert ok, what
def keys(u, n):
    """Zahlentasten; die Beschreibung trägt Restzahl oder „vollständig“."""
    return {v: next(p for t, p in u.items() if re.fullmatch(rf"{v}(, (vollständig|noch \d+))?", t)) for v in range(1, n + 1)}
def game(): time.sleep(.6); return data()["games"][0]

def launch():
    sh("input keyevent KEYCODE_WAKEUP; wm dismiss-keyguard; sleep 1")
    sh(f"am force-stop {PKG}; am start -W -n {PKG}/de.linuxundich.neunerlei.MainActivity"); time.sleep(1)
    assert PKG in sh("dumpsys window | grep mCurrentFocus"), "App ist nicht im Vordergrund"
