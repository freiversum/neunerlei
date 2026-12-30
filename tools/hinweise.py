# SPDX-FileCopyrightText: 2026 Christoph Langner
# SPDX-License-Identifier: GPL-3.0-or-later
"""Prüft auf dem Gerät erklärte Hinweise, Restzahl, *Alle Notizen eintragen* und den gespeicherten Verlauf.
Aufruf: PKG=… ANDROID_SERIAL=… python3 tools/hinweise.py [Ordner für Bilder] [Stufe]"""
from geraet import *
level = sys.argv[2] if len(sys.argv) > 2 else "Schwer"
launch(); u = ui(); tap(u["9×9"], u[level], u["Los geht’s"]); time.sleep(3); u = ui(); g = game(); n = 9; sol = g["solution"]
def cells(u): return {(int(m[1]) - 1) * n + int(m[2]) - 1: (p, t) for t, p in u.items() if (m := re.match(r"Zeile (\d+), Spalte (\d+), ", t))}
pos = {i: p for i, (p, _) in cells(u).items()}; key = keys(u, n); hint = u["Hinweis"]
def status(u): return next((t for t in u if re.search(r"lösbar\. |passt|fehlt nur|muss in eins|belegen|passen nur|reichen hier|stimmt nicht|eingetragen$|haben schon", t) and not t.startswith("Zeile")), None)

rest = {v: next((int(m[1]) for t in u if (m := re.fullmatch(rf"{v}, noch (\d+)", t))), 0) for v in key}
check("Restzahl stimmt", all(rest[v] == n - g["values"].count(v) for v in key)); shot("h0")
tap(hint); time.sleep(.5); q = ui(); check("Rückfrage beim ersten Hinweis", "Verwenden" in q); tap(q["Verwenden"]); time.sleep(.6)
seen = []
for k in range(3):
    for _ in range(20):
        u = ui(); t = status(u); marked = [i for i, (_, d) in cells(u).items() if d.endswith("lösbar")]
        if t not in seen: seen.append(t); shot(f"t{len(seen)}")
        if marked and "ist lösbar" not in t: break
        tap(hint); time.sleep(.45)
    s = game(); check(f"Hinweis {k + 1} zählt einmal, Brett unverändert: {t}", s["hints"] == k + 1 and s["values"] == g["values"] and len(marked) == 1)
    i = marked[0]; v = sol[i]; check("Begründung nennt die richtige Zahl", re.search(rf"die {v}\b", t))
    tap(pos[i], key[v], pos[i]); g = game(); check("Eingetragen, Markierung weg", g["values"][i] == v and not any(d.endswith("lösbar") for _, d in cells(ui()).values()))
    tap(hint); time.sleep(.45)
tap(hint); time.sleep(.3)
u = ui(); tap(u["Menü"]); time.sleep(.5); shot("menue"); tap(ui()["Alle Notizen eintragen"]); time.sleep(.6); s = game(); shot("notizen")
leer = [i for i in range(81) if not s["values"][i]]
check("Alle Notizen drin, Lösung immer enthalten", all(s["notes"][i] >> (sol[i] - 1) & 1 for i in leer)); check("Meldung", "eingetragen" in (status(ui()) or ""))
sh(f"am force-stop {PKG}; am start -W -n {PKG}/de.linuxundich.neunerlei.MainActivity"); time.sleep(1); tap(ui()["Fortsetzen"]); time.sleep(1); u = ui()
tap(u["Rückgängig"]); check("Rückgängig nach Neustart nimmt alle Notizen zurück", not any(game()["notes"]))
tap(*[u["Rückgängig"]] * 3); s = game(); check("Weiter zurück bis zum Anfang", s["values"] == s["level"])
tap(*[u["Wiederherstellen"]] * 4); s = game(); check("Und wieder vor", s["values"] == g["values"] and any(s["notes"]))
i = leer[0]; w = sol[i] % 9 + 1; tap(pos[i], key[w], pos[i]); h = game()["hints"]; tap(hint); time.sleep(.5); u = ui(); shot("falsch")
check("Falsche Zahl gemeldet, zählt nicht", "stimmt nicht" in (status(u) or "") and game()["hints"] == h)
tap(pos[i], hint); check("Mit gewähltem Feld wird aufgelöst", game()["values"][i] == sol[i] and game()["hints"] == h + 1)
print("Abstürze:", sh("logcat -d -b crash | grep -c neunerlei").strip())
