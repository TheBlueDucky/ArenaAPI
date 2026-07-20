package com.arenaapi;

import com.arenaapi.arena.Arena;
import com.arenaapi.arena.ArenaManager;
import com.arenaapi.command.ArenaCommand;
import com.arenaapi.config.ArenaConfigManager;
import com.arenaapi.listener.PlayerConnectionListener;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Entry point. Other game plugins (Heist, etc.) depend on this plugin
 * (add "depend: [ArenaAPI]" to their plugin.yml) and fetch the shared
 * ArenaManager like this:
 *
 * <pre>
 *   ArenaApiPlugin api = (ArenaApiPlugin) Bukkit.getPluginManager().getPlugin("ArenaAPI");
 *   ArenaManager manager = api.getArenaManager();
 *   manager.getGameTypeRegistry().register("heist", HeistGameHandler::new);
 * </pre>
 *
 * Register your game type in your own plugin's onEnable, BEFORE ArenaAPI's
 * onLoad-time arena config is read — since this plugin loads arenas.yml
 * during its own onEnable, make sure your game plugin either soft-depends
 * on ArenaAPI and registers in onLoad(), or accepts that arenas requesting
 * an unregistered game type will stay DISABLED until you call
 * ArenaManager#setGameType manually (the /arena setgametype command does
 * this too, handy after a reload).
 */
public final class ArenaApiPlugin extends JavaPlugin {

    private ArenaManager arenaManager;
    private ArenaConfigManager configManager;

    @Override
    public void onEnable() {
        getDataFolder().mkdirs();

        this.arenaManager = new ArenaManager(this);
        this.configManager = new ArenaConfigManager(this);

        ArenaCommand arenaCommand = new ArenaCommand(arenaManager);
        getCommand("arena").setExecutor(arenaCommand);
        getCommand("arena").setTabCompleter(arenaCommand);

        Bukkit.getPluginManager().registerEvents(new PlayerConnectionListener(arenaManager), this);

        // Loaded last so dependent game plugins (loaded before us via
        // plugin.yml "depend") have already registered their game types.
        configManager.load(arenaManager);

        getLogger().info("ArenaAPI enabled with " + arenaManager.getArenas().size() + " arena(s) loaded.");
    }

    @Override
    public void onDisable() {
        if (arenaManager != null && configManager != null) {
            // Reset any live arenas so we don't save mid-match junk state.
            for (Arena arena : arenaManager.getArenas()) {
                if (arena.getState().isActive()) {
                    arena.resetArena();
                }
            }
            configManager.save(arenaManager);
        }
    }

    public ArenaManager getArenaManager() {
        return arenaManager;
    }

    public ArenaConfigManager getConfigManager() {
        return configManager;
    }
}
