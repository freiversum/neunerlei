# Changelog

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

### Added

- Link to [freiversum](https://freiversum.de/en/) in the settings. It opens in your browser; the app itself still has no
  network access.

## [0.2.0] - 2026-12-31

### Added

- Hints that explain: with no empty cell selected, the bulb marks the next cell that can be solved, a second tap says why.
  On harder puzzles it goes through the steps one by one. With an empty cell selected, it solves that cell as before.
- Number keys show how often each number is still missing. Can be turned off in the settings.
- Menu entry *Fill in all notes*. Your own notes stay, and one undo takes everything back.
- Undo and redo still work after leaving a game or restarting the app.

### Fixed

- Highlighted notes were hard to see in the selected cell, and on coloured cells in dark mode.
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

[Unreleased]: https://github.com/freiversum/neunerlei/compare/v0.2.0...HEAD
[0.2.0]: https://github.com/freiversum/neunerlei/compare/v0.1.0...v0.2.0
[0.1.0]: https://github.com/freiversum/neunerlei/releases/tag/v0.1.0
