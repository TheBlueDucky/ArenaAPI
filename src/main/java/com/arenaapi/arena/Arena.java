package com.arenaapi.arena;

import com.arenaapi.countdown.CountdownTask;
import com.arenaapi.events.ArenaJoinEvent;
import com.arenaapi.events.ArenaLeaveEvent;
import com.arenaapi.events.ArenaStateChangeEvent;
import com.arenaapi.game.MinigameHandler;
import com.arenaapi.team.TeamManager;
import com.arenaapi.util.Cuboid;
import com.arenaapi.util.WorldSnapshot;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * A single arena instance. Owns its own lifecycle state, players, teams and
 * regions, and drives a plugged-in {@link MinigameHandler} through that
 * lifecycle. Entirely game-agnostic — everything that makes one arena a
 * "Heist" arena and another a "Gravity Well" arena lives in the handler,
 * not here.
 */
public class Arena {

    private final Plugin plugin;
    private final String name;
    private final ArenaSettings settings = new ArenaSettings();
    private final TeamManager teamManager = new TeamManager();
    private final Map<String, Cuboid> regions = new LinkedHashMap<>();
    private final Map<UUID, ArenaPlayerState> playerStates = new LinkedHashMap<>();

    private ArenaState state = ArenaState.DISABLED;
    private Cuboid boundary;
    private WorldSnapshot snapshot;
    private Location waitingLobbyLocation;
    private MinigameHandler handler;

    private CountdownTask countdownTask;
    private BukkitTask gameTickTask;
    private BukkitTask endingTask;

    public Arena(Plugin plugin, String name) {
        this.plugin = plugin;
        this.name = name;
    }

    // ---------------------------------------------------------------
    // Basic accessors
    // ---------------------------------------------------------------

    public String getName() {
        return name;
    }

    public ArenaState getState() {
        return state;
    }

    public ArenaSettings getSettings() {
        return settings;
    }

    public TeamManager getTeamManager() {
        return teamManager;
    }

    public Optional<Cuboid> getBoundary() {
        return Optional.ofNullable(boundary);
    }

    public void setBoundary(Cuboid boundary) {
        this.boundary = boundary;
        this.snapshot = new WorldSnapshot(boundary);
    }

    public void setWaitingLobbyLocation(Location location) {
        this.waitingLobbyLocation = location;
    }

    public Optional<Location> getWaitingLobbyLocation() {
        return Optional.ofNullable(waitingLobbyLocation);
    }

    public void setHandler(MinigameHandler handler) {
        this.handler = handler;
    }

    public Optional<MinigameHandler> getHandler() {
        return Optional.ofNullable(handler);
    }

    public void addRegion(String tag, Cuboid cuboid) {
        regions.put(tag.toLowerCase(), cuboid);
    }

    public Optional<Cuboid> getRegion(String tag) {
        return Optional.ofNullable(regions.get(tag.toLowerCase()));
    }

    public Map<String, Cuboid> getRegions() {
        return regions;
    }

    // ---------------------------------------------------------------
    // Player tracking
    // ---------------------------------------------------------------

    public Set<UUID> getPlayers() {
        return playerStates.keySet();
    }

