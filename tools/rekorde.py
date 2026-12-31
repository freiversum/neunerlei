# SPDX-FileCopyrightText: 2026 Christoph Langner
# SPDX-License-Identifier: GPL-3.0-or-later
"""Prüft Rekorde, Serien und Siegbild im Emulator oder in der Testfassung (PKG=….test). ERSETZT die Daten der App.
Aufruf: ANDROID_SERIAL=emulator-… python3 tools/rekorde.py [Ordner] [update|voll|bilder] [Light|Dark]"""
from geraet import *
from datetime import date, timedelta
assert os.environ["ANDROID_SERIAL"].startswith("emulator-") or PKG.endswith(".test"), "nur im Emulator oder mit der Testfassung, das Skript überschreibt die Spielstände"
PART = sys.argv[2] if len(sys.argv) > 2 else "update"; THEME = sys.argv[3] if len(sys.argv) > 3 else "Light"
today = date.today(); ago = lambda n: str(today - timedelta(n))
z = lambda s: [int(c) for c in s]
LEV, SOL = z("200000700000046020000027090004009002002008003769000008830500000000300000506000000"), z("248935716973146825615827394384659172152478963769213458831592647427361589596784231")
def put(d):
    sh(f"am force-stop {PKG}")
    subprocess.run(["adb", "shell", f"run-as {PKG} sh -c 'mkdir -p files; cat > files/neunerlei.json'"], input=json.dumps(d).encode(), check=True, timeout=20)
def start(): sh(f"am start -W -n {PKG}/de.linuxundich.neunerlei.MainActivity"); time.sleep(1.2)
def almost(time_, hints=0): return dict(id=9, size=9, difficulty="Hard", level=LEV, solution=SOL, values=SOL[:80] + [0], notes=[0] * 81, time=time_, hints=hints, lastPlayed=1)
def st(g, b, h, n, avg): return dict(games=g, best=b, totalTime=g * (avg + 40), hints=h, gamesNoHints=n, timeNoHints=n * avg)
def solve():
    u = ui(); tap(u["Fortsetzen"]); time.sleep(1); u = ui()
    tap(next(p for t, p in u.items() if t.startswith("Zeile 9, Spalte 9,")), keys(u, 9)[SOL[80]]); time.sleep(1.6)
def page(name="Statistik"): u = ui(); tap(u[name]); time.sleep(.8); return ui()
def bottom(): sh("input swipe 540 1900 540 300 120; sleep .4; input swipe 540 1900 540 300 120; sleep .8")
stats = {"9/Easy": st(14, 251, 2, 12, 346), "9/Moderate": st(23, 702, 9, 17, 797), "9/Hard": st(8, 1124, 6, 5, 1219), "9/Challenge": st(3, 1987, 4, 1, 1987)}
dailies = [dict(date=ago(n), time=724 + n * 11, hints=n % 2) for n in (12, 11, 3, 2, 1)]
base = dict(settings=dict(theme=THEME), stats=stats, dailies=dailies)

if PART == "update":     # Daten aus 0.2.0: nur Summen, dann erste neue Bestzeit
    put(dict(base, games=[almost(1000)])); start(); u = page(); shot("update")
    check("alte Bestzeit bleibt", "18:44" in u and "8 Spiele" in u); check("kein erfundener Rekord", "Neuester Rekord" not in u)
    tap(u["Schwer"]); time.sleep(.8); u = ui(); shot("update-stufe"); check("Hinweis auf ältere Spiele", "Vor Version 0.3" in u and any("nur in den Summen" in t for t in u))
    sh("input keyevent KEYCODE_BACK"); time.sleep(.6); check("Zurück führt zur Statistik", "Bestzeiten" in ui()); page("Spielen")
    solve(); u = ui(); shot("sieg"); d = data(); r = d["log"][-1]
    check("Siegbild Bestzeit", "Neue Bestzeit!" in u and any("schneller als zuvor" in t for t in u)); check("Serie aus Tagessudokus fortgesetzt", "4 Tage in Folge" in u)
    check("Spiel gespeichert", r["previous"] == 1124 and r["date"] == str(today) and d["stats"]["9/Hard"]["best"] == r["time"] and d["stats"]["9/Hard"]["games"] == 9)
elif PART == "voll":     # langsameres Spiel, Spiel mit Hinweis, Zurücksetzen
    log = [dict(size=9, difficulty="Hard", time=t, date=ago(n), previous=p) for t, n, p in ((1300, 3, None), (1124, 2, 1300))]
    s = {"9/Hard": st(2, 1124, 0, 2, 1212)}
    put(dict(base, stats=s, dailies=[], log=log, games=[almost(1160)])); start(); solve(); u = ui(); shot("sieg-platz2")
    check("Platz und Abstand", any(t.startswith("Platz 2, 0:") for t in u)); check("Serie unterbrochen, keine Meldung", not any("in Folge" in t for t in u))
    put(dict(base, stats=s, dailies=[], log=log, games=[almost(900, 1)])); start(); solve(); u = ui(); shot("sieg-hinweis")
    check("mit Hinweis keine Bestzeit", "Glückwunsch!" in u and "1 Hinweis" in u and data()["stats"]["9/Hard"]["best"] == 1124)
    put(dict(base, log=log)); start(); page(); bottom(); u = ui(); tap(u["Statistik zurücksetzen"]); time.sleep(.6); tap(ui()["Zurücksetzen"]); time.sleep(1); d = data()
    check("Zurücksetzen löscht Rekorde und Serien", not d.get("stats") and not d.get("log") and d["statsReset"] and len(d["dailies"]) == 5)
else:                    # nur Bilder mit vielen Spielen
    log, best = [], None
    for i, t in enumerate((1548, 1322, 1400, 1161, 1290, 1124, 1147, 1210, 1012)):
        log.append(dict(size=9, difficulty="Hard", time=t, date=ago(16 - 2 * i), **({"previous": best} if best else {}))); best = min(best or t, t)
    log[4]["hints"] = 1
    s = dict(stats, **{"9/Hard": st(9, 1012, 1, 8, 1240)}); put(dict(base, stats=s, log=log)); start()
    u = page(); shot("statistik"); bottom(); shot("statistik-unten"); sh("input swipe 540 500 540 2100 100; input swipe 540 500 540 2100 100; sleep .8")
    tap(ui()["Schwer"]); time.sleep(.8); shot("stufe"); bottom(); shot("stufe-unten")
check("kein Absturz", f"Process: {PKG}," not in sh("logcat -d -b crash"))
