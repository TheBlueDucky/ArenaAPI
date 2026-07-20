package com.arenaapi.events;

import com.arenaapi.arena.Arena;
import com.arenaapi.arena.ArenaState;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/**
 * Fired whenever an Arena transitions from one ArenaState to another.
 * Not cancellable — by the time this fires the transition has already
 * happened; listen to react to it, not to prevent it.
 */
public class ArenaStateChangeEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Arena arena;
    private final ArenaState previousState;
    private final ArenaState newState;

    public ArenaStateChangeEvent(Arena arena, ArenaState previousState, ArenaState newState) {
        this.arena = arena;
        this.previousState = previousState;
        this.newState = newState;
    }

    public Arena getArena() {
        return arena;
    }

    public ArenaState getPreviousState() {
        return previousState;
    }

    public ArenaState getNewState() {
        return newState;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
