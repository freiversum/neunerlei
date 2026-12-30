/* Spielkern: Verhalten 1:1 nach GameController, GameCell, GameBoard, UndoRedoManager und
   SudokuFieldLayout aus Privacy Friendly Sudoku (SECUSO, GPL-3.0). Reihenfolge der Aufrufe
   absichtlich wie im Original, geprüft mit test/. */
class Engine {
  static TYPES = { 6: [2, 3], 9: [3, 3], 12: [3, 4], 16: [4, 4] }; // Blockhöhe, Blockbreite
  constructor(size, level, solution, prefs = {}) {
    this.n = size; [this.sh, this.sw] = Engine.TYPES[size];
    this.prefs = Object.assign({ autoNotes: true, inputError: true, timerReset: true }, prefs);
    this.solution = solution;
    this.fixed = level.map(v => v > 0);
    this.val = level.slice();
    this.notes = level.map(() => 0);           // Bitmaske
    this.row = -1; this.col = -1;
    this.selectedValue = 0; this.highlight = 0; this.note = false;
    this.errors = []; this.usedHints = 0; this.solved = false; this.time = 0;
    this.states = [this.snap()]; this.active = 0;
    this.onSolved = () => {};
  }
  idx(r, c) { return r * this.n + c; }
  snap() { return { val: this.val.slice(), notes: this.notes.slice() }; }
  valid(v) { return v > 0 && v <= this.n; }

  /* --- Zelle --- */
  cellSet(i, v) { if (this.fixed[i]) return; this.notes[i] = 0; this.val[i] = v; this.changed(); }
  cellToggleNote(i, v) { if (this.fixed[i]) return; this.notes[i] ^= 1 << (v - 1); this.changed(); }

  changed() {
    this.errors = this.errors.filter(([a, b]) => this.val[a] === this.val[b]);
    if (this.val.every(v => v > 0)) {
      this.errors = this.allConflicts();
      if (!this.errors.length && !this.solved) { this.solved = true; this.onSolved(); this.resetSelects(); }
    } else this.solved = false;
  }
  units(i) {
    const n = this.n, r = Math.floor(i / n), c = i % n, R = [], C = [], S = [];
    for (let k = 0; k < n; k++) { R.push(r * n + k); C.push(k * n + c); }
    const r0 = r - r % this.sh, c0 = c - c % this.sw;
    for (let a = 0; a < this.sh; a++) for (let b = 0; b < this.sw; b++) S.push((r0 + a) * n + c0 + b);
    return [R, C, S];
  }
  connected(i) { return new Set(this.units(i).flat()); }
  allConflicts() {
    const out = [], seen = new Set();
    for (let i = 0; i < this.val.length; i++) for (const j of this.connected(i))
      if (j > i && this.val[i] === this.val[j] && !seen.has(i + '-' + j)) { seen.add(i + '-' + j); out.push([i, j]); }
    return out;
  }

  /* --- Controller --- */
  setValue(r, c, v) {
    const i = this.idx(r, c);
    if (this.fixed[i] || !this.valid(v)) return;
    this.cellSet(i, v);
    if (this.prefs.autoNotes) for (const j of this.connected(i)) if (!this.fixed[j]) this.notes[j] &= ~(1 << (v - 1));
    if (this.prefs.inputError) for (const j of this.connected(i))
      if (j !== i && this.val[i] && this.val[i] === this.val[j]
          && !this.errors.some(([a, b]) => (a === i && b === j) || (a === j && b === i))) this.errors.push([i, j]);
  }
  toggleNote(r, c, v) {
    const i = this.idx(r, c);
    if (this.val[i] > 0) this.cellSet(i, 0);   // Notiz auf gefülltem Feld entfernt den Wert
    this.cellToggleNote(i, v);
  }
  validCell() { return this.row !== -1 && this.col !== -1 && !this.fixed[this.idx(this.row, this.col)]; }
  selectCell(r, c) {
    if (this.selectedValue !== 0) {            // Zahl zuerst: Feld direkt füllen
      if (this.note) this.toggleNote(r, c, this.selectedValue); else this.setValue(r, c, this.selectedValue);
      this.addState();
    } else if (this.row === r && this.col === c) {
      this.row = this.col = -1; this.highlight = 0;
    } else {
      this.row = r; this.col = c;
      const v = this.val[this.idx(r, c)];
      if (v !== 0) this.highlight = v;         // leeres Feld lässt die alte Hervorhebung stehen
    }
  }
  selectValue(v) {
    if (this.validCell()) {                    // Feld zuerst
      if (this.note) { this.toggleNote(this.row, this.col, v); this.addState(); this.highlight = v; }
      else if (this.val[this.idx(this.row, this.col)] !== v) {
        this.setValue(this.row, this.col, v); this.addState(); this.highlight = v;
      }
    } else if (this.row === -1 && this.col === -1) {
      if (v === this.selectedValue) this.selectedValue = this.highlight = 0;
      else this.selectedValue = this.highlight = v;
    }                                          // vorgegebenes Feld gewählt: Taste ohne Wirkung
  }
  deleteSelected() { if (this.validCell()) { this.cellSet(this.idx(this.row, this.col), 0); this.addState(); } }
  hint() {
    if (!this.validCell()) return false;
    const v = this.solution[this.idx(this.row, this.col)];
    this.setValue(this.row, this.col, v); this.addState(); this.highlight = v; this.usedHints++;
    return true;
  }
  resetSelects() { this.row = this.col = -1; this.selectedValue = this.highlight = 0; }
  resetLevel() {
    for (let i = 0; i < this.val.length; i++) this.cellSet(i, 0);
    if (this.prefs.timerReset) { this.time = 0; this.states = [this.snap()]; this.active = 0; } else this.addState();
  }
  count(v) { return this.val.filter(x => x === v).length; }

