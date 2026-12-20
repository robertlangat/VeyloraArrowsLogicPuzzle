# Setup

## Requirements
- Android Studio Narwhal (2025.1) or newer, or the command line with **JDK 17**.
- Android SDK Platform 36 and Build-Tools (Android Studio installs them on first sync).
- Internet access for the first Gradle sync (Google Maven, Maven Central, Gradle Plugin Portal).

## Open and run
1. Clone: `git clone https://github.com/robertlangat/VeyloraArrowsLogicPuzzle.git`
2. Open the folder in Android Studio and let Gradle sync.
3. Select the `app` configuration and run on a device or emulator (API 24+).

The debug build installs as `com.mobitech.arrovexa.debug` with the name "Arrovexa: Arrow Tap Puzzle"
and always shows Google's **test** ads.

## Modules
| Module | Type | Purpose |
|---|---|---|
| `:engine` | Kotlin/JVM library | Puzzle model, collision, solver, generator, levels, rules. No Android code. |
| `:app` | Android application | UI, persistence, audio, ads. Depends on `:engine`. |

## Useful tasks
| Command | What it does |
|---|---|
| `./gradlew :engine:test` | Engine tests incl. validation of all 1,000 shipped levels and 10,000 generated seeds |
| `./gradlew :engine:exportLevels` | Regenerates and re-validates `app/src/main/assets/levels/classic_v1.txt` |
| `./gradlew testDebugUnitTest` | App unit tests (Robolectric) |
| `./gradlew lintDebug` | Android lint |
| `./gradlew assembleDebug` | Debug APK |
| `./gradlew bundleRelease` | Release AAB (see RELEASE_GUIDE.md for signing) |

## Regenerating assets
- Branding PNGs: `pip install cairocffi && python3 tools/branding/generate_branding.py`
- Audio: `pip install numpy scipy` and ffmpeg with libvorbis, then `python3 tools/audio/generate_audio.py`

## Configuration that lives outside the repo
- Release signing: `keystore.properties` (git-ignored) or CI secrets — RELEASE_GUIDE.md.
- Production AdMob IDs: Gradle properties — ADMOB_SETUP.md.
