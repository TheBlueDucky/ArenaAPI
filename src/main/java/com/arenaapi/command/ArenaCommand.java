package com.arenaapi.command;

import com.arenaapi.arena.Arena;
import com.arenaapi.arena.ArenaManager;
import com.arenaapi.events.ArenaLeaveEvent;
import com.arenaapi.team.ArenaTeam;
import com.arenaapi.util.Cuboid;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Handles /arena for both admins (setup) and regular players (join/leave).
 * Corner selection for boundaries/regions works like a lightweight
 * WorldEdit: /arena pos1 and /arena pos2 mark corners using your current
 * location, then /arena setboundary or /arena addregion consumes them.
 */
public class ArenaCommand implements CommandExecutor, TabCompleter {

    private final ArenaManager arenaManager;
    private final Map<UUID, Location> pos1Selections = new HashMap<>();
    private final Map<UUID, Location> pos2Selections = new HashMap<>();

    public ArenaCommand(ArenaManager arenaManager) {
        this.arenaManager = arenaManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(ChatColor.YELLOW + "Usage: /arena <create|remove|join|leave|list|info|pos1|pos2|"
                    + "setboundary|addregion|setlobby|addteam|setteamspawn|setgametype|forcestart|capturesnapshot>");
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);

        switch (sub) {
            case "list" -> {
                String names = arenaManager.getArenas().stream().map(Arena::getName).collect(Collectors.joining(", "));
                sender.sendMessage(ChatColor.AQUA + "Arenas: " + (names.isEmpty() ? "(none)" : names));
                return true;
            }
            case "info" -> {
                return requireArena(sender, args, 1, arena -> {
                    sender.sendMessage(ChatColor.AQUA + "Arena '" + arena.getName() + "'");
                    sender.sendMessage(" State: " + arena.getState());
                    sender.sendMessage(" Players: " + arena.getPlayerCount() + "/" + arena.getSettings().getMaxPlayers());
                    sender.sendMessage(" Game type: " + arena.getHandler().map(h -> h.getGameId()).orElse("(none)"));
                    sender.sendMessage(" Boundary set: " + arena.getBoundary().isPresent());
                    sender.sendMessage(" Regions: " + String.join(", ", arena.getRegions().keySet()));
                    sender.sendMessage(" Teams: " + arena.getTeamManager().getTeams().stream()
                            .map(ArenaTeam::getId).collect(Collectors.joining(", ")));
                });
            }
            case "join" -> {
                if (!requirePlayer(sender)) return true;
                Player player = (Player) sender;
                return requireArena(sender, args, 1, arena -> {
                    if (arena.addPlayer(player)) {
                        sender.sendMessage(ChatColor.GREEN + "Joined arena '" + arena.getName() + "'.");
                    } else {
                        sender.sendMessage(ChatColor.RED + "Could not join that arena (full, not open, or already in it).");
                    }
                });
            }
            case "leave" -> {
                if (!requirePlayer(sender)) return true;
                Player player = (Player) sender;
                Optional<Arena> current = arenaManager.getArenaOf(player.getUniqueId());
                if (current.isEmpty()) {
                    sender.sendMessage(ChatColor.RED + "You aren't in an arena.");
                    return true;
                }
                current.get().removePlayer(player, ArenaLeaveEvent.Reason.VOLUNTARY);
                sender.sendMessage(ChatColor.YELLOW + "You left the arena.");
                return true;
            }
            default -> {}
        }

        // Everything below requires admin permission.
        if (!sender.hasPermission("arenaapi.admin")) {
            sender.sendMessage(ChatColor.RED + "You don't have permission to do that.");
            return true;
        }

