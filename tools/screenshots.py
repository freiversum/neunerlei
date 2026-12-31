# SPDX-FileCopyrightText: 2026 Christoph Langner
# SPDX-License-Identifier: GPL-3.0-or-later
"""Store and README screenshots of the debug app on an emulator. REPLACES the app's data.
Usage: ANDROID_SERIAL=emulator-… python3 tools/screenshots.py en-US|de-DE
One language per emulator start: switching it while running can crash the emulator."""
import html, sys
LANG = sys.argv.pop(1)
from pathlib import Path
from geraet import *
R = Path(__file__).resolve().parent.parent
assert os.environ["ANDROID_SERIAL"].startswith("emulator-"), "nur im Emulator, das Skript überschreibt die Spielstände"

def put(d):
    sh(f"am force-stop {PKG}")
    subprocess.run(["adb", "shell", f"run-as {PKG} sh -c 'mkdir -p files; cat > files/neunerlei.json'"], input=json.dumps(d).encode(), check=True, timeout=20)
def start(): sh(f"am start -W -n {PKG}/de.linuxundich.neunerlei.MainActivity"); time.sleep(1.5)
def grab(name, lang):
    p = R / f"fastlane/metadata/android/{lang}/images/phoneScreenshots/{name}.png"
    p.write_bytes(adb("exec-out", "screencap", "-p"))

sh("settings put global sysui_demo_allowed 1")
sh("am broadcast -a com.android.systemui.demo -e command exit"); time.sleep(2)
for c in ("enter", "clock -e hhmm 1000", "battery -e level 100 -e plugged false", "network -e wifi show -e level 4 -e fully true", "network -e mobile hide", "notifications -e visible false"):
    sh("am broadcast -a com.android.systemui.demo -e command " + c)

# Rätsel aus dem Vorrat der App nehmen
start()
for _ in range(20):
    time.sleep(1.5)
    if "neunerlei.json" in sh(f"run-as {PKG} ls files"):
        pool = data().get("pool", [])
        if any(x["size"] == 12 for x in pool): break
