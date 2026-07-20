package com.arenaapi.config;

import com.arenaapi.arena.Arena;
import com.arenaapi.arena.ArenaManager;
import com.arenaapi.arena.ArenaState;
import com.arenaapi.team.ArenaTeam;
import com.arenaapi.util.Cuboid;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.IOException;
import java.util.logging.Level;

/**
 * Persists arena definitions to arenas.yml in the plugin's data folder.
 * Only handles the generic API-level data (boundary, regions, teams,
 * settings) — game-specific config belongs to that game's own plugin.
 */
public class ArenaConfigManager {

    private final Plugin plugin;
    private final File file;

    public ArenaConfigManager(Plugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "arenas.yml");
    }

    public void save(ArenaManager manager) {
        YamlConfiguration config = new YamlConfiguration();

        for (Arena arena : manager.getArenas()) {
            String path = "arenas." + arena.getName();
            config.set(path + ".min-players", arena.getSettings().getMinPlayers());
            config.set(path + ".max-players", arena.getSettings().getMaxPlayers());
            config.set(path + ".countdown-seconds", arena.getSettings().getCountdownSeconds());

            arena.getHandler().ifPresent(h -> config.set(path + ".game-type", h.getGameId()));

            arena.getBoundary().ifPresent(boundary -> {
                config.set(path + ".boundary.world", boundary.getWorld().getName());
                config.set(path + ".boundary.min", locToString(boundary.getMin()));
                config.set(path + ".boundary.max", locToString(boundary.getMax()));
            });

            arena.getWaitingLobbyLocation().ifPresent(loc ->
                    config.set(path + ".lobby", locToFullString(loc)));

            arena.getRegions().forEach((tag, cuboid) -> {
                config.set(path + ".regions." + tag + ".world", cuboid.getWorld().getName());
                config.set(path + ".regions." + tag + ".min", locToString(cuboid.getMin()));
                config.set(path + ".regions." + tag + ".max", locToString(cuboid.getMax()));
            });

            for (ArenaTeam team : arena.getTeamManager().getTeams()) {
                String teamPath = path + ".teams." + team.getId();
                config.set(teamPath + ".display-name", team.getDisplayName());
                config.set(teamPath + ".color", team.getColor().name());
                config.set(teamPath + ".max-size", team.getMaxSize());
                int i = 0;
                for (Location spawn : team.getSpawnPoints()) {
                    config.set(teamPath + ".spawns." + (i++), locToFullString(spawn));
                }
            }
        }

        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to save arenas.yml", e);
        }
    }

    /**
     * Loads arena shells from disk. Boundaries, regions, teams, and settings
     * are restored; the game handler (from game-type) must be re-attached
     * via ArenaManager#setGameType once the owning game plugin has
     * registered its factory (game plugins should register on their own
     * onEnable, and this load should be called after ArenaAPI's onEnable
     * completes to give them time — see ArenaApiPlugin for ordering notes).
     */
    public void load(ArenaManager manager) {
        if (!file.exists()) return;
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection arenasSection = config.getConfigurationSection("arenas");
        if (arenasSection == null) return;

        for (String name : arenasSection.getKeys(false)) {
            String path = "arenas." + name;
            Arena arena = manager.createArena(name);

            arena.getSettings().setMinPlayers(config.getInt(path + ".min-players", 2));
            arena.getSettings().setMaxPlayers(config.getInt(path + ".max-players", 16));
            arena.getSettings().setCountdownSeconds(config.getInt(path + ".countdown-seconds", 20));

            if (config.contains(path + ".boundary")) {
                World world = plugin.getServer().getWorld(config.getString(path + ".boundary.world", ""));
                if (world != null) {
                    Location min = stringToLoc(world, config.getString(path + ".boundary.min"));
                    Location max = stringToLoc(world, config.getString(path + ".boundary.max"));
                    arena.setBoundary(new Cuboid(min, max));
                }
            }

            if (config.contains(path + ".lobby")) {
                arena.setWaitingLobbyLocation(fullStringToLoc(config.getString(path + ".lobby")));
            }

            ConfigurationSection regionsSection = config.getConfigurationSection(path + ".regions");
            if (regionsSection != null) {
                for (String tag : regionsSection.getKeys(false)) {
                    String regionPath = path + ".regions." + tag;
                    World world = plugin.getServer().getWorld(config.getString(regionPath + ".world", ""));
                    if (world == null) continue;
                    Location min = stringToLoc(world, config.getString(regionPath + ".min"));
                    Location max = stringToLoc(world, config.getString(regionPath + ".max"));
                    arena.addRegion(tag, new Cuboid(min, max));
                }
            }

            ConfigurationSection teamsSection = config.getConfigurationSection(path + ".teams");
            if (teamsSection != null) {
                for (String teamId : teamsSection.getKeys(false)) {
                    String teamPath = path + ".teams." + teamId;
                    String displayName = config.getString(teamPath + ".display-name", teamId);
                    ChatColor color = ChatColor.valueOf(config.getString(teamPath + ".color", "WHITE"));
                    int maxSize = config.getInt(teamPath + ".max-size", 8);
                    ArenaTeam team = arena.getTeamManager().createTeam(teamId, displayName, color, maxSize);

                    ConfigurationSection spawnsSection = config.getConfigurationSection(teamPath + ".spawns");
                    if (spawnsSection != null) {
                        for (String key : spawnsSection.getKeys(false)) {
                            team.addSpawnPoint(fullStringToLoc(config.getString(teamPath + ".spawns." + key)));
                        }
                    }
                }
            }

            String gameType = config.getString(path + ".game-type");
            if (gameType != null) {
                boolean assigned = manager.setGameType(arena, gameType);
                if (!assigned) {
                    plugin.getLogger().warning("Arena '" + name + "' wants game type '" + gameType
                            + "' but no plugin has registered it yet. It will stay DISABLED until you "
                            + "run /arena setgametype " + name + " " + gameType + " manually.");
                }
            }
        }
    }

    private String locToString(Location loc) {
        return loc.getBlockX() + "," + loc.getBlockY() + "," + loc.getBlockZ();
    }

    private Location stringToLoc(World world, String s) {
        String[] parts = s.split(",");
        return new Location(world, Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
    }

    private String locToFullString(Location loc) {
        return loc.getWorld().getName() + "," + loc.getX() + "," + loc.getY() + "," + loc.getZ()
                + "," + loc.getYaw() + "," + loc.getPitch();
    }

    private Location fullStringToLoc(String s) {
        String[] p = s.split(",");
        World world = plugin.getServer().getWorld(p[0]);
        return new Location(world, Double.parseDouble(p[1]), Double.parseDouble(p[2]), Double.parseDouble(p[3]),
                Float.parseFloat(p[4]), Float.parseFloat(p[5]));
    }
}
