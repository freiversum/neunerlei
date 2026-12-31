# SPDX-FileCopyrightText: 2026 Christoph Langner
# SPDX-License-Identifier: GPL-3.0-or-later
"""Baut index.html (eine Datei, ohne Netzzugriff) aus mockup.src.html, engine.js und Roboto Flex (OFL)."""
import base64, io, pathlib
from fontTools import subset
from fontTools.ttLib import TTFont
from fontTools.varLib import instancer
here = pathlib.Path(__file__).parent
f = TTFont(here / "../app/src/main/res/font/roboto_flex.ttf", recalcTimestamp=False)
o = subset.Options(flavor="woff2", layout_features=["*"]); s = subset.Subsetter(o)
s.populate(unicodes=[*range(32, 384), *range(0x370, 0x3E2), 0x2019, 0x201E, 0x201C, 0x2022]); s.subset(f)
keep = {"wght": (300, 900), "wdth": (75, 130)}
f = instancer.instantiateVariableFont(f, {a.axisTag: keep.get(a.axisTag, a.defaultValue) for a in f["fvar"].axes})
b = io.BytesIO(); f.flavor = "woff2"; f.save(b)
t = (here / "mockup.src.html").read_text()
t = t.replace("@@FONT@@", base64.b64encode(b.getvalue()).decode()).replace("@@ENGINE@@", (here / "engine.js").read_text())
(here / "index.html").write_text(t); print(len(t) // 1024, "KB")

# Mockup für 0.2: dieselbe Seite, darüber Hinweis-Logik und neue Funktionen
t = t.replace("<title>Neunerlei: Mockup</title>", "<title>Neunerlei 0.2: Mockup</title>")
i = t.rindex("</body>")
t = t[:i] + "<style>" + (here / "neu-0.2.css").read_text() + "</style><script>" + (here / "tipp.js").read_text() + "</script><script>" + (here / "neu-0.2.js").read_text() + "</script>" + t[i:]
(here / "index-0.2.html").write_text(t); print(len(t) // 1024, "KB")

# Mockup für 0.3 (Rekorde): baut auf der Fassung für 0.2 auf
t = t.replace("<title>Neunerlei 0.2: Mockup</title>", "<title>Neunerlei 0.3: Rekorde</title>")
i = t.rindex("</body>")
t = t[:i] + "<style>" + (here / "neu-0.3.css").read_text() + "</style><script>" + (here / "neu-0.3.js").read_text() + "</script>" + t[i:]
(here / "index-0.3.html").write_text(t); print(len(t) // 1024, "KB")
