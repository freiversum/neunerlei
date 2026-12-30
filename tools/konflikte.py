# SPDX-FileCopyrightText: 2026 Christoph Langner
# SPDX-License-Identifier: GPL-3.0-or-later
"""Prüft die Konfliktanzeige auf dem Gerät: Rückgängig und volles Brett bei ausgeschalteten Eingabefehlern.
Aufruf nach pm clear: ANDROID_SERIAL=… python3 tools/konflikte.py [Ordner für Bilder]"""
from geraet import *
launch(); u=ui(); tap(u["6×6"],u["Leicht"],u["Los geht’s"]); time.sleep(3); u=ui(); g=game(); n=6; lev=g["level"]; sol=g["solution"]
free=[i for i in range(36) if not lev[i]]
cell={i:next(v for k,v in u.items() if k.startswith(f"Zeile {i//n+1}, Spalte {i%n+1}, ")) for i in range(36)}
key={v:next(p for t,p in u.items() if t in (str(v),f"{v}, vollständig")) for v in range(1,7)}
konf=lambda: sum(k.endswith("Konflikt") for k in ui())
a=next(i for i in free if any(lev[i//n*n+c] for c in range(n))); w=next(lev[a//n*n+c] for c in range(n) if lev[a//n*n+c])
tap(cell[a],key[w]); k=konf(); check("Konflikt beim Eintragen", k>=2)
tap(u["Löschen"]); check("Konflikt weg nach Löschen", konf()==0)
tap(u["Rückgängig"]); time.sleep(.4); shot("k1"); check("Konflikt nach Rückgängig wieder da", konf()==k)
tap(u["Löschen"],cell[a]); sh("input keyevent KEYCODE_BACK"); time.sleep(.7); q=ui(); tap(q["Einstellungen"]); time.sleep(.7); sh("input swipe 540 1700 540 900 300"); time.sleep(.8); tap(ui()["Eingabefehler"]); time.sleep(.4)
tap(q["Spielen"]); time.sleep(.6); tap(ui()["Fortsetzen"]); time.sleep(1.2)
last=free[-1]; bad=sol[last]%6+1
for i in free: tap(cell[i],key[bad if i==last else sol[i]],gap=.06)
time.sleep(.3); shot("k2"); check("Volles Brett: keine Kreise, aber Meldung", (lambda x: "Noch nicht richtig gelöst" in x and not any(k.endswith("Konflikt") for k in x))(ui()))
tap(key[sol[last]]); time.sleep(1.5); check("Danach gelöst", "Glückwunsch!" in ui())
print("Abstürze:", sh("logcat -d -b crash | grep -c neunerlei").strip())
