# Changelog

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

### Fixed

- Easy 9×9 puzzles no longer form swastika-like patterns. Their givens are now mirrored instead of rotated, and every
  new puzzle is checked for such patterns. Puzzles already prepared by 0.1.0 are checked as well.

## [0.1.0] - 2026-12-30

First release.

### Added
- Sudoku with the input logic of Privacy Friendly Sudoku: cell first, number first, notes, undo, hints, conflict marks
- 6×6, 9×9, 12×12 and 16×16 in four levels, with a small stock of ready puzzles
- Sudoku of the day, your own sudoku, import and sharing by link
- Saved games, statistics, six sets of symbols
- Light and dark design in the colours of your wallpaper, landscape and tablet layout, large text, labels for TalkBack
- English and German

### Different from Privacy Friendly Sudoku
- Conflicts are also marked after undo and redo
- With *Input errors* off, a full but wrong board stays unmarked; the line below the board says so instead

[Unreleased]: https://github.com/freiversum/neunerlei/compare/v0.1.0...HEAD
[0.1.0]: https://github.com/freiversum/neunerlei/releases/tag/v0.1.0
