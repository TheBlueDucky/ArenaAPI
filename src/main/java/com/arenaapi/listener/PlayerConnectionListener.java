package com.arenaapi.listener;

import com.arenaapi.arena.Arena;
import com.arenaapi.arena.ArenaManager;
import com.arenaapi.events.ArenaLeaveEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerKickEvent;

import java.util.Optional;

/**
 * Ensures a player who disconnects or is kicked while inside an arena is
 * cleanly removed, so team counts, countdowns, and win conditions stay
 * correct even when someone rage-quits mid-round.
 */
public class PlayerConnectionListener implements Listener {

    private final ArenaManager arenaManager;

    public PlayerConnectionListener(ArenaManager arenaManager) {
        this.arenaManager = arenaManager;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Optional<Arena> arena = arenaManager.getArenaOf(event.getPlayer().getUniqueId());
        arena.ifPresent(a -> a.removePlayer(event.getPlayer(), ArenaLeaveEvent.Reason.DISCONNECTED));
    }

    @EventHandler
    public void onKick(PlayerKickEvent event) {
        Optional<Arena> arena = arenaManager.getArenaOf(event.getPlayer().getUniqueId());
        arena.ifPresent(a -> a.removePlayer(event.getPlayer(), ArenaLeaveEvent.Reason.DISCONNECTED));
    }
}
