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

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class LobbyCommand implements CommandExecutor, TabCompleter {

    private final LobbyManagerPlugin plugin;
    private final MenuFactory menuFactory;

    public LobbyCommand(LobbyManagerPlugin plugin) {
        this.plugin = plugin;
        this.menuFactory = new MenuFactory(plugin);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!plugin.messages().requirePlayer(sender)) {
            return true;
        }
        if (!sender.hasPermission("lobbymanager.lobby")) {
            plugin.messages().send(sender, "no-permission", "&cYou do not have permission to do that.");
            return true;
        }
        Player player = (Player) sender;
        if (args.length == 0) {
            player.openInventory(menuFactory.buildLobbySelector());
            return true;
        }
        if (!plugin.settings().directLobbyCommandEnabled()) {
            player.openInventory(menuFactory.buildLobbySelector());
            return true;
        }

        String lobbyId = args[0].toLowerCase(Locale.ROOT);
        Lobby lobby = plugin.lobbyService().findLobby(lobbyId).orElse(null);
        if (lobby == null) {
            plugin.messages().send(player, "lobby-not-found", "&cThat lobby does not exist.");
            return true;
        }
        if (!lobby.visible() && !player.hasPermission("lobbymanager.admin")) {
            plugin.messages().send(player, "lobby-hidden", "&cThat lobby is not available.");
            return true;
        }
        if (lobby.location().toLocation() == null) {
            plugin.messages().send(player, "lobby-not-found", "&cThat lobby does not exist.");
            return true;
        }
        SchedulerCompat.runAtEntity(plugin, player, () -> {
            player.teleportAsync(lobby.location().toLocation());
            plugin.messages().send(player, "teleported-lobby", "&aTeleported to lobby &f{lobby}&a.", Map.of("lobby", lobby.displayName()));
        });
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1) {
            return Collections.emptyList();
        }
        String prefix = args[0].toLowerCase(Locale.ROOT);
        boolean admin = sender.hasPermission("lobbymanager.admin");
        return plugin.lobbyService().allLobbies().stream()
            .filter(lobby -> admin || lobby.visible())
            .map(Lobby::id)
            .filter(id -> id.startsWith(prefix))
            .toList();
    }
}