  /* --- Undo/Redo: Schnappschüsse des ganzen Bretts --- */
  addState() {
    const s = this.snap(), a = this.states[this.active];
    if (s.val.every((v, i) => v === a.val[i]) && s.notes.every((v, i) => v === a.notes[i])) return;
    this.states.length = this.active + 1; this.states.push(s); this.active++;
  }
  canUndo() { return this.active > 0; }
  canRedo() { return this.active < this.states.length - 1; }
  undo() { if (this.canUndo()) this.apply(this.states[--this.active]); }
  redo() { if (this.canRedo()) this.apply(this.states[++this.active]); }
  apply(s) {
    for (let i = 0; i < this.val.length; i++) if (!this.fixed[i]) { this.cellSet(i, s.val[i]); if (!s.val[i]) this.notes[i] = s.notes[i]; }
  }

  /* --- Darstellung: Rangfolge wie SudokuFieldLayout.onHighlightChanged --- */
  cellState(i, p = {}) {
    const sel = this.row === -1 ? -1 : this.idx(this.row, this.col), h = this.highlight;
    if (i === sel) return this.fixed[i] ? 'selfixed' : 'selected';
    if (h && ((p.vals !== false && this.val[i] === h) || (p.notes !== false && this.notes[i] >> (h - 1) & 1))) return 'value';
    if (p.connected !== false && this.validCell() && this.connected(sel).has(i)) return 'connected';
    return 'default';
  }
}

/* Platzhalter-Generator nur fürs Mockup (Muster mischen, Vorgaben entfernen, solange Singles reichen). */
const Gen = {
  rng(seed) { return () => { seed |= 0; seed = seed + 0x6D2B79F5 | 0; let t = Math.imul(seed ^ seed >>> 15, 1 | seed); t = t + Math.imul(t ^ t >>> 7, 61 | t) ^ t; return ((t ^ t >>> 14) >>> 0) / 4294967296; }; },
  make(n, clues, seed) {
    const [h, w] = Engine.TYPES[n], rnd = Gen.rng(seed);
    const mix = a => { for (let i = a.length - 1; i > 0; i--) { const j = Math.floor(rnd() * (i + 1)); [a[i], a[j]] = [a[j], a[i]]; } return a; };
    const seq = k => [...Array(k).keys()];
    const lines = (groups, len) => mix(seq(groups)).flatMap(g => mix(seq(len)).map(x => g * len + x));
    const rows = lines(n / h, h), cols = lines(n / w, w), dig = mix(seq(n));
    const sol = []; for (const r of rows) for (const c of cols) sol.push(dig[(w * (r % h) + Math.floor(r / h) + c) % n] + 1);
    const helper = new Engine(n, sol, sol);
    const peers = sol.map((_, i) => [...helper.connected(i)].filter(j => j !== i));
    const units = []; for (let k = 0; k < n; k++) { units.push(helper.units(k * n)[0], helper.units(k)[1]); }
    for (let r = 0; r < n; r += h) for (let c = 0; c < n; c += w) units.push(helper.units(r * n + c)[2]);
    const full = 2 ** n - 1;
    const solvable = p => {
      const v = p.slice(), cand = v.map(x => x ? 0 : full);
      const put = (i, x) => { v[i] = x; cand[i] = 0; for (const j of peers[i]) cand[j] &= ~(1 << (x - 1)); };
      p.forEach((x, i) => x && put(i, x));
      for (let go = true; go;) {
        go = false;
        for (let i = 0; i < v.length; i++) if (!v[i]) { const m = cand[i]; if (!m) return false; if (!(m & (m - 1))) { put(i, 32 - Math.clz32(m)); go = true; } }
        for (const u of units) { let one = 0, two = 0; for (const i of u) { two |= one & cand[i]; one |= cand[i]; }
          let s = one & ~two; while (s) { const b = s & -s; s ^= b; const i = u.find(i => cand[i] & b); if (i !== undefined) { put(i, 32 - Math.clz32(b)); go = true; } } }
      }
      return v.every(Boolean);
    };
    const p = sol.slice(); let left = p.length;
    for (const i of mix(seq(p.length))) { if (left <= clues) break; const old = p[i]; p[i] = 0; if (solvable(p)) left--; else p[i] = old; }
    return { level: p, solution: sol };
  }
};
if (typeof module !== 'undefined') module.exports = { Engine, Gen };
