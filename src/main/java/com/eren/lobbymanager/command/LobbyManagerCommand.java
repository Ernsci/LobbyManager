package com.eren.lobbymanager.command;

import com.eren.lobbymanager.LobbyManagerPlugin;
import com.eren.lobbymanager.gui.MenuFactory;
import com.eren.lobbymanager.model.Lobby;
import com.eren.lobbymanager.util.SchedulerCompat;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class LobbyManagerCommand implements CommandExecutor, TabCompleter {

    private final LobbyManagerPlugin plugin;
    private final MenuFactory menuFactory;

    public LobbyManagerCommand(LobbyManagerPlugin plugin) {
        this.plugin = plugin;
        this.menuFactory = new MenuFactory(plugin);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("support")) {
            plugin.messages().send(sender, "support", "&bSupport: &fhttps://discord.gg/MwjpYSA5jg");
            return true;
        }
        if (!sender.hasPermission("lobbymanager.admin")) {
            plugin.messages().send(sender, "no-permission", "&cYou do not have permission to do that.");
            return true;
        }
        if (args.length == 0) {
            sendUsage(sender);
            return true;
        }

        String subcommand = args[0].toLowerCase(Locale.ROOT);
        switch (subcommand) {
            case "setspawn" -> {
                if (!plugin.messages().requirePlayer(sender)) {
                    return true;
                }
                Player player = (Player) sender;
                plugin.lobbyService().saveSpawn(player.getLocation()).thenRun(() ->
                    SchedulerCompat.runAtEntity(plugin, player, () ->
                        plugin.messages().send(player, "spawn-saved", "&aSpawn location saved.")));
            }
            case "reload" -> {
                plugin.reloadPluginState();
                plugin.messages().send(sender, "config-reloaded", "&aLobbyManager configuration reloaded.");
            }
            case "info" -> sender.sendMessage(plugin.messages().component(
                "&6LobbyManager &8» &fStorage: &e" + plugin.lobbyService().storageDescription()
                    + "\n&6LobbyManager &8» &fSpawn set: &e" + plugin.lobbyService().spawn().isPresent()
                    + "\n&6LobbyManager &8» &fLobbies: &e" + plugin.lobbyService().allLobbies().size()
                    + "\n&6LobbyManager &8» &fVersion: &e" + plugin.getPluginMeta().getVersion()
            ));
            case "admin" -> {
                if (!plugin.messages().requirePlayer(sender)) {
                    return true;
                }
                ((Player) sender).openInventory(menuFactory.buildAdminPanel());
            }
            case "setlobby" -> {
                if (!plugin.messages().requirePlayer(sender)) {
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage(plugin.messages().component("&6LobbyManager &8» &f/lm setlobby <id>"));
                    return true;
                }
                Player player = (Player) sender;
                String id = args[1].toLowerCase(Locale.ROOT);
                Lobby existing = plugin.lobbyService().findLobby(id).orElse(null);
                if (existing == null) {
                    plugin.lobbyService().createLobby(id).thenCompose(created -> plugin.lobbyService().updateLobbyLocation(id, player.getLocation())).thenAccept(updated -> {
                        SchedulerCompat.runAtEntity(plugin, player, () -> plugin.messages().send(player, "lobby-set", "&aSet lobby &f{name} &ato your current location.", Map.of("name", updated.displayName())));
                    }).exceptionally(ex -> {
                        SchedulerCompat.runAtEntity(plugin, player, () -> plugin.messages().send(player, "invalid-name", "&cLobby ids must be lowercase letters, numbers, underscores, or hyphens."));
                        return null;
                    });
                } else {
                    plugin.lobbyService().updateLobbyLocation(id, player.getLocation()).thenAccept(updated -> {
                        SchedulerCompat.runAtEntity(plugin, player, () -> plugin.messages().send(player, "lobby-set", "&aSet lobby &f{name} &ato your current location.", Map.of("name", updated.displayName())));
                    });
                }
            }
            case "dellobby" -> {
                if (args.length < 2) {
                    sender.sendMessage(plugin.messages().component("&6LobbyManager &8» &f/lm dellobby <id>"));
                    return true;
                }
                String id = args[1].toLowerCase(Locale.ROOT);
                Lobby lobby = plugin.lobbyService().findLobby(id).orElse(null);
                if (lobby == null) {
                    plugin.messages().send(sender, "lobby-not-found", "&cThat lobby does not exist.");
                    return true;
                }
                String display = lobby.displayName();
                plugin.lobbyService().deleteLobby(id).thenRun(() -> {
                    SchedulerCompat.runGlobal(plugin, () -> plugin.messages().send(sender, "lobby-removed", "&cRemoved lobby &f{name}&c.", Map.of("name", display)));
                });
            }
            default -> sendUsage(sender);
        }
        return true;
    }

    private void sendUsage(CommandSender sender) {
        sender.sendMessage(plugin.messages().component("&6LobbyManager &8» &f/lm setspawn &7- Save the main spawn"));
        sender.sendMessage(plugin.messages().component("&6LobbyManager &8» &f/lm setlobby <id> &7- Create/update a lobby at your location"));
        sender.sendMessage(plugin.messages().component("&6LobbyManager &8» &f/lm dellobby <id> &7- Delete a lobby"));
        sender.sendMessage(plugin.messages().component("&6LobbyManager &8» &f/lm reload &7- Reload config and storage"));
        sender.sendMessage(plugin.messages().component("&6LobbyManager &8» &f/lm info &7- View plugin status"));
        sender.sendMessage(plugin.messages().component("&6LobbyManager &8» &f/lm admin &7- Open the admin GUI"));
        sender.sendMessage(plugin.messages().component("&6LobbyManager &8» &f/lm support &7- Show support link"));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> options = sender.hasPermission("lobbymanager.admin")
                ? Arrays.asList("setspawn", "setlobby", "dellobby", "reload", "info", "admin", "support")
                : List.of("support");
            return options.stream()
                .filter(value -> value.startsWith(args[0].toLowerCase(Locale.ROOT)))
                .toList();
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("dellobby") || args[0].equalsIgnoreCase("setlobby"))) {
            String prefix = args[1].toLowerCase(Locale.ROOT);
            return plugin.lobbyService().allLobbies().stream().map(Lobby::id).filter(id -> id.startsWith(prefix)).toList();
        }
        return Collections.emptyList();
    }
}
