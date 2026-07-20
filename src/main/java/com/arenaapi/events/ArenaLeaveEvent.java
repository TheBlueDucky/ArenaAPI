package com.arenaapi.events;

import com.arenaapi.arena.Arena;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/**
 * Fired after a player has left an arena (command, disconnect, or being
 * kicked by game logic). Not cancellable — the removal has already happened
 * by the time listeners see this; use it for cleanup/bookkeeping.
 */
public class ArenaLeaveEvent extends Event {

    public enum Reason {
        VOLUNTARY,
        DISCONNECTED,
        KICKED_BY_GAME,
        ARENA_RESET
    }

    private static final HandlerList HANDLERS = new HandlerList();

    private final Arena arena;
    private final Player player;
    private final Reason reason;

    public ArenaLeaveEvent(Arena arena, Player player, Reason reason) {
        this.arena = arena;
        this.player = player;
        this.reason = reason;
    }

    public Arena getArena() {
        return arena;
    }

    public Player getPlayer() {
        return player;
    }

    public Reason getReason() {
        return reason;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