    public Set<UUID> getPlayingPlayers() {
        return playerStates.entrySet().stream()
                .filter(e -> e.getValue() == ArenaPlayerState.PLAYING)
                .map(Map.Entry::getKey)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    public Set<UUID> getSpectators() {
        return playerStates.entrySet().stream()
                .filter(e -> e.getValue() == ArenaPlayerState.SPECTATING)
                .map(Map.Entry::getKey)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    public ArenaPlayerState getPlayerState(UUID uuid) {
        return playerStates.get(uuid);
    }

    public boolean hasPlayer(UUID uuid) {
        return playerStates.containsKey(uuid);
    }

    public int getPlayerCount() {
        return playerStates.size();
    }

    // ---------------------------------------------------------------
    // Join / leave
    // ---------------------------------------------------------------

    public boolean addPlayer(Player player) {
        if (!state.isJoinable()) return false;
        if (playerStates.containsKey(player.getUniqueId())) return false;
        if (playerStates.size() >= settings.getMaxPlayers()) return false;

        ArenaJoinEvent event = new ArenaJoinEvent(this, player);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) return false;

        playerStates.put(player.getUniqueId(), ArenaPlayerState.LOBBY);
        getWaitingLobbyLocation().ifPresent(player::teleport);

        if (handler != null) handler.onPlayerJoin(this, player);

        if (state == ArenaState.WAITING && playerStates.size() >= settings.getMinPlayers()) {
            beginCountdown();
        }
        return true;
    }

    public void removePlayer(Player player, ArenaLeaveEvent.Reason reason) {
        if (!playerStates.containsKey(player.getUniqueId())) return;

        playerStates.remove(player.getUniqueId());
        teamManager.removeFromAllTeams(player.getUniqueId());

        if (handler != null) handler.onPlayerLeave(this, player);
        Bukkit.getPluginManager().callEvent(new ArenaLeaveEvent(this, player, reason));

        if (state == ArenaState.COUNTDOWN && playerStates.size() < settings.getMinPlayersToKeepCountdown()) {
            abortCountdown();
        }
    }

    /** Moves a player from PLAYING to SPECTATING without removing them from the arena. */
    public void setSpectating(Player player) {
        if (!playerStates.containsKey(player.getUniqueId())) return;
        playerStates.put(player.getUniqueId(), ArenaPlayerState.SPECTATING);
    }

    public void setPlaying(Player player) {
        if (!playerStates.containsKey(player.getUniqueId())) return;
        playerStates.put(player.getUniqueId(), ArenaPlayerState.PLAYING);
    }

    // ---------------------------------------------------------------
    // Lifecycle transitions
    // ---------------------------------------------------------------

    private void setState(ArenaState newState) {
        ArenaState previous = this.state;
        this.state = newState;
        Bukkit.getPluginManager().callEvent(new ArenaStateChangeEvent(this, previous, newState));
    }

    public void beginCountdown() {
        if (state != ArenaState.WAITING) return;
        setState(ArenaState.COUNTDOWN);
        if (handler != null) handler.onCountdownStart(this);
        countdownTask = new CountdownTask(this);
        countdownTask.start(plugin);
    }

    public void abortCountdown() {
        if (state != ArenaState.COUNTDOWN) return;
        if (countdownTask != null) countdownTask.cancel();
        setState(ArenaState.WAITING);
        if (handler != null) handler.onCountdownAbort(this);
    }

    /** Called by CountdownTask once it reaches zero. */
    public void beginStarting() {
        setState(ArenaState.STARTING);
        boolean readyImmediately = handler == null || handler.onGameStart(this);
        if (readyImmediately) {
            finishStarting();
        }
        // else: the handler is doing async setup and must call finishStarting() itself.
    }

    /** Call once STARTING setup (teleports, kits, team assignment) is complete. */
    public void finishStarting() {
        if (state != ArenaState.STARTING) return;
        playerStates.replaceAll((uuid, s) -> ArenaPlayerState.PLAYING);
        setState(ArenaState.IN_GAME);
        gameTickTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (handler != null && state == ArenaState.IN_GAME) {
                handler.onTick(this);
            }
        }, 0L, 1L);
    }

    /** Called by game logic (via the handler) once a win condition is met. */
    public void endGame(String resultSummary) {
        if (state != ArenaState.IN_GAME) return;
        if (gameTickTask != null) gameTickTask.cancel();
        setState(ArenaState.ENDING);
        if (handler != null) handler.onGameEnd(this, resultSummary);

        endingTask = Bukkit.getScheduler().runTaskLater(plugin, this::resetArena,
                settings.getEndingPhaseSeconds() * 20L);
    }

    public void resetArena() {
        setState(ArenaState.RESTARTING);

        if (snapshot != null && snapshot.hasCapture()) {
            snapshot.restore();
        }

        teamManager.clearAllMembers();
        playerStates.replaceAll((uuid, s) -> ArenaPlayerState.LOBBY);

        if (handler != null) handler.onArenaReset(this);

        setState(boundary != null ? ArenaState.WAITING : ArenaState.DISABLED);
    }

    /** Captures the current block state of the arena boundary as the clean baseline to restore to. */
    public void captureSnapshot() {
        if (snapshot != null) {
            snapshot.capture();
        }
    }

    // ---------------------------------------------------------------
    // Convenience
    // ---------------------------------------------------------------

    public void broadcast(String message) {
        for (UUID uuid : playerStates.keySet()) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null) p.sendMessage(message);
        }
    }

    /** Package-visible hook used by CountdownTask to notify the handler without exposing internals. */
    public void notifyHandlerCountdownTick(int secondsRemaining) {
        if (handler != null) handler.onCountdownTick(this, secondsRemaining);
    }
}
