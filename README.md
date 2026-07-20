# ArenaAPI

A generic, game-agnostic arena/minigame framework for Spigot. It owns the
parts every minigame needs — lobby, countdown, team management, tagged
regions, spectating, world reset between rounds — and exposes a single
plug-in point (`MinigameHandler`) for the actual game logic.

## Building

```
mvn clean package
```

This requires internet access to pull `spigot-api` from the Spigot Maven
repo the first time. Bump the version in `pom.xml` to match your server's
Minecraft version if needed. The built jar lands in `target/ArenaAPI.jar` —
drop it in your server's `plugins/` folder.

## Project layout

```
com.arenaapi
├── ArenaApiPlugin        - main class, exposes getArenaManager()
├── arena/
│   ├── Arena              - one arena instance: state, players, teams, regions
│   ├── ArenaState          - DISABLED/WAITING/COUNTDOWN/STARTING/IN_GAME/ENDING/RESTARTING
│   ├── ArenaPlayerState    - LOBBY/PLAYING/SPECTATING
│   ├── ArenaSettings       - min/max players, countdown length, etc.
│   └── ArenaManager        - registry of all arenas + game type registry
├── team/
│   ├── ArenaTeam           - id, color, members, spawn points
│   └── TeamManager         - per-arena team set + auto-balanced assignment
├── game/
│   ├── MinigameHandler     - interface your game plugin implements
│   └── GameTypeRegistry    - maps a game-id string to a handler factory
├── events/                 - ArenaStateChangeEvent, ArenaJoinEvent, ArenaLeaveEvent, ArenaCountdownTickEvent
├── countdown/CountdownTask - drives the COUNTDOWN state
├── config/ArenaConfigManager - loads/saves arenas.yml
├── command/ArenaCommand    - /arena ... (setup + join/leave)
├── listener/PlayerConnectionListener - cleans up on disconnect
└── util/
    ├── Cuboid              - axis-aligned region
    └── WorldSnapshot       - block-level capture/restore for round resets
```

## How a specific game (e.g. Heist) plugs in

1. Add ArenaAPI as a dependency in your game plugin's `plugin.yml`:
   ```yaml
   depend: [ArenaAPI]
   ```
2. In your plugin's `onEnable`, grab the shared manager and register your
   game type:
   ```java
   ArenaApiPlugin api = (ArenaApiPlugin) Bukkit.getPluginManager().getPlugin("ArenaAPI");
   api.getArenaManager().getGameTypeRegistry().register("heist", HeistGameHandler::new);
   ```
3. Implement `MinigameHandler` — override the lifecycle hooks you need
   (`onGameStart` to assign teams/kits, `onTick` to run your own internal
   phase machine, `onPlayerEliminated`, `onGameEnd`, etc). Everything about
   Heist specifically (buy phase, planting, particle guns, loot) lives in
   your implementation — ArenaAPI never needs to know about any of it.
4. Admins set up a map with `/arena create heist_1`, `/arena pos1` /
   `/arena pos2` + `/arena setboundary heist_1`, `/arena capturesnapshot
   heist_1`, `/arena addteam heist_1 crew "Crew" AQUA 8`, `/arena addteam
   heist_1 guards "Guards" RED 8`, `/arena setteamspawn ...`, `/arena
   addregion heist_1 plant_a`, etc, then `/arena setgametype heist_1 heist`.

## Notes / things to decide as you build on top of this

- **World reset** uses a simple in-memory block snapshot (`WorldSnapshot`).
  Fine for typical arena sizes; for very large maps you may eventually want
  to swap in a template-world-copy approach instead — the `Arena` class
  only touches `WorldSnapshot` in `captureSnapshot()`/`resetArena()`, so
  swapping the implementation later is a small, contained change.
- `Arena#onTick` fires every server tick while `IN_GAME`. If a game's logic
  is expensive, throttle inside the handler (e.g. only act every N ticks)
  rather than changing the API's scheduling.
- This hasn't been compiled/tested against a live server yet (no network
  access in this environment to pull the Spigot API jar) — read through
  `Arena.java` once before your first build, and expect a couple of small
  fixes on first compile.
