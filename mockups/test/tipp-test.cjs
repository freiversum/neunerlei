// Aufruf: node tipp-test.cjs rätsel.txt   (je Zeile: Größe Stufe Vorgaben Lösung)
const fs = require('fs'), { Engine } = require('../engine.js'), { Tipp } = require('../tipp.js'), A = '0123456789ABCDEFG', st = {};
for (const z of fs.readFileSync(process.argv[2], 'utf8').trim().split('\n')) {
  const [n, d, l, s] = z.split(' '), lv = [...l].map(c => A.indexOf(c)), so = [...s].map(c => A.indexOf(c)), e = new Engine(+n, lv, so), t = new Tipp(e);
  const q = st[n + '/' + d] ??= { rätsel: 0, ganz: 0, felder: 0, erklärt: 0, kette: 0, falsch: 0, maxMs: 0 }; q.rätsel++; let ganz = true;
  while (e.val.includes(0)) {
    const a = performance.now(), w = t.weg(); q.maxMs = Math.max(q.maxMs, Math.round(performance.now() - a)); q.felder++;
    if (!w) { ganz = false; const i = e.val.indexOf(0); e.cellSet(i, so[i]); continue; }
    for (const x of w.slice(0, -1)) for (const [i, m] of x.weg) if (m >> (so[i] - 1) & 1) q.falsch++;
    const x = w.at(-1); if (so[x.ziel] !== x.zahl) { q.falsch++; break; }
    q.erklärt++; q.kette = Math.max(q.kette, w.length); e.cellSet(x.ziel, x.zahl);
  }
  if (ganz) q.ganz++;
}
console.table(st);
