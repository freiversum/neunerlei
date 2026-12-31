<p align="center">
  <img src="docs/icon.png" alt="Neunerlei icon" width="128" height="128">
</p>

<h1 align="center">Neunerlei</h1>

<p align="center"><strong>Sudoku for Android that stays out of your way.</strong></p>

<p align="center">
  Plays like Privacy Friendly Sudoku, drawn from scratch in Material 3 Expressive.
  No permissions, no network access, no ads.
</p>

<p align="center">
  <a href="https://github.com/freiversum/neunerlei/releases/latest"><strong>Download APK</strong></a>
  &nbsp;·&nbsp;
  <a href="CHANGELOG.md">Changelog</a>
</p>

<p align="center">
  <img src="docs/screenshots/game.webp" alt="A 9×9 game with a selected cell and pencil notes" width="16%">
  <img src="docs/screenshots/hint.webp" alt="A hint in two steps: the 6 must go in one of the coloured cells" width="16%">
  <img src="docs/screenshots/digit-first.webp" alt="Number first: the 5 is locked and fills every cell you tap" width="16%">
  <img src="docs/screenshots/home.webp" alt="Start screen with a saved game, the sudoku of the day and size and difficulty" width="16%">
  <img src="docs/screenshots/win.webp" alt="The screen after solving a puzzle, with the new best time and how much faster it was" width="16%">
  <img src="docs/screenshots/stats.webp" alt="Statistics with the latest record and the best times of all four levels" width="16%">
</p>

## What it does

- **Two ways to enter numbers.** Tap a cell and then a number, or lock a number and tap every cell it belongs in. Pencil notes work both ways.
- **Four sizes, four levels.** 6×6, 9×9, 12×12 and 16×16, from easy to expert. Puzzles are generated on your phone.
- **Sudoku of the day.** One puzzle a day, the same for everyone who plays it.
- **Your own sudoku.** Type one in from a newspaper, or import and share puzzles as a link.
- **Help when you want it.** Hints show the next cell and explain why. Highlighting, conflict marks and the timer can be
  turned off.
- **As many saved games as you like.**
- **Your records.** Best times for every size and level, your five fastest games, how your times develop, and streaks.
- **Your colours.** The app takes its colours from your wallpaper, in light and dark. Six sets of symbols, from digits to Greek letters.

## At a glance

| | |
|---|---|
| **Runs on** | Android 14 or newer, phones and tablets, no Google services needed |
| **Languages** | English and German |
| **Permissions** | none, not even internet access |
| **Costs** | nothing, no ads |
| **Licence** | GPL-3.0-or-later |

## Install

1. Download `neunerlei-<version>.apk` from the [latest release](https://github.com/freiversum/neunerlei/releases/latest).
2. Open it on your phone. Android asks once whether your browser may install apps.
3. Later versions install over the old one and keep your games.

## Questions

<details>
<summary><strong>How does it relate to Privacy Friendly Sudoku?</strong></summary>

[Privacy Friendly Sudoku](https://github.com/SecUSo/privacy-friendly-sudoku) by the
SECUSO research group is the model for how this app plays. The game logic is a
port of its code and is tested against the original. The interface is new.
Neunerlei is an independent project and not affiliated with SECUSO.

</details>

<details>
<summary><strong>Does it behave exactly the same?</strong></summary>

Entering numbers and notes does. Two details about conflict marks differ on
purpose, see [how the game behaves](docs/BEHAVIOUR.md#differences-from-the-original).

</details>

<details>
<summary><strong>Where are my games stored?</strong></summary>

Only on your phone. If you use Android's own backup, it includes them. See the
[privacy notes](PRIVACY.md).

</details>

## More

- [How the game behaves](docs/BEHAVIOUR.md): the input rules in detail
- [Technical notes](docs/TECHNICAL.md): building, testing, signing
- [Privacy notes](PRIVACY.md), [changelog](CHANGELOG.md) and [licences](LICENSES.md)
- Found a bug or missing something? [Open an issue](https://github.com/freiversum/neunerlei/issues)

Neunerlei is AI-assisted: the code was written with AI assistance, following my
directions. I made the decisions and tried the app on my own phone.

## License

Copyright (C) 2026 Christoph Langner

Game logic based on Privacy Friendly Sudoku, Copyright (C) 2016-2018 Christopher Beckmann
and Timm Lippert, Copyright (C) 2018-2021 Christopher Beckmann. Puzzle generator: QQWing,
Copyright (C) 2006-2014 Stephen Ostermiller and contributors.

This program is free software: you can redistribute it and/or modify it under the
terms of the GNU General Public License as published by the Free Software
Foundation, either version 3 of the License, or (at your option) any later version.
See [LICENSE](LICENSE).
