package com.eren.lobbymanager.listener;

import com.eren.lobbymanager.LobbyManagerPlugin;
import com.eren.lobbymanager.model.Lobby;
import com.eren.lobbymanager.util.SchedulerCompat;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Optional;

public final class PlayerConnectionListener implements Listener {

    private final LobbyManagerPlugin plugin;

    public PlayerConnectionListener(LobbyManagerPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        plugin.lobbyService().consumeReturnLobbyId(player.getUniqueId()).thenAccept(savedLobbyId -> {
            SchedulerCompat.runAtEntity(plugin, player, () -> {
                if (!player.isOnline()) {
                    return;
                }
                Optional<String> lobbyId = savedLobbyId;
                if (lobbyId.isPresent()) {
                    Optional<Lobby> lobby = plugin.lobbyService().findLobby(lobbyId.get());
                    if (lobby.isPresent()) {
                        Location location = lobby.get().location().toLocation();
                        if (location != null) {
                            player.teleportAsync(location);
                            return;
                        }
                    }
                    Optional<Location> spawn = plugin.lobbyService().resolveSpawnLocation();
                    if (spawn.isPresent()) {
                        player.teleportAsync(spawn.get());
                        plugin.messages().send(player, "spawn-fallback", "&eSaved lobby was unavailable, so you were sent to spawn.");
                    }
                    return;
                }
                Optional<Location> spawn = plugin.lobbyService().resolveSpawnLocation();
                spawn.ifPresent(player::teleportAsync);
            });
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        plugin.promptService().clear(player.getUniqueId());
        Location location = player.getLocation();
        Optional<Lobby> nearest = plugin.lobbyService().nearestLobbyInWorld(location);
        if (nearest.isPresent()) {
            plugin.lobbyService().markReturnLobby(player.getUniqueId(), nearest.get().id());
        } else {
            plugin.lobbyService().clearReturnLobby(player.getUniqueId());
        }
    }
}
