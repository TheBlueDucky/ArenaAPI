package com.arenaapi.events;

import com.arenaapi.arena.Arena;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/**
 * Fired once per second while an Arena is in the COUNTDOWN state.
 * Useful for broadcasting "Starting in 5..." style messages without
 * the API needing to know how a specific game wants to display it.
 */
public class ArenaCountdownTickEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Arena arena;
    private final int secondsRemaining;

    public ArenaCountdownTickEvent(Arena arena, int secondsRemaining) {
        this.arena = arena;
        this.secondsRemaining = secondsRemaining;
    }

    public Arena getArena() {
        return arena;
    }

    public int getSecondsRemaining() {
        return secondsRemaining;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
