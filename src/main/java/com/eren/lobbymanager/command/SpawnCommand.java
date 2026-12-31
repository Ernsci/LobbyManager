package com.eren.lobbymanager.command;

import com.eren.lobbymanager.LobbyManagerPlugin;
import com.eren.lobbymanager.util.SchedulerCompat;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public final class SpawnCommand implements CommandExecutor, TabCompleter {

    private final LobbyManagerPlugin plugin;

    public SpawnCommand(LobbyManagerPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!plugin.messages().requirePlayer(sender)) {
            return true;
        }
        if (!sender.hasPermission("lobbymanager.spawn")) {
            plugin.messages().send(sender, "no-permission", "&cYou do not have permission to do that.");
            return true;
        }
        Player player = (Player) sender;
        var spawn = plugin.lobbyService().resolveSpawnLocation().orElse(null);
        if (spawn == null) {
            plugin.messages().send(player, "spawn-not-set", "&cSpawn has not been set yet.");
            return true;
        }
        SchedulerCompat.runAtEntity(plugin, player, () -> {
            player.teleportAsync(spawn);
            plugin.messages().send(player, "teleported-spawn", "&aTeleported to spawn.");
        });
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return Collections.emptyList();
    }
}
