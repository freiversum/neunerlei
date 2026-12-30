# SPDX-FileCopyrightText: 2026 Christoph Langner
# SPDX-License-Identifier: GPL-3.0-or-later
"""Spielt in der Debug-App auf dem Gerät per Touch und vergleicht mit dem gespeicherten Stand.
Aufruf: ANDROID_SERIAL=… python3 tools/geraetetest.py [Ordner für Bilder]"""
from geraet import *

launch()
u = ui(); tap(u["9×9"], u["Normal"], u["Los geht’s"]); time.sleep(3); u = ui()
g = game(); n = g["size"]; sol = g["solution"]; free = [i for i in range(n * n) if not g["level"][i]]
def pos(i):
    k = f"Zeile {i//n+1}, Spalte {i%n+1}, "; return next(v for t, v in u.items() if t.startswith(k))
cell = {i: pos(i) for i in range(n * n)}
key = keys(u, n)
undo, redo, hint, delete, notes = (u[k] for k in ("Rückgängig", "Wiederherstellen", "Hinweis", "Löschen", "Notizen"))
fixed = next(i for i in range(n * n) if g["level"][i]); a, b, c = free[:3]
d = next(i for i in free[3:] if any(g["level"][i // n * n:i // n * n + n]))  # Zeile mit Vorgabe, für den Konflikt
shot("g0")
tap(cell[a], key[sol[a]]); check("Feld zuerst: Zahl eingetragen", game()["values"][a] == sol[a]); shot("g1")
tap(cell[a], key[sol[b]], cell[b]); check("Zahl zuerst: Feld direkt gefüllt", game()["values"][b] == sol[b])
tap(cell[b]); check("Zahl zuerst: nochmal tippen ändert nichts", game()["values"][b] == sol[b]); shot("g2")
tap(notes, cell[c]); check("Zahl zuerst + Notiz", game()["notes"][c] == 1 << sol[b] - 1)
tap(cell[b]); s = game(); check("Notiz auf gefülltem Feld entfernt die Zahl", s["values"][b] == 0 and s["notes"][b] == 1 << sol[b] - 1)
tap(undo); check("Rückgängig", game()["values"][b] == sol[b])
tap(redo, undo, undo); s = game(); check("Wiederherstellen und zweimal zurück", s["values"][b] == sol[b] and s["notes"][c] == 0)
tap(key[sol[b]], cell[d], key[1], key[2], key[3]); check("Feld zuerst + Notizen", game()["notes"][d] == 7); shot("g3")
tap(delete); check("Löschen entfernt Notizen", game()["notes"][d] == 0)
tap(notes, cell[fixed], key[g["level"][fixed] % n + 1]); check("Vorgegebenes Feld bleibt", game()["values"] == [sol[i] if i in (a, b) else g["level"][i] for i in range(n * n)]); shot("g4")
tap(cell[d]); wrong = g["level"][next(j for j in range(n * n) if g["level"][j] and j // n == d // n)]
tap(key[wrong]); time.sleep(.3); shot("g5"); check("Konflikt: Zahl bleibt stehen", game()["values"][d] == wrong)
check("Konflikt wird vorgelesen", sum(k.endswith("Konflikt") for k in ui()) >= 2)
tap(hint); time.sleep(.5); shot("g6"); q = ui(); tap(q["Verwenden"]); s = game(); check("Hinweis löst das Feld", s["values"][d] == sol[d] and s["hints"] == 1)
tap(cell[d])
sh(f"am force-stop {PKG}; am start -W -n {PKG}/de.linuxundich.neunerlei.MainActivity"); time.sleep(1); shot("home"); q = ui(); tap(q["Fortsetzen"]); time.sleep(1)
check("Nach Neustart fortgesetzt", game()["values"][d] == sol[d])
before = data().get("stats", {}).get("9/Moderate", {}).get("games", 0)  # Nullwerte stehen nicht in der Datei
for v in range(1, n + 1): tap(key[v], *[cell[i] for i in free if sol[i] == v and i not in (a, b, d)], *([key[v]] if v < n else []), gap=.05)
time.sleep(2); shot("win"); s = data()["stats"]["9/Moderate"]; check("Gelöst und gezählt", s["games"] == before + 1 and s["hints"] >= 1)
check("Unter dem Gewinnbildschirm liest nichts mit", not any(k.startswith("Zeile") for k in ui()))
print("Statistik", s); print("Abstürze:", sh("logcat -d -b crash | grep -c neunerlei").strip())
