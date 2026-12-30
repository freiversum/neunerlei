# SPDX-FileCopyrightText: 2026 Christoph Langner
# SPDX-License-Identifier: GPL-3.0-or-later
"""Renders the store icon, the feature graphics and the GitHub social preview. Needs chromium.
Usage: python3 tools/artwork.py"""
import re, subprocess, tempfile
from pathlib import Path
R = Path(__file__).resolve().parent.parent
paths = re.findall(r'fillAlpha="([\d.]+)" android:pathData="([^"]+)"', (R / "app/src/main/res/drawable/ic_fg.xml").read_text())
# Der sichtbare Bereich eines adaptiven Symbols sind die mittleren 72 von 108 Einheiten
mark = lambda size: f'<svg width="{size}" height="{size}" viewBox="22 22 64 64">' + "".join(f'<path fill="#fff" fill-opacity="{a}" d="{d}"/>' for a, d in paths) + "</svg>"
def render(out, w, h, body):
    html = f'''<meta charset="utf-8"><style>@font-face{{font-family:F;src:url("file://{R}/app/src/main/res/font/roboto_flex.ttf");font-weight:100 1000;font-stretch:25% 151%}}
*{{margin:0;box-sizing:border-box}}body{{width:{w}px;height:{h}px;background:#14703A;color:#fff;font-family:F;display:flex;align-items:center;justify-content:center;overflow:hidden}}
h1{{font-weight:800;font-stretch:112%;letter-spacing:-.02em;line-height:1.05}}p{{font-weight:500;line-height:1.35;opacity:.88}}</style>{body}'''
    with tempfile.NamedTemporaryFile("w", suffix=".html") as f:
        f.write(html); f.flush(); out.parent.mkdir(parents=True, exist_ok=True)
        subprocess.run(["chromium", "--headless=new", "--allow-file-access-from-files", "--hide-scrollbars", f"--window-size={w},{h}", f"--screenshot={out}", "file://" + f.name], check=True, capture_output=True, timeout=40)
card = lambda m, h, p, gap, text: f'<div style="display:flex;align-items:center;gap:{gap}px">{mark(m)}<div><h1 style="font-size:{h}px">Neunerlei</h1><p style="font-size:{p}px;margin-top:{p//2}px">{text}</p></div></div>'
M = R / "fastlane/metadata/android"
for lang, text in (("en-US", "Sudoku without ads,<br>permissions or network access"), ("de-DE", "Sudoku ohne Werbung,<br>Berechtigungen und Netzzugriff")):
    render(M / lang / "images/icon.png", 512, 512, mark(400))
    render(M / lang / "images/featureGraphic.png", 1024, 500, card(270, 104, 34, 56, text))
render(R / "docs/social-preview.png", 1280, 640, card(340, 132, 42, 72, "Sudoku without ads,<br>permissions or network access"))
