package com.arenaapi.arena;

/**
 * The coarse-grained lifecycle state of an Arena.
 * <p>
 * This is intentionally generic — it describes the shell that ANY minigame
 * runs inside (lobby, countdown, live game, cleanup), not the internal
 * phases of a specific game. A game like Heist can have its own internal
 * phase machine (buy/live/planted/extraction) that only exists while the
 * Arena is in {@link #IN_GAME}; the API doesn't need to know about it.
 */
public enum ArenaState {

    /** Arena is not usable — misconfigured, disabled by an admin, or mid-edit. */
    DISABLED,

    /** Arena is open and waiting for enough players to join. */
    WAITING,

    /** Enough players have joined; counting down to start. Can abort back to WAITING. */
    COUNTDOWN,

    /** Countdown finished — teleporting players, assigning teams/kits, final setup. Brief. */
    STARTING,

    /** The actual minigame is live. The registered MinigameHandler owns all logic here. */
    IN_GAME,

    /** Game has concluded — showing winner/results, brief pause before cleanup. */
    ENDING,

    /** Resetting the arena world/state back to a clean baseline before returning to WAITING. */
    RESTARTING;

    /**
     * Whether players can freely join this arena's lobby right now.
     */
    public boolean isJoinable() {
        return this == WAITING || this == COUNTDOWN;
    }

    /**
     * Whether the arena is currently mid-match (game logic should be ticking).
     */
    public boolean isActive() {
        return this == STARTING || this == IN_GAME || this == ENDING;
    }
}
