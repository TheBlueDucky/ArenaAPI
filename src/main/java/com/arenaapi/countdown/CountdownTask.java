package com.arenaapi.countdown;

import com.arenaapi.arena.Arena;
import com.arenaapi.arena.ArenaState;
import com.arenaapi.events.ArenaCountdownTickEvent;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;

/**
 * Drives an Arena's COUNTDOWN state second by second. Cancels itself and
 * reverts the arena to WAITING if the player count drops below the
 * configured minimum. On reaching zero, hands off to Arena#beginStarting().
 */
public class CountdownTask extends BukkitRunnable {

    private final Arena arena;
    private int secondsRemaining;

    public CountdownTask(Arena arena) {
        this.arena = arena;
        this.secondsRemaining = arena.getSettings().getCountdownSeconds();
    }

    public void start(Plugin plugin) {
        runTaskTimer(plugin, 0L, 20L);
    }

    @Override
    public void run() {
        if (arena.getState() != ArenaState.COUNTDOWN) {
            cancel();
            return;
        }

        if (arena.getPlayers().size() < arena.getSettings().getMinPlayersToKeepCountdown()) {
            arena.abortCountdown();
            cancel();
            return;
        }

        Bukkit.getPluginManager().callEvent(new ArenaCountdownTickEvent(arena, secondsRemaining));
        arena.notifyHandlerCountdownTick(secondsRemaining);

        if (secondsRemaining <= 0) {
            cancel();
            arena.beginStarting();
            return;
        }

        secondsRemaining--;
    }
}
