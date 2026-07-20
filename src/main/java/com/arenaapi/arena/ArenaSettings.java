package com.arenaapi.arena;

/**
 * Tunable, game-agnostic settings for an Arena. Specific games can layer
 * their own settings (buy-phase length, round count, etc.) on top of this
 * inside their own config — this only covers what every minigame needs.
 */
public class ArenaSettings {

    private int minPlayers = 2;
    private int maxPlayers = 16;
    private int countdownSeconds = 20;
    /** If a countdown is running and the player count drops below this, abort back to WAITING. */
    private int minPlayersToKeepCountdown = 2;
    private int endingPhaseSeconds = 5;
    private boolean allowSpectators = true;
    private boolean allowMidgameJoinAsSpectator = true;

    public int getMinPlayers() {
        return minPlayers;
    }

    public void setMinPlayers(int minPlayers) {
        this.minPlayers = minPlayers;
    }

    public int getMaxPlayers() {
        return maxPlayers;
    }

    public void setMaxPlayers(int maxPlayers) {
        this.maxPlayers = maxPlayers;
    }

    public int getCountdownSeconds() {
        return countdownSeconds;
    }

    public void setCountdownSeconds(int countdownSeconds) {
        this.countdownSeconds = countdownSeconds;
    }

    public int getMinPlayersToKeepCountdown() {
        return minPlayersToKeepCountdown;
    }

    public void setMinPlayersToKeepCountdown(int minPlayersToKeepCountdown) {
        this.minPlayersToKeepCountdown = minPlayersToKeepCountdown;
    }

    public int getEndingPhaseSeconds() {
        return endingPhaseSeconds;
    }

    public void setEndingPhaseSeconds(int endingPhaseSeconds) {
        this.endingPhaseSeconds = endingPhaseSeconds;
    }

    public boolean isAllowSpectators() {
        return allowSpectators;
    }

    public void setAllowSpectators(boolean allowSpectators) {
        this.allowSpectators = allowSpectators;
    }

    public boolean isAllowMidgameJoinAsSpectator() {
        return allowMidgameJoinAsSpectator;
    }

    public void setAllowMidgameJoinAsSpectator(boolean allowMidgameJoinAsSpectator) {
        this.allowMidgameJoinAsSpectator = allowMidgameJoinAsSpectator;
    }
}
