package com.arenaapi.arena;

import com.arenaapi.game.GameTypeRegistry;
import org.bukkit.plugin.Plugin;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Central registry of every Arena on the server, plus the GameTypeRegistry
 * that lets specific game plugins (Heist, etc.) register their handler
 * factories. Other plugins fetch this via {@link com.arenaapi.ArenaApiPlugin#getArenaManager()}.
 */
public class ArenaManager {

    private final Plugin plugin;
    private final Map<String, Arena> arenas = new LinkedHashMap<>();
    private final GameTypeRegistry gameTypeRegistry = new GameTypeRegistry();

    public ArenaManager(Plugin plugin) {
        this.plugin = plugin;
    }

    public Arena createArena(String name) {
        if (arenas.containsKey(name.toLowerCase())) {
            throw new IllegalArgumentException("An arena named '" + name + "' already exists.");
        }
        Arena arena = new Arena(plugin, name);
        arenas.put(name.toLowerCase(), arena);
        return arena;
    }

    public void removeArena(String name) {
        arenas.remove(name.toLowerCase());
    }

    public Optional<Arena> getArena(String name) {
        return Optional.ofNullable(arenas.get(name.toLowerCase()));
    }

    public Collection<Arena> getArenas() {
        return arenas.values();
    }

    /**
     * Finds whichever arena (if any) a player currently belongs to. Useful
     * for command handlers and connection listeners that only have a Player.
     */
    public Optional<Arena> getArenaOf(java.util.UUID playerUuid) {
        return arenas.values().stream()
                .filter(a -> a.hasPlayer(playerUuid))
                .findFirst();
    }

    /** Arenas currently open for players to join. */
    public Collection<Arena> getJoinableArenas() {
        return arenas.values().stream()
                .filter(a -> a.getState().isJoinable())
                .toList();
    }

    public GameTypeRegistry getGameTypeRegistry() {
        return gameTypeRegistry;
    }

    /**
     * Assigns a registered game type's handler to an arena and moves it out
     * of DISABLED (assuming a boundary has already been set).
     */
    public boolean setGameType(Arena arena, String gameId) {
        Optional<com.arenaapi.game.MinigameHandler> handler = gameTypeRegistry.create(gameId);
        if (handler.isEmpty()) return false;
        arena.setHandler(handler.get());
        if (arena.getBoundary().isPresent() && arena.getState() == ArenaState.DISABLED) {
            arena.resetArena();
        }
        return true;
    }
}
