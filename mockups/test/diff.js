// Differenztest Portierung <-> Original. Aufruf: node diff.js <Klassenpfad>
const { Engine, Gen } = require('../engine.js'), { spawnSync } = require('child_process');
const rnd = Gen.rng(20261230), R = k => Math.floor(rnd() * k), games = [], lines = [];
for (let g = 0; g < 400; g++) {
  const n = [6, 9, 12, 16][g % 4], full = g % 5 === 0;
  const { level, solution } = Gen.make(n, full ? n * n - 4 : [16, 32, 62, 120][g % 4], g + 1);
  const prefs = [R(5) > 0, R(5) > 0, R(2) > 0], ops = [];
  // jede 5. Partie wird erst gelöst: abwechselnd Feld zuerst / Zahl zuerst, mit einem Fehler vor Schluss
  if (full) { const em = level.map((v, i) => v ? -1 : i).filter(i => i >= 0);
    em.forEach((i, k) => { const last = k === em.length - 1, wrong = solution[i] % n + 1;
      if (g % 2) { ops.push('c' + i); if (last) ops.push('v' + wrong); ops.push('v' + solution[i]); if (!last) ops.push('c' + i); }
      else { if (last) ops.push('v' + wrong, 'c' + i); ops.push('v' + solution[i], 'c' + i); if (!last) ops.push('v' + solution[i]); } });
  }
  for (let k = 0; k < 250; k++) {
    const x = R(100), empty = level.map((v, i) => v ? -1 : i).filter(i => i >= 0);
    if (x < 45) ops.push('c' + (R(5) ? empty[R(empty.length)] : R(n * n)));
    else if (x < 78) ops.push('v' + (1 + R(n))); else if (x < 84) ops.push('n'); else if (x < 88) ops.push('d');
    else if (x < 93) ops.push('u'); else if (x < 96) ops.push('r'); else if (x < 99 || k < 200) ops.push('h'); else ops.push('x');
  }
  games.push({ n, level, solution, prefs, ops }); lines.push([n, level.join(','), prefs.map(Number).join(''), ops.join(',')].join(';'));
}
const r = spawnSync('java', ['-cp', process.argv[2], 'Runner'], { input: lines.join('\n') + '\n', maxBuffer: 1 << 30 });
if (r.status) { console.error(String(r.stderr)); process.exit(1); }
const out = String(r.stdout).trim().split('\n');
if (process.env.REPLAY) { // Aufzeichnung für :core schreiben
  const h = require('crypto'), z = require('zlib'); let p = 0;
  const rec = games.map((g, i) => { const [n, lev, pr, ops] = lines[i].split(';'), part = out.slice(p, p += g.ops.length); return [n, lev, pr, g.solution.join(','), ops, h.createHash('sha256').update(part.map(l => l + '\n').join('')).digest('hex')].join(';'); });
  require('fs').writeFileSync(process.env.REPLAY, z.gzipSync(rec.join('\n') + '\n'));
}
let k = 0, solved = 0, conf = 0, undoConf = 0;
for (const g of games) {
  const e = new Engine(g.n, g.level, g.solution, { autoNotes: g.prefs[0], inputError: g.prefs[1], timerReset: g.prefs[2] });
  e.onSolved = () => solved++;
  g.ops.forEach((o, s) => {
    const v = +o.slice(1);
    ({ c: () => e.selectCell(Math.floor(v / g.n), v % g.n), v: () => e.selectValue(v), n: () => e.note = !e.note, d: () => e.deleteSelected(), u: () => e.undo(), r: () => e.redo(), h: () => e.hint(), x: () => e.resetLevel() })[o[0]]();
    const err = [...new Set(e.errors.map(([a, b]) => Math.min(a, b) + '-' + Math.max(a, b)))].sort().join(' ');
    if (err) conf++;
    const mine = e.val.map((x, i) => x + '.' + e.notes[i] + ' ').join('') + '|' + [e.row, e.col, e.selectedValue, e.highlight, e.note, e.canUndo(), e.canRedo(), e.usedHints].join(',') + '|' + err;
    if (mine !== out[k]) { console.log('ABWEICHUNG', g.n, g.prefs, 'Schritt', s, g.ops.slice(Math.max(0, s - 5), s + 1), '\nOriginal', out[k].split('|').slice(1), '\nMockup  ', mine.split('|').slice(1)); process.exit(1); }
    k++;
  });
}
console.log(`${k} Eingaben in ${games.length} Partien identisch (${solved}x gelöst, ${conf} Zustände mit Konflikt)`);