        switch (sub) {
            case "create" -> {
                if (args.length < 2) {
                    sender.sendMessage(ChatColor.RED + "Usage: /arena create <name>");
                    return true;
                }
                try {
                    arenaManager.createArena(args[1]);
                    sender.sendMessage(ChatColor.GREEN + "Created arena '" + args[1] + "'. Set a boundary next.");
                } catch (IllegalArgumentException e) {
                    sender.sendMessage(ChatColor.RED + e.getMessage());
                }
                return true;
            }
            case "remove" -> {
                return requireArena(sender, args, 1, arena -> {
                    arenaManager.removeArena(arena.getName());
                    sender.sendMessage(ChatColor.YELLOW + "Removed arena '" + arena.getName() + "'.");
                });
            }
            case "pos1", "pos2" -> {
                if (!requirePlayer(sender)) return true;
                Player player = (Player) sender;
                (sub.equals("pos1") ? pos1Selections : pos2Selections).put(player.getUniqueId(), player.getLocation());
                sender.sendMessage(ChatColor.GREEN + sub + " set to your current location.");
                return true;
            }
            case "setboundary" -> {
                if (!requirePlayer(sender)) return true;
                Player player = (Player) sender;
                return requireArena(sender, args, 1, arena -> {
                    Cuboid cuboid = buildSelection(player, sender);
                    if (cuboid == null) return;
                    arena.setBoundary(cuboid);
                    sender.sendMessage(ChatColor.GREEN + "Boundary set for '" + arena.getName()
                            + "' (" + cuboid.volume() + " blocks). Run /arena capturesnapshot next.");
                });
            }
            case "addregion" -> {
                if (!requirePlayer(sender)) return true;
                if (args.length < 3) {
                    sender.sendMessage(ChatColor.RED + "Usage: /arena addregion <name> <tag>");
                    return true;
                }
                Player player = (Player) sender;
                return requireArena(sender, args, 1, arena -> {
                    Cuboid cuboid = buildSelection(player, sender);
                    if (cuboid == null) return;
                    arena.addRegion(args[2], cuboid);
                    sender.sendMessage(ChatColor.GREEN + "Region '" + args[2] + "' added to '" + arena.getName() + "'.");
                });
            }
            case "setlobby" -> {
                if (!requirePlayer(sender)) return true;
                Player player = (Player) sender;
                return requireArena(sender, args, 1, arena -> {
                    arena.setWaitingLobbyLocation(player.getLocation());
                    sender.sendMessage(ChatColor.GREEN + "Waiting lobby set for '" + arena.getName() + "'.");
                });
            }
            case "capturesnapshot" -> {
                return requireArena(sender, args, 1, arena -> {
                    if (arena.getBoundary().isEmpty()) {
                        sender.sendMessage(ChatColor.RED + "Set a boundary first.");
                        return;
                    }
                    arena.captureSnapshot();
                    sender.sendMessage(ChatColor.GREEN + "Snapshot captured for '" + arena.getName() + "'.");
                });
            }
            case "addteam" -> {
                if (args.length < 6) {
                    sender.sendMessage(ChatColor.RED + "Usage: /arena addteam <name> <teamId> <displayName> <color> <maxSize>");
                    return true;
                }
                return requireArena(sender, args, 1, arena -> {
                    try {
                        ChatColor color = ChatColor.valueOf(args[4].toUpperCase(Locale.ROOT));
                        int maxSize = Integer.parseInt(args[5]);
                        arena.getTeamManager().createTeam(args[2], args[3], color, maxSize);
                        sender.sendMessage(ChatColor.GREEN + "Team '" + args[2] + "' added to '" + arena.getName() + "'.");
                    } catch (IllegalArgumentException e) {
                        sender.sendMessage(ChatColor.RED + "Invalid color or max size.");
                    }
                });
            }
            case "setteamspawn" -> {
                if (!requirePlayer(sender)) return true;
                if (args.length < 3) {
                    sender.sendMessage(ChatColor.RED + "Usage: /arena setteamspawn <name> <teamId>");
                    return true;
                }
                Player player = (Player) sender;
                return requireArena(sender, args, 1, arena -> {
                    Optional<ArenaTeam> team = arena.getTeamManager().getTeam(args[2]);
                    if (team.isEmpty()) {
                        sender.sendMessage(ChatColor.RED + "No such team.");
                        return;
                    }
                    team.get().addSpawnPoint(player.getLocation());
                    sender.sendMessage(ChatColor.GREEN + "Spawn point added to team '" + args[2] + "'.");
                });
            }
            case "setgametype" -> {
                if (args.length < 3) {
                    sender.sendMessage(ChatColor.RED + "Usage: /arena setgametype <name> <gameId>");
                    return true;
                }
                return requireArena(sender, args, 1, arena -> {
                    if (arenaManager.setGameType(arena, args[2])) {
                        sender.sendMessage(ChatColor.GREEN + "Game type '" + args[2] + "' assigned to '" + arena.getName() + "'.");
                    } else {
                        sender.sendMessage(ChatColor.RED + "No game type '" + args[2] + "' is registered. Is that game's plugin loaded?");
                    }
                });
            }
            case "forcestart" -> {
                return requireArena(sender, args, 1, arena -> {
                    arena.beginCountdown();
                    sender.sendMessage(ChatColor.GREEN + "Forcing countdown on '" + arena.getName() + "'.");
                });
            }
            default -> {
                sender.sendMessage(ChatColor.RED + "Unknown subcommand.");
                return true;
            }
        }
    }

    private Cuboid buildSelection(Player player, CommandSender sender) {
        Location p1 = pos1Selections.get(player.getUniqueId());
        Location p2 = pos2Selections.get(player.getUniqueId());
        if (p1 == null || p2 == null) {
            sender.sendMessage(ChatColor.RED + "Set both corners first with /arena pos1 and /arena pos2.");
            return null;
        }
        return new Cuboid(p1, p2);
    }

    private boolean requirePlayer(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "Only players can do that.");
            return false;
        }
        return true;
    }

    private boolean requireArena(CommandSender sender, String[] args, int index, java.util.function.Consumer<Arena> action) {
        if (args.length <= index) {
            sender.sendMessage(ChatColor.RED + "Missing arena name.");
            return true;
        }
        Optional<Arena> arena = arenaManager.getArena(args[index]);
        if (arena.isEmpty()) {
            sender.sendMessage(ChatColor.RED + "No arena named '" + args[index] + "'.");
            return true;
        }
        action.accept(arena.get());
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> options = new ArrayList<>();
        if (args.length == 1) {
            options.addAll(List.of("create", "remove", "join", "leave", "list", "info", "pos1", "pos2",
                    "setboundary", "addregion", "setlobby", "addteam", "setteamspawn", "setgametype",
                    "forcestart", "capturesnapshot"));
        } else if (args.length == 2) {
            options.addAll(arenaManager.getArenas().stream().map(Arena::getName).toList());
        }
        String current = args[args.length - 1].toLowerCase(Locale.ROOT);
        return options.stream().filter(o -> o.toLowerCase(Locale.ROOT).startsWith(current)).toList();
    }
}
