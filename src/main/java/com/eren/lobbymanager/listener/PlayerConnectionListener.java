package com.eren.lobbymanager.listener;

import com.eren.lobbymanager.LobbyManagerPlugin;
import com.eren.lobbymanager.util.SchedulerCompat;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

public final class PlayerConnectionListener implements Listener {

    private final LobbyManagerPlugin plugin;

    public PlayerConnectionListener(LobbyManagerPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        plugin.selectorItemService().give(player);
        if (!plugin.settings().teleportOnJoin()) {
            return;
        }
        plugin.lobbyService().consumeReturnLobbyId(player.getUniqueId()).thenAccept(optionalLobbyId -> {
            SchedulerCompat.runAtEntity(plugin, player, () -> {
                Location destination = optionalLobbyId
                    .flatMap(plugin.lobbyService()::findLobby)
                    .map(lobby -> lobby.location().toLocation())
                    .orElse(plugin.lobbyService().resolveSpawnLocation().orElse(null));

                if (destination == null) {
                    return;
                }
                player.teleportAsync(destination).thenAccept(success -> {
                    if (Boolean.TRUE.equals(success) && optionalLobbyId.isPresent() && plugin.lobbyService().findLobby(optionalLobbyId.get()).isEmpty()) {
                        SchedulerCompat.runAtEntity(plugin, player, () ->
                            plugin.messages().send(player, "spawn-fallback", "&eSaved lobby was unavailable, so you were sent to spawn."));
                    }
                });
            });
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        plugin.teleportService().cancelWarmup(player.getUniqueId(), false);
        plugin.promptService().clear(player.getUniqueId());
        plugin.lobbyService().findNearestLobby(player.getLocation()).ifPresent(lobby ->
            plugin.lobbyService().markReturnLobby(player.getUniqueId(), lobby.id()));
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        if (!plugin.settings().respawnToSpawn()) {
            return;
        }
        plugin.lobbyService().resolveSpawnLocation().ifPresent(event::setRespawnLocation);
    }

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (event.getTo() == null) {
            return;
        }
        Player player = event.getPlayer();
        if (plugin.teleportService().hasPending(player.getUniqueId()) && plugin.settings().cancelWarmupOnMove()) {
            Location from = event.getFrom();
            Location to = event.getTo();
            if (from.getBlockX() != to.getBlockX() || from.getBlockY() != to.getBlockY() || from.getBlockZ() != to.getBlockZ()) {
                plugin.teleportService().cancelWarmup(player.getUniqueId(), true);
            }
        }
        if (!plugin.settings().voidTeleport()) {
            return;
        }
        if (event.getTo().getY() > event.getTo().getWorld().getMinHeight() - 5) {
            return;
        }
        Location destination = plugin.lobbyService().resolveSpawnLocation().orElse(null);
        if (destination == null) {
            return;
        }
        SchedulerCompat.runAtEntity(plugin, player, () -> player.teleportAsync(destination));
    }
}
