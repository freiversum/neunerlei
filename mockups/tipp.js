/* SPDX-FileCopyrightText: 2026 Christoph Langner
   SPDX-License-Identifier: GPL-3.0-or-later */
/* Hinweis-Logik für 0.2: sucht den nächsten Schritt mit den einfachsten Mitteln und nennt den Grund.
   Schritte: {art, ziel?, zahl(en), einheit?, belege, weg?}. weg = Kandidaten, die dadurch entfallen. */
class Tipp {
  constructor(e) {
    this.e = e; const n = e.n; this.n = n;
    this.peers = e.val.map((_, i) => [...e.connected(i)].filter(j => j !== i));
    this.units = [];
    for (let k = 0; k < n; k++) this.units.push({ typ: 'Zeile', f: e.units(k * n)[0] }, { typ: 'Spalte', f: e.units(k)[1] });
    for (let r = 0; r < n; r += e.sh) for (let c = 0; c < n; c += e.sw) this.units.push({ typ: 'Block', f: e.units(r * n + c)[2] });
    this.units.sort((a, b) => (b.typ === 'Block') - (a.typ === 'Block'));
  }
  kandidaten() {
    return this.e.val.map((v, i) => { if (v) return 0; let m = 2 ** this.n - 1; for (const j of this.peers[i]) if (this.e.val[j]) m &= ~(1 << (this.e.val[j] - 1)); return m; });
  }
  static zahlen(m) { const o = []; for (let v = 1; m; v++, m >>>= 1) if (m & 1) o.push(v); return o; }
  einer(k) {
    const { e } = this;
    for (const u of this.units) for (let v = 1; v <= this.n; v++) {
      const f = u.f.filter(i => k[i] >> (v - 1) & 1);
      if (f.length === 1 && !u.f.some(i => e.val[i] === v)) {
        const leer = u.f.filter(i => !e.val[i] && i !== f[0]);
        const belege = [...new Set(leer.flatMap(i => this.peers[i].filter(j => e.val[j] === v)))];
        return { art: leer.length ? 'einheit' : 'letztes', ziel: f[0], zahl: v, einheit: u, belege };
      }
    }
    for (let i = 0; i < k.length; i++) if (k[i] && !(k[i] & (k[i] - 1))) {
      const gesehen = new Map(); for (const j of this.peers[i]) if (e.val[j] && !gesehen.has(e.val[j])) gesehen.set(e.val[j], j);
      return { art: 'feld', ziel: i, zahl: Tipp.zahlen(k[i])[0], belege: [...gesehen.values()] };
    }
    return null;
  }
  *streichungen(k) {
    const hat = (i, v) => k[i] >> (v - 1) & 1, weg = (f, m) => f.filter(i => k[i] & m).map(i => [i, k[i] & m]);
    for (const u of this.units) for (let v = 1; v <= this.n; v++) {          // Zahl steht in zwei Einheiten zugleich
      const f = u.f.filter(i => hat(i, v)); if (f.length < 2) continue;
      for (const w of this.units) if (w !== u && (u.typ === 'Block') !== (w.typ === 'Block') && f.every(i => w.f.includes(i))) {
        const x = weg(w.f.filter(i => !u.f.includes(i)), 1 << (v - 1)); if (x.length) yield { art: 'schnitt', zahl: v, einheit: u, zweite: w, belege: f, weg: x };
      }
    }
    for (const u of this.units) {                                            // Paare
      const leer = u.f.filter(i => k[i]);
      for (let a = 0; a < leer.length; a++) for (let b = a + 1; b < leer.length; b++) {
        const i = leer[a], j = leer[b], m = k[i];
        if (m === k[j] && Tipp.zahlen(m).length === 2) { const x = weg(leer.filter(q => q !== i && q !== j), m); if (x.length) yield { art: 'paar', zahlen: Tipp.zahlen(m), einheit: u, belege: [i, j], weg: x }; }
        const nur = Tipp.zahlen(k[i] & k[j]).filter(v => leer.filter(q => hat(q, v)).length === 2);
        if (nur.length === 2) { const p = 1 << (nur[0] - 1) | 1 << (nur[1] - 1), x = [i, j].filter(q => k[q] & ~p).map(q => [q, k[q] & ~p]); if (x.length) yield { art: 'verstecktesPaar', zahlen: nur, einheit: u, belege: [i, j], weg: x }; }
      }
    }
  }
  /** Weg bis zur nächsten sicheren Zahl: erst nötige Streichungen, dann das Feld. null = nur Aufdecken hilft. */
  weg() {
    const k = this.kandidaten(), kette = [], ohne = s => { for (const [i, m] of s.weg) k[i] &= ~m; };
    let ziel;
    while (!(ziel = this.einer(k))) { const s = this.streichungen(k).next().value; if (!s) return null; kette.push(s); ohne(s); }
    for (let q = 0; q < kette.length;) {                                     // Überflüssiges weglassen
      const rest = kette.filter((_, x) => x !== q), kk = this.kandidaten(); let ok = true;
      for (const s of rest) { if (!this.gilt(s, kk)) { ok = false; break; } for (const [i, m] of s.weg) kk[i] &= ~m; }
      const z = ok && this.einer(kk); if (z) { kette.splice(q, 1); ziel = z; } else q++;
    }
    return [...kette, ziel];
  }
  gilt(s, k) {
    const nurIn = v => s.einheit.f.every(i => !(k[i] >> (v - 1) & 1) || s.belege.includes(i));
    if (s.art === 'schnitt') return nurIn(s.zahl);
    if (s.art === 'verstecktesPaar') return s.zahlen.every(nurIn);
    const p = s.zahlen.reduce((m, v) => m | 1 << (v - 1), 0); return s.belege.every(i => k[i] && !(k[i] & ~p));
  }
}
if (typeof module !== 'undefined') module.exports = { Tipp };
