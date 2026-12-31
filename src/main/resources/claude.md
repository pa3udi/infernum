# CLAUDE.md

Guidance for working in this repository. Player-facing information (features, controls, screenshots) is in [README.md](README.md); where the two disagree, see [README mismatches](#readme-mismatches).

## Project overview

Infernum is a top-down 2D shooter for desktop, written in Java with libGDX. The player fights three enemy types, each weak to a different weapon.

| Mode | Entry point | State |
|---|---|---|
| Survival (endless) | `SurvivalGameScreen` | Complete; behavior is pinned by tests |
| Campaign | `LevelSelectScreen` → `CampaignGameScreen` | Systems work, content is a draft: 2 levels, and `level2` reuses the Survival map |
| Online co-op | `OnlineLobbyScreen` → `OnlineGameScreen` + separate `GameServer` | Playable, no automated tests |
| Tutorial | `TutorialScreen` | Complete, standalone |

**Stack** (versions in `build.gradle`): libGDX 1.12.1 (LWJGL3, FreeType), Box2D + box2dlights 1.5 (used **only for lighting**, not for physics), gdx-controllers, KryoNet, JUnit 5, Gradle wrapper 9.2. `gradle/libs.versions.toml` is not where dependencies are declared.

## Build and run

Use **JDK 25**, as the nightly workflow does. `DesktopLauncher` has a package-private `static void main()` without arguments, which older Java launchers do not accept. No Gradle toolchain is configured, so the JDK running Gradle also decides the bytecode version.

```bash
./gradlew run                  # start the client (fullscreen)
./gradlew test                 # all tests; no window, GPU or audio needed
./gradlew test --tests '*CampaignRunTest'
./gradlew build                # compile + test + plain jar
./gradlew dist serverDist      # fat jars in build/dist/

# Client
java -jar build/dist/infernum-v1.3-dist.jar
# Server: run where collision_flape.txt is in the working directory (the repo root)
java -jar build/dist/infernum-server-v1.3-dist.jar
```

- The server listens on TCP 54555 and is controlled from its console (`help` lists commands). It simulates only after `start` **and** while exactly `maxp` players (default 2) are connected.
- `-PbuildLabel="..."` sets the version text shown in the game; the default comes from `version` in `build.gradle`.
- `.github/workflows/nightly.yml` builds and publishes both jars daily. It does **not** run the tests, so run them locally.
- There is no linter or formatter.

Files written at runtime: `config.json` in the working directory (settings, git-ignored; a bundled default with the same name is tracked in `src/main/resources`) and `~/.prefs/infernum-campaign` (campaign progress).

## Architecture

Code is under `src/main/java/io/github/pa3udi/infernum/`:

- **root package**: the whole client.
- **`shared/`**: network messages, `NetworkRegistry`, `WeaponStats`.
- **`server/`**: the authoritative server.

`serverDist` packages only `server/` and `shared/` plus KryoNet, so **those packages must not use libGDX or root-package classes**.

### Startup and screens

`DesktopLauncher` → `Jgame` (fonts, language bundle, shared `rnd`) → `LoadingScreen` (`Assets`) → `MainMenuScreen`. Every screen is a libGDX `Screen`, switched with `game.setScreen(...)`.

### Single-player run

`AbstractGameScreen` owns everything Survival and Campaign share: loop, map and shader loading, timers, collisions, damage, pause, HUD and disposal. Modes differ only through hooks:

| Hook | Purpose |
|---|---|
| `getMapFileName`, `resolveDifficulty` | What to load |
| `onMapLoaded`, `spawnPlayer` (optional overrides) | Mode setup |
| `onModeTick` | Spawning and other per-tick logic |
| `onEnemyKilled` | Score and objective |
| `checkLevelState` | Endings other than death; checked every frame |
| `onPlayerDied` | Which screen follows death; called once |
| `drawGroundObjects` (optional override) | Drawing above the map, below characters |

Lifecycle: the constructor creates basic resources, the first `show()` builds the run (later calls, such as returning from pause, do nothing), and `endRun()` marks it finished. `render()` then disposes the screen at a safe point.

Main collaborators:

- `GameTickManager` / `TickTimer`: 20 ticks per second, used for spawns, cooldowns and objectives. Movement, bullets and collisions run per frame with `delta`.
- `EntityManager`, `Entity`, `Enemy`, `Enemy2`, `Enemy3`: enemies and their list.
- `EnemySpawner` creates and places enemies; `SpawnManager` decides *when*, for Survival only.
- `Player`: input, movement, tile collision, health, owned weapons. `Weapons`: weapon definitions.
- `ShootingHandler` creates bullets; `CollisionHandler` resolves hits and holds the damage table.
- `Renderer`, `HUD`, `LightingManager`, `WallBodyBuilder` (light-blocking bodies from walls), `DamageFlashManager`.
- `SoundVariation`: varies pitch and volume of gameplay sounds. Menu sounds play directly.

### Campaign

- `CampaignManager`: level order (`LEVEL_ORDER`), loading and validation, saved progress.
- `LevelConfig`, `WaveConfig`, `DialogueLine`, `LocalizedText`: plain classes whose fields mirror the JSON.
- `LevelObjects`: named objects read from the Tiled map (player start, weapon pickups, spawn areas, exit, triggers).
- `CampaignMenuScreen`: base for `LevelSelectScreen`, `DialogueScreen` and `LevelFailedScreen`; `MenuInput` handles their input.

Flow: level select → intro dialogue → `CampaignGameScreen` → outro dialogue → level select. After a `REACH_EXIT` level it continues to the next level instead. Death leads to `LevelFailedScreen`.

### Online

The client sends `PlayerInput` every frame. `GameServer` simulates at 20 ticks per second and broadcasts a full `GameState`, which `OnlineGameScreen` interpolates and draws. The server reads walls from `collision_flape.txt`, not from the map. Network callbacks arrive on another thread; use `Gdx.app.postRunnable` before touching libGDX state.

### Other

`DevConsole` (grave key, main menu only) has debug commands, including `cheats 1` followed by `god`, `noclip` or `speed`. These set static fields that affect later runs.

## Maps

- Tiles are 16×16 px drawn at 3×, so one tile is 48 world units. The player and enemies are 64×64.
- Layer 0 is the ground, `dk2` is walls (block player, bullets and light), and `dk3` is low obstacles (block the player only). Code finds `dk2` and `dk3` by name.
- Keep maps at least 29×16 tiles, or a 16:9 view is larger than the map.
- Object names and their meanings are documented at the top of `LevelObjects.java`.

**Adding a campaign level** needs no Java beyond the order list:

1. Add the map to `src/main/resources/` and `levels/{id}.json`. The `id` must match the file name. Field meanings are in `LevelConfig.java` and `WaveConfig.java`.
2. Optionally add `dialogues/{id}.json` and refer to it from the level.
3. Add the id to `CampaignManager.LEVEL_ORDER`.
4. Run `./gradlew test`. `CampaignContentTest` checks every listed level, map and dialogue.

**After changing walls in `flape.tmx`**, regenerate `collision_flape.txt`: start **Survival** with `./gradlew run` and press F12. F12 in a Campaign level overwrites the file with that level's map, which breaks the server.

## Coding conventions

- Four-space indentation, braces on the same line, aligned assignments in constructor-style blocks.
- Classes are `PascalCase`, members `camelCase`, constants `UPPER_SNAKE_CASE`. Existing exceptions: class `toz` (dust particle), `bullet.java` containing class `Bullet`, and fields such as `MasterSound` and `Hotbar1`. Do not copy them, and do not rename them as part of unrelated work.
- Identifiers are English; **comments and developer error messages are mostly Turkish**. Match the file you are editing. Comments explain why, not what.
- Collaborators are passed through constructors; small nested listener interfaces report events back. There is no dependency injection framework.
- Newer code uses `switch` expressions, pattern matching and package-private visibility where possible.
- Use libGDX `Array` in game code. Iterating one `Array` with nested for-each loops throws. Enemy kill callbacks run inside such a loop, so do not for-each over `entityManager.getAll()` in `onEnemyKilled`.
- Commits follow `type: lowercase English summary` (`feat`, `fix`, `refactor`, `chore`, `style`, `docs`).

## Development guidelines

- **Put shared behavior in `AbstractGameScreen` and mode behavior in hooks.** Do not copy base code into a mode, and do not refer to Survival or Campaign classes from the base.
- **Never call hooks from the base constructor**; subclass fields are not set yet.
- **End a run through `endRun()`**, then call `setScreen` only if it returned true. Do not dispose a running game screen yourself.
- **Dispose what you replace.** libGDX's `setScreen` does not dispose the old screen. Textures and sounds from `Assets`, and fonts from `Jgame`, are shared and must not be disposed by screens. Reset any font color or scale you change.
- **Count gameplay time in ticks** (`GameTickManager.toTicks`), not wall-clock time. Pausing must stop it.
- **Register new textures and sounds** as constants in `Assets` and in `Assets.load()`. Dialogue portraits are the exception and load by path.
- **Add user-facing text to both** `i18n/strings.properties` (Turkish, the default) and `strings_en.properties`. Campaign JSON text needs both `tr` and `en`. New characters must be in `Jgame.TURKISH_CHARS` and in the font; tests check this.
- **Combat changes must be made in every copy.** Damage is defined in `CollisionHandler`, `GameServer` and `TutorialScreen`; weapon stats in `Weapons` and `WeaponStats`; single-player bullet speed in `Bullet`; enemy health and speed in the `Enemy*` classes and `ServerSpawnManager`.
- **Append new network messages at the end of `NetworkRegistry.register`.** Kryo ids depend on order, so reordering breaks compatibility between client and server versions.
- **Test with `HeadlessGame`**, which runs real screens, maps and lighting with fake OpenGL, input and audio. It cannot tell you whether something looks right, so check visual changes in the game.

## Design decisions

Do not change these casually:

- **Survival behavior is fixed by tests**, including spawn timing and the exact sequence for a given seed. In `EnemySpawner.spawnRandom`, position is drawn before type; changing that order, or drawing extra numbers from `game.rnd`, changes the sequence. `SoundVariation` has its own generator for this reason.
- **Difficulty values are saved strings**: `NORMAL`, `ZOR`, `Ben Erlik Han'ım`. They are compared literally in code and stored in users' `config.json`.
- **`LEVEL_ORDER` is the only source of level order and unlocking.** `nextLevelId` in the JSON is informational.
- **A level also completes when all waves have spawned and no enemies remain**, even if its objective is unmet. `REACH_EXIT` is the exception: it needs both cleared waves and the player in the exit.
- **Death beats completion**: a level cannot be won during the death delay.
- **Broken level files fail at load with a clear message** and appear as broken in level select. Missing or broken dialogue is logged and skipped.
- **Campaign objectives have no HUD indicator**, by choice.
- **Turkish loads with `Locale.ROOT`**; requesting `tr` would select English on English systems.
- **Tutorial and Online do not extend `AbstractGameScreen`.** Leave them separate unless a task needs otherwise.
- **The server is authoritative** and validates input, with limits on connections, queued input, bullets and entities. Keep these checks.

## Known limitations

**Gameplay**
- Enemies move straight at the player and pass through walls.
- Health and score reset on every Campaign level; weapons come from the level's `startWeapons`.
- The per-difficulty `shootCooldownTicks` has no effect, because each weapon's own fire rate replaces it.
- A pistol hit on `Enemy2` does 9 damage in the game and on the server, but 14 in the tutorial.
- `Renderer` computes `u_health` with integer division, so enemies' red tint is all-or-nothing instead of gradual.

**Settings**
- The music setting is saved, but there is no music.
- The window mode setting is saved, but the game always starts fullscreen.

**Online**
- `OnlineGameScreen` is not disposed on exit, so its connection and graphics resources stay open.
- The client always joins as `"Player"`, so it cannot join a server that has a `password` set.
- Neither the server jar nor nightly releases include `collision_flape.txt`, which the server needs to start.
- Lobby and online screen text is hard-coded in English.

**Code**
- `TutorialScreen` and `OnlineGameScreen` duplicate much of the single-player code.
- There are two near-identical `NetworkClient` classes; only the root-package one is used.
- `MessageType` and `GameControlMessage` are registered but never sent. Removing them would shift Kryo ids.
- `SettingsScreen`, `AboutScreen` and `OnlineLobbyScreen` are not disposed when left.

### README mismatches

The code is right in each case:

- README says Java 17+; the client needs a newer launcher (see [Build and run](#build-and-run)).
- The jar name `benim-oyunum-1.0-dist.jar` is outdated.
- Pistol damage against Type 2 is listed as 14; it is 9.
- Campaign, online play and the server are not described.
- Gamepad weapon switching is listed as unavailable; X, Y and B select weapons 1, 2 and 3. B therefore does not pause during a run; only ESC does.
