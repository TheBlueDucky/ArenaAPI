package com.arenaapi.game;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Central registry mapping a game-type id (e.g. "heist") to a factory that
 * produces a fresh MinigameHandler instance for each arena of that type.
 * <p>
 * A separate game plugin calls {@link #register(String, Supplier)} on
 * startup (fetching this registry via {@link com.arenaapi.ArenaApiPlugin})
 * so admins can then run {@code /arena setgametype <arena> heist} and the
 * API will instantiate and wire up that game's handler automatically.
 */
public class GameTypeRegistry {

    private final Map<String, Supplier<MinigameHandler>> factories = new HashMap<>();

    public void register(String gameId, Supplier<MinigameHandler> factory) {
        factories.put(gameId.toLowerCase(), factory);
    }

    public void unregister(String gameId) {
        factories.remove(gameId.toLowerCase());
    }

    public boolean isRegistered(String gameId) {
        return factories.containsKey(gameId.toLowerCase());
    }

    public Optional<MinigameHandler> create(String gameId) {
        Supplier<MinigameHandler> factory = factories.get(gameId.toLowerCase());
        if (factory == null) return Optional.empty();
        return Optional.of(factory.get());
    }

    public Map<String, Supplier<MinigameHandler>> getFactories() {
        return factories;
    }
}
