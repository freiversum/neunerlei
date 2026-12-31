# Technical notes

Kotlin, Jetpack Compose, Material 3 Expressive with dynamic colours. Code comments and the design mockup are in German.

| Folder | Content |
|---|---|
| `core/` | Game logic (`Engine`), records and streaks (`Records`), puzzles (`Puzzles`), links (`BoardCode`), QQWing; plain Kotlin/JVM |
| `app/` | Interface: `AppModel` (state), `Store` (one JSON file), `ui/` |
| `mockups/` | HTML mockup that served as the design draft, and the comparison with the original's Java code |
| `tools/` | Device tests, screenshots, licence report |

## Build

```bash
./gradlew :app:assembleDebug
```

Needs a JDK 17 or newer and the Android SDK 37.

## Test

- `./gradlew :core:test` replays 101000 inputs recorded from the original's unmodified Java code in 400 games and compares
  every state. It also covers the generator, the sudoku of the day and links.
- `mockups/test/run.sh <clone of SecUSo/privacy-friendly-sudoku>` creates that comparison from scratch.
- `ANDROID_SERIAL=… python3 tools/geraetetest.py <picture folder>` plays a whole game by touch in the debug app.
  `hinweise.py` checks explained hints, notes and the saved undo history, `konflikte.py` checks the conflict marks, `rekorde.py` checks records and streaks (emulator or test build only, replaces the app's data), `ansichten.py` photographs all sizes and pages. The device must be unlocked
  and set to German. **These scripts start and finish games in the debug app.**
  Build with `-PdebugSuffix=.test` and set `PKG=de.linuxundich.neunerlei.test` to keep them away from your own games.

## Release

The release build is unsigned unless these properties are set in `~/.gradle/gradle.properties`, outside the repository:

```
NEUNERLEI_STORE_FILE=/path/to/keystore
NEUNERLEI_STORE_PASSWORD=…
NEUNERLEI_KEY_ALIAS=neunerlei
NEUNERLEI_KEY_PASSWORD=…
```

`tools/create-signing-key.sh` creates a key with a random password and enters all four.

1. Set `NEUNERLEI_VERSION` in `gradle.properties`, date the changelog entry, add
   `fastlane/metadata/android/*/changelogs/<versionCode>.txt` (0.1.0 is 100, 1.2.3 is 10203).
2. `./gradlew :core:test :app:assembleRelease`
3. Tag `v<version>` and attach the APK as `neunerlei-<version>.apk` with its SHA-256 checksum.