p = next(x for x in pool if x["size"] == 9 and x["difficulty"] == "Moderate")
lev, sol = p["level"], p["solution"]; free = [i for i in range(81) if not lev[i]]
filled = [i for i in free if i % 9 + i // 9 * 3 < 17 and i % 4]
def peers(i): return [j for j in range(81) if j != i and (j // 9 == i // 9 or j % 9 == i % 9 or (j // 27 == i // 27 and j % 9 // 3 == i % 9 // 3))]
val = [sol[i] if i in filled else lev[i] for i in range(81)]
notes = [0] * 81
for i in free:
    if not val[i] and i % 3: notes[i] = sum(1 << v - 1 for v in range(1, 10) if v not in [val[j] for j in peers(i)])
game1 = dict(id=1, size=9, difficulty="Moderate", level=lev, solution=sol, values=val, notes=notes, time=412, lastPlayed=1)
q = next(x for x in pool if x["size"] == 12)
game2 = dict(id=2, size=12, difficulty=q["difficulty"], level=q["level"], solution=q["solution"], values=q["level"], notes=[0] * 144, time=95)
last = next(i for i in free if i > 60)
game3 = dict(game1, id=3, values=[0 if i == last else v for i, v in enumerate(sol)], notes=[0] * 81, time=683)
# Festes Rätsel, bei dem der nächste Hinweis zwei Schritte braucht
z = lambda s: [int(c) for c in s]
hlev, hsol, hval = z("200000700000046020000027090004009002002008003769000008830500000000300000506000000"), z("248935716973146825615827394384659172152478963769213458831592647427361589596784231"), z("200000700900046020600027090384009002152008903769000008830500000400300000506000030")
def seen(i): return {hval[j] for j in peers(i)}
game4 = dict(id=4, size=9, difficulty="Hard", level=hlev, solution=hsol, values=hval, time=431, lastPlayed=1,
    notes=[0 if hval[i] else sum(1 << v - 1 for v in range(1, 10) if v not in seen(i)) for i in range(81)], hints=1)
def st(g, b, h, n): return dict(games=g, best=b, totalTime=g * (b + 140), hints=h, gamesNoHints=n, timeNoHints=n * (b + 95))
stats = {"9/Easy": st(14, 251, 2, 12), "9/Moderate": st(23, 702, 9, 17), "9/Hard": st(8, 1124, 6, 5), "9/Challenge": st(3, 1987, 4, 1)}
# Einzelne Spiele dazu: (Stufe, Tage zurück, Zeit), älteste zuerst; die Bestzeiten passen zu stats
from datetime import date, timedelta
def solved():
    out, best = [], {}
    for level, ago, t in [("Easy", 20, 322), ("Challenge", 19, 1987), ("Moderate", 17, 846), ("Easy", 16, 251), ("Hard", 12, 1402), ("Moderate", 11, 764), ("Hard", 9, 1288), ("Moderate", 5, 702),
                          ("Easy", 4, 268), ("Hard", 4, 1236), ("Moderate", 3, 731), ("Easy", 3, 274), ("Easy", 3, 259), ("Moderate", 2, 748), ("Hard", 1, 1124)]:
        out.append(dict(size=9, difficulty=level, time=t, date=str(date.today() - timedelta(ago)), **({"previous": best[level]} if level in best else {}))); best[level] = min(t, best.get(level, t))
    return out
def state(games, theme): return dict(settings=dict(theme=theme), games=games, stats=stats, log=solved(), pool=pool)

for lang, loc, folder in [x for x in (("en-US", "en", "values"), ("de-DE", "de", "values-de")) if x[0] == LANG]:
    T = {k: html.unescape(v).replace("\\'", "'") for k, v in re.findall(r'<string name="(\w+)"[^>]*>(.*?)</string>', (R / f"app/src/main/res/{folder}/strings.xml").read_text())}
    sh(f"cmd locale set-app-locales {PKG} --locales {loc}")
    cell = lambda i, u: next(v for k, v in u.items() if k.startswith(T["row_col"].replace("%1$d", str(i // 9 + 1)).replace("%2$d", str(i % 9 + 1)) + ","))
    key = lambda v, u: next(p for t, p in u.items() if t == str(v) or t.startswith(f"{v}, "))
    def see(ok):
        """Wartet, bis die Oberfläche bereit ist; der Emulator kann unter Last langsam sein."""
        for _ in range(12):
            u = ui()
            if ok(u): return u
            time.sleep(1)
        raise SystemExit("Ansicht nicht erschienen")
    has = lambda label: lambda u: T[label] in u
    def play():
        tap(see(has("resume"))[T["resume"]]); u = see(has("undo")); time.sleep(1); return u
    def show(games, theme): put(state(games, theme)); start(); return see(has("resume"))
    show([game1, game2], "Light"); time.sleep(1); grab("4", lang)
    u = play()
    sel = next(i for i in free if not val[i] and notes[i] and 26 < i < 54); hi = next(v for v in range(1, 10) if notes[sel] >> v - 1 & 1)
    tap(cell(next(i for i in range(81) if val[i] == hi), u), cell(sel, u)); time.sleep(1.5); grab("1", lang)
    show([game1, game2], "Dark"); tap(key(5, play())); time.sleep(3); grab("3", lang)
    show([game4], "Light"); tap(play()[T["hint"]]); see(lambda u: any(t.startswith("1/2") for t in u)); time.sleep(1); grab("2", lang)
    u = show([game3], "Light"); tap(u[T["stats"]]); see(has("latest_record")); time.sleep(1); grab("6", lang)
    tap(u[T["play"]]); u = play(); tap(cell(last, u), key(sol[last], u)); see(has("best_new")); time.sleep(2.5); grab("5", lang)
    print(lang, "fertig")
sh("am broadcast -a com.android.systemui.demo -e command exit")
