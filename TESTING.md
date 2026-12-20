# Testing

## Automated suites

| Suite | Location | How to run | What it covers |
|---|---|---|---|
| Engine | `engine/src/test` | `./gradlew :engine:test` | arrow movement and encoding, collision detection (blocked / clear / self-intersection / overlap), snake exit tracks, lives, failure, extra life, relax mode, completion, undo, hint accuracy (every hint escapes, until the board is clear), hint limits, save/restore, accuracy, solver cycle detection, generator determinism, every silhouette, codec round-trip, harder tiers are deeper, daily/relax/expert/endless puzzles, star ratings, coin rules, 7-day login calendar, daily streaks and monthly trophies, achievements |
| Level pack | `LevelCatalogTest` | part of `:engine:test` | **all 1,000 shipped levels** decoded, validated by the independent solver, checked for duplicates and tier ranges, and replayed move by move through the real game engine; the pack must match the generator byte-for-byte; levels beyond 1,000 |
| 10,000 seeds | `GeneratorAndSolverTest.tenThousandSeedsAreAllSolvable` | part of `:engine:test` | 10,000 puzzles from distinct seeds across all 8 tiers (every 7th with a silhouette) — zero invalid, ≥ 9,950 unique |
| App unit | `app/src/test` (Robolectric, in-memory Room, temp DataStore) | `./gradlew testDebugUnitTest` | starting balances, duplicate-reward prevention, replays don't pay twice, best star rating kept, chapter bonus once, free hints every 10 levels, daily reward once, achievement unlocking (incl. Fresh Look needs a bought theme), save and exact restore of an unfinished puzzle, consumables never negative, theme unlock + persistence, settings persistence, login reward once per day / reset on a missed day, reset progress keeps settings |
| Instrumented | `app/src/androidTest` | `./gradlew connectedDebugAndroidTest` (device/emulator) | app launches to tutorial/home; a full walkthrough of every main screen (tutorial, home, Classic level, game modes, Expert board incl. a real tap, Relax board, daily calendar, themes, achievements, levels, shop, settings) that also captures store screenshots |
| Lint | — | `./gradlew lintDebug` | Android lint, `abortOnError = true` |

## Results (GitHub Actions, commit `79eb703`, 20 December 2026)

These numbers come from the CI runs, not from estimates.

**Android CI** (`.github/workflows/android.yml`, ubuntu-latest, JDK 17, Gradle 8.14.3, AGP 8.11.1):

| Step | Result |
|---|---|
| `:engine:test` | **45 tests, 0 failures** (CollisionAndMovement 8, GeneratorAndSolver 10, LevelCatalog 6, PuzzleSession 15, Rules 6) |
| `testDebugUnitTest` | **15 tests, 0 failures** (PersistenceAndRewards 9, ThemesAndLogin 6) |
| `lintDebug` | **0 errors**, 30 warnings, 1 hint |
| `assembleDebug` | success — `app-debug.apk` 17.84 MB |
| `bundleRelease` (R8 + resource shrinking) | success — `app-release.aab` 7.68 MB (unsigned in CI: no keystore configured) |

**Instrumented tests and screenshots** (`.github/workflows/instrumented.yml`, API 34 `google_apis` x86_64 emulator, Pixel 6 profile):

| Test | Result |
|---|---|
| `AppLaunchTest.packageNameIsCorrect` | passed |
| `AppLaunchTest.appStartsAndReachesTutorialOrHome` | passed |
| `StoreScreenshotTest.captureStoreScreens` | passed, 14 screenshots captured, crash buffer empty |

Earlier emulator runs exposed flaky navigation in the walkthrough (fresh emulators show a "Pixel Launcher isn't
responding" dialog) and, once, an instrumentation "Process crashed" result whose logs were not captured; the
workflow now records the device crash buffer, and subsequent runs were clean.

Locally, the engine suite was also compiled with `kotlinc` 2.1.21 and run with JUnit 4.13.2: 45/45 passed in ~14 s,
including the 10,000-seed test and validation of the 1,000 levels.

## Not yet covered
- Physical devices and tablets: only the API 34 phone emulator has been exercised. Test on a low-end
  API 24–26 device and a 10" tablet before release.
- Real AdMob fill and the UMP consent form in the EEA (CI uses test IDs from a US runner).
- Long play sessions on the largest Grandmaster boards for frame-time measurement (use Android Studio's profiler
  or `adb shell dumpsys gfxinfo com.mobitech.arrovexa`).

## Running the emulator workflow
Actions → *Instrumented tests and screenshots* → **Run workflow**, or push a commit to the `ci/instrumented`
branch. Raw device captures are force-pushed to the `store-screenshots` branch; turn them into store art with
`python3 tools/branding/make_store_screenshots.py <captures_dir>`.
