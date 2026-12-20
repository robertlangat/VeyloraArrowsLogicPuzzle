# Arrovexa: Arrow Tap Puzzle

> **Tap Smart. Think Ahead. Clear Every Arrow.**

Arrovexa is a relaxing single-player logic puzzle for Android by **Mobitech Technologies Limited**.
Each board is packed with arrows of different lengths and shapes. Tap an arrow and it slides out
along its own body — but only if nothing blocks the path in front of its head. Clear every arrow to win.

| | |
|---|---|
| Package | `com.mobitech.arrovexa` |
| Version | 1.0.0 (code 1) |
| Platform | Android 7.0 (API 24) and later, portrait, offline playable |
| Stack | Kotlin · Jetpack Compose · Compose Canvas · MVVM · Room · DataStore · Hilt · Navigation Compose · Material 3 |
| Monetisation | Google Mobile Ads (banner, interstitial, rewarded) with Google UMP consent — test IDs by default |

## Features

- **Puzzle engine** in a separate pure-Kotlin module (`engine/`) with grid collision detection, snake-like
  exit paths, lives, hints, undo, star ratings and save/restore — no Android dependencies, unit tested.
- **1,000 shipped levels** (8 hand-designed + 992 generated), every one validated by an independent solver.
  Levels past 1,000 are generated deterministically from their seed, so the catalogue can grow past 10,000.
- **19 silhouette boards** (heart, star, butterfly, flower, cat, fish, rocket, mountains, letters, numbers…).
- **Five modes**: Classic, Daily Challenge (calendar, streaks, monthly trophies), Relax (unlimited lives),
  Expert (large winding boards, one hint per puzzle), Endless (record of the longest run).
- **Economy**: coins, hints, undos, extra lives, shop, 7-day login calendar, 10 unlockable themes,
  34 achievements, all rewards protected against duplication by a keyed reward ledger.
- **Polish**: animated splash, interactive tutorial, confetti, animated hearts and stars, pinch-zoom and pan,
  dark mode, reduced-motion mode, guide lines, English / Español / Français / Kiswahili.
- **Original assets**: vector icon, raster store assets, Poppins typeface (OFL), and sound effects and music
  synthesised from scratch by `tools/audio/generate_audio.py`.

## Project layout

```text
engine/                         pure Kotlin/JVM puzzle engine (reusable for a future iOS port)
  com.mobitech.arrovexa.game
    engine/     Model (Cell, Arrow, Board, Puzzle), PuzzleSession, ArrowPath
    collision/  CollisionDetector
    solver/     PuzzleSolver (independent validator)
    generator/  PuzzleGenerator, SeededRandom, ShapeMasks
    levels/     LevelCatalog, LevelCodec, HandcraftedLevels, ModePuzzles, LevelPackExporter
    rules/      StarRating, Economy, DailyLoginRules, DailyChallengeRules, Achievements
app/                            Android application
  com.mobitech.arrovexa
    data/        database, dao, entities, preferences, repository
    domain/      models, repositories, usecases
    game/        renderer (BoardView), animation (BoardAnimator)
    ui/          splash, onboarding, home, gameplay, challenges, achievements, themes, shop,
                 settings, levels, modes, components, theme
    monetization/ admob, consent
    audio/  navigation/  di/  utils/
  src/main/assets/levels/classic_v1.txt   the validated level pack
tools/branding, tools/audio     asset generators
branding/                       Play Store icon (512×512) and feature graphic (1024×500)
```

## Build

```bash
./gradlew :engine:test          # engine + all 1,000 levels + 10,000 generated seeds
./gradlew testDebugUnitTest     # app unit tests (Robolectric, in-memory Room)
./gradlew lintDebug
./gradlew assembleDebug         # app/build/outputs/apk/debug/
./gradlew bundleRelease         # app/build/outputs/bundle/release/
```

See [SETUP.md](SETUP.md), [TESTING.md](TESTING.md), [ADMOB_SETUP.md](ADMOB_SETUP.md),
[LEVEL_GENERATION.md](LEVEL_GENERATION.md), [RELEASE_GUIDE.md](RELEASE_GUIDE.md),
[PLAY_STORE_LISTING.md](PLAY_STORE_LISTING.md), [PRIVACY_POLICY.md](PRIVACY_POLICY.md) and [CHANGELOG.md](CHANGELOG.md).

Continuous integration (`.github/workflows/android.yml`) runs the engine tests, app unit tests, lint,
`assembleDebug` and `bundleRelease` on every push and uploads the APK, AAB and reports as artifacts.
A second workflow (`instrumented.yml`) runs the instrumented tests on an API 34 emulator and captures store
screenshots. Current results are in [TESTING.md](TESTING.md).

![Store screenshots](branding/screenshots/store_03_expert_after_tap.png)

## Licences

Game code and assets © Mobitech Technologies Limited. The Poppins typeface is used under the SIL Open
Font License 1.1 (see `third_party/OFL-Poppins.txt`).
