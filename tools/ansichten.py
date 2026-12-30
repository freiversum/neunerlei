# SPDX-FileCopyrightText: 2026 Christoph Langner
# SPDX-License-Identifier: GPL-3.0-or-later
"""Fotografiert alle Ansichten der Debug-App auf dem Gerät und prüft den Link-Import.
Aufruf: ANDROID_SERIAL=… python3 tools/ansichten.py [Ordner für Bilder]"""
from geraet import *

launch(); u = ui(); nav = {k: u[k] for k in ("Spielen", "Statistik", "Einstellungen")}
for name in ("6×6", "12×12", "16×16"):
    launch(); u = ui(); tap(u[name], u["Normal"], u["Los geht’s"]); time.sleep(4); shot("a" + name.split("×")[0])
    check(name + " gestartet", game()["size"] == int(name.split("×")[0]))
sh("input keyevent KEYCODE_BACK"); time.sleep(.8); shot("start")
tap(nav["Statistik"]); time.sleep(.8); shot("statistik"); tap(nav["Einstellungen"]); time.sleep(.8); shot("einstellungen")
tap(nav["Spielen"]); time.sleep(.8); u = ui(); tap(u["Eigenes Sudoku"]); time.sleep(1); shot("eigenes")
g = next(x for x in data()["games"] if x["size"] == 6)
code = "".join("0123456789ABCDEFG"[v] for v in g["level"])
sh(f"am start -a android.intent.action.VIEW -d sudoku://{code} {PKG}"); time.sleep(3)
s = game(); check("Link geöffnet und geprüft", s.get("custom", False) and s["level"] == g["level"]); shot("link")
