package com.arenaapi.team;

import org.bukkit.ChatColor;
import org.bukkit.Location;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/**
 * A team within an arena. Deliberately minimal — just identity, color,
 * capacity, spawn points, and membership. Game-specific meaning (e.g.
 * "Crew" vs "Guards" in Heist, or "Red"/"Blue" in a generic team deathmatch)
 * is entirely up to the game handler; the API just tracks membership.
 */
public class ArenaTeam {

    private final String id;
    private String displayName;
    private ChatColor color;
    private int maxSize;
    private final Set<UUID> members = new LinkedHashSet<>();
    private final Set<Location> spawnPoints = new LinkedHashSet<>();

    public ArenaTeam(String id, String displayName, ChatColor color, int maxSize) {
        this.id = id;
        this.displayName = displayName;
        this.color = color;
        this.maxSize = maxSize;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public ChatColor getColor() {
        return color;
    }

    public void setColor(ChatColor color) {
        this.color = color;
    }

    public int getMaxSize() {
        return maxSize;
    }

    public void setMaxSize(int maxSize) {
        this.maxSize = maxSize;
    }

    public boolean isFull() {
        return maxSize > 0 && members.size() >= maxSize;
    }

    public Set<UUID> getMembers() {
        return members;
    }

    public boolean addMember(UUID uuid) {
        if (isFull()) return false;
        return members.add(uuid);
    }

    public void removeMember(UUID uuid) {
        members.remove(uuid);
    }

    public boolean hasMember(UUID uuid) {
        return members.contains(uuid);
    }

    public void addSpawnPoint(Location location) {
        spawnPoints.add(location);
    }

    public Set<Location> getSpawnPoints() {
        return spawnPoints;
    }

    /** Picks a spawn point for a new/respawning member. Round-robins across all defined points. */
    public Location getRandomSpawnPoint() {
        if (spawnPoints.isEmpty()) return null;
        int index = (int) (Math.random() * spawnPoints.size());
        int i = 0;
        for (Location loc : spawnPoints) {
            if (i++ == index) return loc.clone();
        }
        return spawnPoints.iterator().next().clone();
    }
}
