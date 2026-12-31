package com.eren.lobbymanager.command;

import com.eren.lobbymanager.LobbyManagerPlugin;
import com.eren.lobbymanager.gui.MenuFactory;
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
            ));
            case "admin" -> {
                if (!plugin.messages().requirePlayer(sender)) {
                    return true;
                }
                ((Player) sender).openInventory(menuFactory.buildAdminPanel());
            }
            default -> sendUsage(sender);
        }
        return true;
    }

    private void sendUsage(CommandSender sender) {
        sender.sendMessage(plugin.messages().component("&6LobbyManager &8» &f/lm setspawn &7- Save the main spawn"));
        sender.sendMessage(plugin.messages().component("&6LobbyManager &8» &f/lm reload &7- Reload config and storage"));
        sender.sendMessage(plugin.messages().component("&6LobbyManager &8» &f/lm info &7- View plugin status"));
        sender.sendMessage(plugin.messages().component("&6LobbyManager &8» &f/lm admin &7- Open the admin GUI"));
        sender.sendMessage(plugin.messages().component("&6LobbyManager &8» &f/lm support &7- Show support link"));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1) {
            return Collections.emptyList();
        }
        List<String> options = sender.hasPermission("lobbymanager.admin")
            ? Arrays.asList("setspawn", "reload", "info", "admin", "support")
            : List.of("support");
        return options.stream()
            .filter(value -> value.startsWith(args[0].toLowerCase(Locale.ROOT)))
            .toList();
    }
}
