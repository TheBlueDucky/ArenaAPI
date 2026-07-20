package com.arenaapi.arena;

/**
 * A player's status within an Arena, independent of the Arena's own state.
 * E.g. an Arena can be IN_GAME while a specific player is SPECTATING because
 * they died or ran out (out but not gone).
 */
public enum ArenaPlayerState {
    /** Waiting in the pre-game lobby. */
    LOBBY,
    /** Actively participating in the live game. */
    PLAYING,
    /** Eliminated or otherwise removed from active play, but still watching. */
    SPECTATING
}
