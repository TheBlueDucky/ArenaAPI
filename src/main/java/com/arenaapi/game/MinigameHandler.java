package com.arenaapi.game;

import com.arenaapi.arena.Arena;
import org.bukkit.entity.Player;

/**
 * Implement this interface to plug a specific minigame (Heist, Gravity Well,
 * Parasite, whatever comes next) into the generic Arena API. The API drives
 * the coarse ArenaState lifecycle and calls these hooks at the right time;
 * everything game-specific (phases, scoring, win conditions, gun logic, GUI
 * shops, plant/defuse — anything) lives inside your implementation.
 * <p>
 * All methods have safe no-op defaults, so implementers only need to
 * override what their game actually uses.
 */
public interface MinigameHandler {

    /** A short unique id for this game type, e.g. "heist", "gravity_well". Used for arena config. */
    String getGameId();

    /** Called once when the arena has enough players and countdown begins. */
    default void onCountdownStart(Arena arena) {}

    /** Called every second during countdown. */
    default void onCountdownTick(Arena arena, int secondsRemaining) {}

    /** Called if a countdown is aborted (players left, dropped below minimum). */
    default void onCountdownAbort(Arena arena) {}

    /**
     * Called when the arena moves from COUNTDOWN to STARTING. This is where
     * you assign teams, teleport players, hand out starting kits, etc.
     * Return true once setup is complete and the arena can move to IN_GAME.
     * If your setup is instant, just do the work and return true.
     */
    default boolean onGameStart(Arena arena) {
        return true;
    }

    /**
     * Called every server tick (or on whatever schedule you register) while
     * the arena is IN_GAME. This is where your game's own phase machine
     * (buy phase, live phase, planted phase, etc.) lives and advances.
     */
    default void onTick(Arena arena) {}

    /** Called when a player joins the arena (lobby, not mid-game). */
    default void onPlayerJoin(Arena arena, Player player) {}

    /** Called when a player leaves the arena for any reason, at any state. */
    default void onPlayerLeave(Arena arena, Player player) {}

    /**
     * Called when a player dies/is eliminated while the arena is IN_GAME.
     * Return true if this should move the player to spectator status;
     * return false if your game handles respawns itself (e.g. round-based
     * respawn-each-round games).
     */
    default boolean onPlayerEliminated(Arena arena, Player player) {
        return true;
    }

    /**
     * Called when the game logic itself decides the match is over (win
     * condition met). Implementers call {@link Arena#endGame(String)} to
     * trigger this — the API then moves the arena to ENDING for you.
     */
    default void onGameEnd(Arena arena, String resultSummary) {}

    /** Called when the arena is resetting the world/state back to a clean baseline. */
    default void onArenaReset(Arena arena) {}
}
