package com.eren.lobbymanager.service;

import com.eren.lobbymanager.LobbyManagerPlugin;
import com.eren.lobbymanager.config.PluginSettings;
import com.eren.lobbymanager.model.Lobby;
import com.eren.lobbymanager.model.SerializedLocation;
import com.eren.lobbymanager.storage.StorageProvider;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public final class LobbyService {

    private final LobbyManagerPlugin plugin;
    private StorageProvider storageProvider;
    private PluginSettings settings;
    private volatile SerializedLocation spawn;
    private final Map<String, Lobby> lobbies = new LinkedHashMap<>();
    private final Map<UUID, String> lastLobbyByPlayer = new java.util.concurrent.ConcurrentHashMap<>();

    public LobbyService(LobbyManagerPlugin plugin, StorageProvider storageProvider, PluginSettings settings) {
        this.plugin = plugin;
        this.storageProvider = storageProvider;
        this.settings = settings;
        loadFromStorage();
    }

    public synchronized void reload(StorageProvider storageProvider, PluginSettings settings) {
        this.storageProvider = storageProvider;
        this.settings = settings;
        loadFromStorage();
    }

    public synchronized void loadFromStorage() {
        this.spawn = storageProvider.spawnRepository().load().orElse(null);
        this.lobbies.clear();
        for (Lobby lobby : storageProvider.lobbyRepository().findAll()) {
            this.lobbies.put(lobby.id(), lobby);
        }
    }

    public CompletableFuture<Void> reloadAsync(StorageProvider storageProvider, PluginSettings settings) {
        this.storageProvider = storageProvider;
        this.settings = settings;
        return storageProvider.supplyAsync(() -> {
            SerializedLocation loadedSpawn = storageProvider.spawnRepository().load().orElse(null);
            List<Lobby> loadedLobbies = storageProvider.lobbyRepository().findAll();
            return new LoadedState(loadedSpawn, loadedLobbies);
        }).thenAccept(state -> {
            synchronized (this) {
                this.spawn = state.spawn;
                this.lobbies.clear();
                for (Lobby lobby : state.lobbies) {
                    this.lobbies.put(lobby.id(), lobby);
                }
            }
        });
    }

    public synchronized Optional<SerializedLocation> spawn() {
        return Optional.ofNullable(spawn);
    }

    public CompletableFuture<Void> saveSpawn(Location location) {
        SerializedLocation serializedLocation = SerializedLocation.fromLocation(location);
        synchronized (this) {
            this.spawn = serializedLocation;
        }
        return storageProvider.runAsync(() -> storageProvider.spawnRepository().save(serializedLocation));
    }

    public synchronized Collection<Lobby> allLobbies() {
        return lobbies.values().stream()
            .sorted(Comparator.comparing(Lobby::id))
            .toList();
    }

    public synchronized List<Lobby> visibleLobbies() {
        return lobbies.values().stream()
            .filter(Lobby::visible)
            .sorted(Comparator.comparing(Lobby::displayName, String.CASE_INSENSITIVE_ORDER))
            .toList();
    }

    public synchronized Optional<Lobby> findLobby(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(lobbies.get(id.toLowerCase(Locale.ROOT)));
    }

    public CompletableFuture<Lobby> createLobby(String id) {
        String normalizedId = normalizeId(id);
        Location base = plugin.getServer().getWorlds().isEmpty() ? null : plugin.getServer().getWorlds().getFirst().getSpawnLocation();
        if (base == null) {
            return CompletableFuture.failedFuture(new IllegalStateException("No world loaded"));
        }
        Lobby lobby = new Lobby(
            normalizedId,
            prettifyName(normalizedId),
            settings.defaultIcon(),
            true,
            SerializedLocation.fromLocation(base)
        );
        synchronized (this) {
            lobbies.put(normalizedId, lobby);
        }
        return storageProvider.runAsync(() -> storageProvider.lobbyRepository().save(lobby)).thenApply(ignored -> lobby);
    }

    public CompletableFuture<Void> saveLobby(Lobby lobby) {
        synchronized (this) {
            lobbies.put(lobby.id(), lobby);
        }
        return storageProvider.runAsync(() -> storageProvider.lobbyRepository().save(lobby));
    }

    public CompletableFuture<Void> deleteLobby(String id) {
        String normalized = normalizeId(id);
        synchronized (this) {
            lobbies.remove(normalized);
        }
        return storageProvider.runAsync(() -> storageProvider.lobbyRepository().delete(normalized));
    }

    public boolean isValidLobbyId(String value) {
        return value != null && value.matches("[a-z0-9_-]+");
    }

    public String normalizeId(String value) {
        return value.toLowerCase(Locale.ROOT).trim();
    }

    public String prettifyName(String id) {
        String[] parts = id.replace('-', ' ').replace('_', ' ').split("\\s+");
        List<String> words = new ArrayList<>();
        for (String part : parts) {
            if (part.isBlank()) {
                continue;
            }
            words.add(part.substring(0, 1).toUpperCase(Locale.ROOT) + part.substring(1).toLowerCase(Locale.ROOT));
        }
        return String.join(" ", words);
    }

    public synchronized Optional<Location> resolveSpawnLocation() {
        return spawn == null ? Optional.empty() : Optional.ofNullable(spawn.toLocation());
    }

    public synchronized Optional<Location> resolveLobbyLocation(String id) {
        return findLobby(id)
            .map(Lobby::location)
            .map(SerializedLocation::toLocation);
    }

    public synchronized Optional<Lobby> nearestLobbyInWorld(Location location) {
        if (location.getWorld() == null) {
            return Optional.empty();
        }
        return lobbies.values().stream()
            .filter(lobby -> lobby.location().world().equalsIgnoreCase(location.getWorld().getName()))
            .min(Comparator.comparingDouble(lobby -> {
                Location target = lobby.location().toLocation();
                if (target == null || target.getWorld() == null || !target.getWorld().equals(location.getWorld())) {
                    return Double.MAX_VALUE;
                }
                return target.distanceSquared(location);
            }));
    }

    public synchronized Optional<Lobby> findNearestLobby(Location location) {
        if (location == null || location.getWorld() == null) {
            return Optional.empty();
        }
        return lobbies.values().stream()
            .filter(lobby -> lobby.location().world().equalsIgnoreCase(location.getWorld().getName()))
            .min(Comparator.comparingDouble(lobby -> {
                Location target = lobby.location().toLocation();
                if (target == null || target.getWorld() == null || !target.getWorld().equals(location.getWorld())) {
                    return Double.MAX_VALUE;
                }
                return target.distanceSquared(location);
            }));
    }

    public CompletableFuture<Void> markReturnLobby(UUID playerId, String lobbyId) {
        lastLobbyByPlayer.put(playerId, lobbyId);
        return storageProvider.runAsync(() -> storageProvider.playerStateRepository().saveReturnLobby(playerId, lobbyId));
    }

    public CompletableFuture<Optional<String>> consumeReturnLobbyId(UUID playerId) {
        return storageProvider.supplyAsync(() -> {
            Optional<String> lobbyId = storageProvider.playerStateRepository().loadReturnLobby(playerId);
            if (lobbyId.isPresent()) {
                storageProvider.playerStateRepository().clearReturnLobby(playerId);
            }
            return lobbyId;
        }).thenApply(result -> {
            result.ifPresent(id -> lastLobbyByPlayer.put(playerId, id));
            return result;
        });
    }

    public CompletableFuture<Void> clearReturnLobby(UUID playerId) {
        lastLobbyByPlayer.remove(playerId);
        return storageProvider.runAsync(() -> storageProvider.playerStateRepository().clearReturnLobby(playerId));
    }

    public String storageDescription() {
        return storageProvider.description();
    }

    public String playerLobbyId(UUID playerId) {
        return lastLobbyByPlayer.get(playerId);
    }

    public Material defaultIcon() {
        return settings.defaultIcon();
    }

    public CompletableFuture<Lobby> updateLobbyLocation(String lobbyId, Location location) {
        Lobby updated = findLobby(lobbyId).orElseThrow().withLocation(SerializedLocation.fromLocation(location));
        return saveLobby(updated).thenApply(ignored -> updated);
    }

    public CompletableFuture<Lobby> updateDisplayName(String lobbyId, String displayName) {
        Lobby updated = findLobby(lobbyId).orElseThrow().withDisplayName(displayName);
        return saveLobby(updated).thenApply(ignored -> updated);
    }

    public CompletableFuture<Lobby> updateIcon(String lobbyId, Material icon) {
        Lobby updated = findLobby(lobbyId).orElseThrow().withIcon(icon);
        return saveLobby(updated).thenApply(ignored -> updated);
    }

    public CompletableFuture<Lobby> toggleVisibility(String lobbyId) {
        Lobby updated = findLobby(lobbyId).orElseThrow();
        Lobby toggled = updated.withVisible(!updated.visible());
        return saveLobby(toggled).thenApply(ignored -> toggled);
    }

    private record LoadedState(SerializedLocation spawn, List<Lobby> lobbies) {
    }
}
