#!/bin/sh
# Aufruf: ./run.sh <Klon von SecUSo/privacy-friendly-sudoku>
set -e; for d in /usr/lib/jvm/*/bin; do [ -x "$d/javac" ] && PATH="$d:$PATH"; done;  cd "$(dirname "$0")"; O=$(mktemp -d); J="$1/app/src/main/java/org/secuso/privacyfriendlysudoku"
javac -nowarn -d "$O" $(find stubs -name '*.java') "$J"/controller/GameController.java "$J"/controller/UndoRedoManager.java "$J"/controller/QQWingController.java \
  "$J"/controller/Symbol.java "$J"/controller/helper/GameInfoContainer.java "$J"/controller/qqwing/*.java "$J"/game/*.java "$J"/game/listener/*.java Runner.java
node diff.js "$O"
