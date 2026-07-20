package com.arenaapi.team;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Owns the teams for a single Arena. Supports any number of teams (2 for
 * most PvP games, more for free-for-all-with-factions style games, or even
 * 1 for non-team modes that still want "everyone vs the environment").
 */
public class TeamManager {

    private final Map<String, ArenaTeam> teams = new LinkedHashMap<>();

    public ArenaTeam createTeam(String id, String displayName, org.bukkit.ChatColor color, int maxSize) {
        ArenaTeam team = new ArenaTeam(id, displayName, color, maxSize);
        teams.put(id.toLowerCase(), team);
        return team;
    }

    public Optional<ArenaTeam> getTeam(String id) {
        return Optional.ofNullable(teams.get(id.toLowerCase()));
    }

    public Collection<ArenaTeam> getTeams() {
        return teams.values();
    }

    public void removeTeam(String id) {
        teams.remove(id.toLowerCase());
    }

    public Optional<ArenaTeam> getTeamOf(UUID player) {
        return teams.values().stream()
                .filter(t -> t.hasMember(player))
                .findFirst();
    }

    public void removeFromAllTeams(UUID player) {
        teams.values().forEach(t -> t.removeMember(player));
    }

    /**
     * Assigns a player to whichever non-full team currently has the fewest
     * members, keeping teams balanced automatically. Returns empty if every
     * team is full.
     */
    public Optional<ArenaTeam> assignBalanced(UUID player) {
        ArenaTeam smallest = null;
        for (ArenaTeam team : teams.values()) {
            if (team.isFull()) continue;
            if (smallest == null || team.getMembers().size() < smallest.getMembers().size()) {
                smallest = team;
            }
        }
        if (smallest == null) return Optional.empty();
        smallest.addMember(player);
        return Optional.of(smallest);
    }

    public void clearAllMembers() {
        teams.values().forEach(t -> t.getMembers().clear());
    }

    public boolean isEmpty() {
        return teams.isEmpty();
    }
}
