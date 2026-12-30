# How the game behaves

The rules below were read from the source of Privacy Friendly Sudoku and are binding for this app.

| Situation | What happens |
|---|---|
| Nothing selected, tap a cell | The cell is selected. If it holds a number, that number is highlighted everywhere; an empty cell keeps the previous highlight |
| Tap the selected cell again | Selection and highlight are cleared |
| Free cell selected, tap a number | The number is entered and the cell stays selected. The same number again has no effect |
| Given cell selected, tap a number | No effect; the same goes for delete and hint |
| Nothing selected, tap a number | The number stays locked and every tapped cell is filled. The same number again ends this, another number switches |
| Notes mode | Both ways toggle notes. On a filled cell this removes the number. The number keys show smaller digits |
| Entering a number | Clears the cell's notes and, unless switched off, the same note in the row, column and block |
| Delete | Clears number and notes of the selected cell; no effect while a number is locked |
| Undo and redo | Whole board states; steps that changed nothing do not count; the selection stays |
| Hint | Needs a selected free cell, otherwise it is explained. Asks only the first time |
| Conflict | Same number in a row, column or block: circles joined by a line. Wrong numbers without a conflict are not reported |
| Number complete | The key is coloured once the number appears often enough, even if misplaced. It still works |
| Touch | Cells react when the finger lands, keys when it lifts |

## Differences from the original

- After undo or redo, the original does not mark a conflict that came back. Here conflicts always match the board.
- With *Input errors* off, the original still marks conflicts once the board is full. Here nothing is marked;
  the line below the board says that the sudoku is not solved correctly yet.
- Givens of easy 9×9 puzzles are mirrored. The original rotates them by 90 degrees, which can form swastikas.
  New puzzles are also checked for such patterns; the sudoku of the day stays identical to the original.
- 12×12 and 16×16 are available in all levels. Where the generator finds no puzzle of the right level in time,
  clues from the solution are added until it fits.
