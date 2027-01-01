# Architecture

## Application structure

`Main` schedules construction of `Game` on Swing's Event Dispatch Thread. `Game` is the top-level `JFrame` and uses `CardLayout` to switch among the menu, gameplay, and game-over panels.

```text
Main
└── Game (JFrame)
    ├── MenuPanel
    ├── RoundedButton (shared panel/dialog controls)
    ├── GamePanel
    │   ├── InputHandler
    │   └── WorldState
    │       ├── Player and other GameObjects
    │       ├── AsteroidSpawner
    │       ├── AlienSpawner
    │       └── BossAlienSpawner
    ├── GameOverPanel
    ├── GamePadManager (menu/game-over actions)
    └── GameStore
```

## Packages

| Package | Responsibility |
|---|---|
| `com.alienforce` | Application entry point |
| `assets` | Typed image and sound keys, classpath loading, and audio playback |
| `entities` | `GameObject` implementations and collision/update contracts |
| `entities.amo` | Six projectile implementations selected by game level |
| `game` | Window, panels, timer-driven simulation, and spawning orchestration |
| `game.spawner` | Edge-based asteroid, alien, and boss-alien construction |
| `input` | Keyboard state and first-detected JInput gamepad |
| `leaderboard` | Per-player data, difficulty-specific personal bests and rankings, and JSON persistence |
| `motion` | Immutable `Position` and `Velocity` value types |
| `utils` | Global constants, per-level tuning records, color interpolation, fonts, and mute state |

## Runtime flow

1. `Game` loads `GameStore`, creates the three panels, starts menu music, and begins polling a gamepad for menu actions.
2. PLAY creates a player when none exist. Otherwise, it builds dark `PlayerCardInfo` entries from saved profiles and personal bests for the current difficulty. The selection dialog lets the player choose a difficulty. A valid existing or newly created name increments that player's play count, switches to `GamePanel`, changes music, and starts its Swing `Timer`.
3. Each timer event updates `WorldState`, checks for player death, and repaints the panel.
4. On death, `Game` records the reached level and score, refreshes the top-ten table, switches back to menu music, and shows `GameOverPanel`.
5. RETRY replaces the gameplay world and starts with the current player. SWITCH USER opens the player-selection flow and replaces the world once a profile is chosen.
6. If the window loses focus during an active, nonzero-score game, `Game` pauses the world. Closing the window routes through `quit()`, which records an unfinished nonzero score before exiting.

## Assets

`AssetManager` loads images and WAV clips with typed `ImageKey`, `SoundEffectKey`, and `SoundLoopKey` values. Maven packages resources from `src/main/resources/com/alienforce/assets` into the executable JAR beneath `com/alienforce/assets`.

The active `ImageKey` entries cover three window icons, three explosion effects, the standard alien, five boss aliens, four asteroids, eight planets, six player ships, and six missiles. `Game` loads the 16 × 16, 32 × 32, and 64 × 64 boss-alien-derived icons through `ICON_16`, `ICON_32`, and `ICON_64`, then passes the ordered list to `JFrame.setIconImages` so the window manager can choose an appropriate size.

`Explosion` maps asteroid, standard-alien, and boss-alien deaths to `EXPLOSION_1`, `EXPLOSION_2`, and `EXPLOSION_3`, respectively. The same classes select orange, green, or blue-based `ColorTransition` ramps beneath their sprite effects.

The 500 × 500 RGBA planet images are stored in `images/planet/`:

| Key | File | Visual |
|---|---|---|
| `PLANET_1` | `ocean.png` | Blue ocean planet with islands, clouds, and storms |
| `PLANET_2` | `rocky.png` | Rust-colored cratered desert planet |
| `PLANET_3` | `volcanic.png` | Dark volcanic planet with glowing lava |
| `PLANET_4` | `iron-dune.png` | Rust-red iron-rich world with dark impact basins |
| `PLANET_5` | `pelagos.png` | Deep-blue ocean world with islands and spiral storms |
| `PLANET_6` | `cryostone.png` | Glaciated super-Earth with exposed dark rock |
| `PLANET_7` | `aerion.png` | Teal and cream mini-Neptune with atmospheric bands |
| `PLANET_8` | `verdantis.png` | Temperate ocean-and-continent world with green terrain |

All eight planet files preserve transparent pixels outside their circular atmospheric rims. `Planet` loads the eight keyed images, and each background object randomly selects one when constructed. `GamePanel` renders the selected image over a procedurally generated starfield with the standard position, rotation, and scale transform before drawing explosions and active gameplay objects.

## Persistence

`GameStore` uses Jackson to store the selected player, active difficulty, a map of `PlayerData` profiles, and a separate `LeaderBoard` for each difficulty in:

```text
~/.alien-force/.alien-force-leaderboard.json
```

Each `PlayerScore` contains the player name, reached level, score, difficulty, and creation time. Each difficulty's leaderboard keeps at most ten scores, ordered by score descending and then timestamp descending. `PlayerData` contains the player's saved difficulty, play count, last-played timestamp, and `PersonalBestByDifficulty` map. A missing difficulty defaults to Normal; a missing play count defaults to zero. New names are trimmed, case-insensitively unique, and limited to 1–50 characters. Store load and save failures currently propagate as runtime exceptions.

`GameStore.addPlayerScore()` adds a score to the active difficulty's leaderboard and updates the selected profile's personal best when the new score is higher. The player-selection dialog displays each profile's play count, last-played time, and best score, level, and date for the difficulty active when the cards were built. A card uses a ship image selected from that best level, or a deterministic name-based image when no best exists. Avatar choices are not persisted.
