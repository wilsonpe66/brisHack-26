# Sound

Audio resources are WAV files loaded from the application classpath by `AssetManager`. `SoundManager` addresses them through typed keys.

## Sounds

| Key | File | Playback | Used for |
|---|---|---|---|
| `MENU_MUSIC` | `mixkit-fright-night-871.wav` | Loop | Menu and game-over music |
| `BACK_GROUND` | `background.wav` | Loop | Gameplay music |
| `THRUSTER` | `thruster.wav` | Loop | Active player thrust |
| `SHOOT` | `shoot.wav` | Effect | Player firing |
| `EXPLOSION` | `explosion.wav` | Effect | Alien or boss death; configured at -8 dB |
| `LEVEL_UP` | `level-up.wav` | Effect | Ominous level-transition announcement |
| `GAME_OVER` | `game-over.wav` | Effect | Player death |
| `TAKING_ON_DAMAGE` | `taking-on-damage.wav` | Effect | Every player collision handled by `Player.collide()` |

## Playback API

- `play(SoundKey)` restarts and plays a sound effect unless muted.
- `play(SoundLoopKey)` records the requested loop and starts it unless playback is muted or paused.
- `stop(SoundLoopKey)` stops, rewinds, and unregisters a loop.
- `stop(SoundEffectKey)` stops a loaded effect clip.
- `stopAllLooping()` stops and clears all registered loops.
- `togglePauseLooping(boolean)` stops or resumes requested looping clips with the world pause state. Because it is called by the game loop, it also restarts a requested clip if the underlying audio line unexpectedly stops.
- `setMuted(boolean)` updates `Settings.muted`, stops playback without forgetting requested loops, and resumes those loops after unmuting when the game is not paused.

Both the window-level and focused-gameplay keyboard mute paths call `SoundManager.setMuted()`. Pausing and muting preserve each clip's frame position so music continues from the same point. A clip is rewound only when it has genuinely reached its final frame or when it is explicitly stopped.

## Creating voice effects

See [Creating voice effects with ESpeak and Audacity](espeak/speaking-notes.md) for the commands and Audacity settings used to create the spoken cues.
