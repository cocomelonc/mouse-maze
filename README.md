# Mouse Maze

**Author:** `cocomelonc`<br>
**Copyright:** © 2026 cocomelonc (Zhassulan Zhussupov)

Mouse Maze is a calm, one-finger Android tilemap game for children. Guide a
little mouse through ten handcrafted mazes, collect three pieces of cheese,
then enter the cozy mouse hole. There are no ads, analytics, accounts,
purchases, trackers, network calls, timers, lives, or game-over screens.

The game starts in English and includes an in-game `EN / RU` language switch.
Latin and Cyrillic use the same bundled Nunito typeface.

| English | Русский |
|---|---|
| ![English title screen](art/screenshots/title-en.png) | ![Russian title screen](art/screenshots/title-ru.png) |

![Gentle Nook gameplay](art/screenshots/01-gentle-nook.png)

The pause card reserves 72 logical pixels of horizontal content padding and
uses a smooth fade-and-scale entrance. English and longer Russian text are
measured and fitted inside the same safe margins.

![Russian pause card with safe margins](art/screenshots/pause-ru.png)

## Gameplay

- Tap any reachable floor tile; the mouse follows a shortest safe route.
- Soft walls and wooden crates block movement.
- Collect all three cheese pieces in any order.
- The mouse hole glows when it is ready; walk into it to finish the level.
- Progress is stored locally. There is no pressure or failure state.

## Ten mazes

- **Gentle Nook** — a spacious first maze with one long central wall.
- **Biscuit Bend** — short turns introduce route planning.
- **Pantry Path** — narrow pantry corridors with gentle detours.
- **Ribbon Rooms** — small connected rooms in a rose palette.
- **Cozy Crates** — wooden crates join the soft maze walls.
- **Blueberry Turn** — a quiet violet maze with longer corridors.
- **Minty Maze** — compact branches in calm mint colors.
- **Peach Passage** — warm rooms and one central crate.
- **Moonlit Hall** — a soft evening palette and winding hallway.
- **Golden Hideaway** — a final maze combining the learned patterns.

Every level is a real 14×8 tilemap. Automated tests flood-fill every map,
prove that all 30 cheese pieces and all ten holes are reachable, and complete
the entire journey through the production game rules.

## Deliberately small and private

- Native Java and hardware-accelerated Android Canvas.
- No game engine, runtime dependency, downloaded tileset, or image-license risk.
- Original procedural effects and calm music; no sampled audio files or codecs.
- One activity, one custom view, and a pure-Java gameplay core.
- English and Russian resources in every APK and AAB.
- No Internet, advertising ID, analytics, or native `.so` libraries.

## Android configuration

| Setting | Value |
|---|---:|
| Application ID | `com.cocomelonc.mousemaze` |
| Minimum SDK | 26 (Android 8.0) |
| Target SDK | 36 (Android 16) |
| Compile SDK | 36 |
| Java | 17 |
| Android Gradle Plugin | 8.9.1 |
| Gradle | 8.11.1 |

Android 15/API 35 is inside the supported `26..36` API range. The verification
script reads the final APK manifest, rejects network and advertising
permissions and native libraries, then checks its signature and 16 KB ZIP
alignment.

The debug APK was clean-installed and exercised on a Pixel 7 emulator running
Android 16/API 36. Runtime checks covered both languages, shortest-path input,
cheese collection, hole locking, pause animation, app backgrounding, music
playback/pause, and Audio Focus release. The screenshots above come from that
APK rather than a design mock-up.

## Build and verify

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
export JAVA_HOME=/path/to/jdk-17
./scripts/verify_android.sh
```

The debug APK is written to:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Build unsigned release artifacts with:

```bash
./gradlew assembleRelease bundleRelease
```

Configure an upload key outside the repository before publishing. Never commit
a keystore or its passwords.

## Controls

- Tap a free maze tile: walk there along a shortest route.
- Top-right pause button or Android Back: pause.
- `EN / RU`: switch language on the title or pause card.
- Android Back from pause: return to the title screen.

## Project layout

```text
app/src/main/java/com/cocomelonc/mousemaze/
  MainActivity.java     edge-to-edge Android lifecycle host
  MouseMazeView.java    procedural drawing, touch input, particles, and UI
  MazeWorld.java        testable pathfinding and objective rules
  MazeLevel.java        ten immutable 14×8 tilemaps and palettes
  AudioEngine.java      original procedural effect synthesizer
  MusicEngine.java      original calm procedural background music
app/src/test/           full-journey, reachability, and music tests
art/                    art licensing notes and runtime screenshots
third_party/nunito/     exact SIL OFL license for the bundled font
scripts/                reproducible Android verification
```

## Privacy and license

The app is intentionally offline and does not collect or transmit data. See
[PRIVACY.md](PRIVACY.md).

Project source, procedural artwork, sound effects, and music are under the MIT
License; see [LICENSE](LICENSE) and [AUDIO.md](AUDIO.md). Nunito remains under
the SIL Open Font License 1.1; see
[`third_party/nunito/OFL.txt`](third_party/nunito/OFL.txt).

Mouse Maze was created by **cocomelonc**. See [AUTHORS.md](AUTHORS.md),
[SECURITY.md](SECURITY.md), and [CONTRIBUTING.md](CONTRIBUTING.md).

---

## Русский

Mouse Maze — маленькая спокойная Android-игра. Помогите мышонку пройти десять
лабиринтов, собрать по три кусочка сыра и добраться до уютной норки. Здесь нет
рекламы, аналитики, сетевого доступа, покупок, таймеров и экрана проигрыша.
Язык переключается кнопкой `EN / RU`; латиница и кириллица используют один
встроенный шрифт Nunito.
