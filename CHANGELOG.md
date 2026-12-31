# Changelog

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

## [0.3.1] - 2026-12-31

### Fixed

- TalkBack: titles are marked as headings, so you can jump between sections, and the best time of a level is read as one item.

## [0.3.0] - 2026-12-31

### Added

- Statistics put your records first: the latest record on top, all four best times at a glance, each with its date.
- Tap a best time to see your five fastest games and how your times have developed.
- Streaks and highs: days played in a row, games without hints in a row, most sudokus in one day.
- After a game, the app shows how much faster you were than before, or how far behind your best time.
- Link to [freiversum](https://freiversum.de/en/) in the settings. It opens in your browser; the app itself still has no
  network access.

### Changed

- Best times and counters from earlier versions are kept. The app now also saves each solved game with its date, so the
  list of fastest games, the history and most streaks start with this version.

### Fixed

- In landscape, the screen after a solved game had no room for the time and the lower button.
- With very large text, the lower button on that screen was cut off.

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

[Unreleased]: https://github.com/freiversum/neunerlei/compare/v0.3.1...HEAD
[0.3.1]: https://github.com/freiversum/neunerlei/compare/v0.3.0...v0.3.1
[0.3.0]: https://github.com/freiversum/neunerlei/compare/v0.2.0...v0.3.0
[0.2.0]: https://github.com/freiversum/neunerlei/compare/v0.1.0...v0.2.0
[0.1.0]: https://github.com/freiversum/neunerlei/releases/tag/v0.1.0
