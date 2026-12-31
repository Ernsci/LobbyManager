package com.eren.lobbymanager.service;

import com.eren.lobbymanager.LobbyManagerPlugin;
import com.eren.lobbymanager.util.SchedulerCompat;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class TeleportService {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();

    private final LobbyManagerPlugin plugin;
    private final Map<UUID, Long> cooldowns = new ConcurrentHashMap<>();
    private final Map<UUID, PendingTeleport> pending = new ConcurrentHashMap<>();

    public TeleportService(LobbyManagerPlugin plugin) {
        this.plugin = plugin;
    }

    public void teleport(Player player, Location target, String successKey, String successFallback, Map<String, String> placeholders) {
        if (target == null || target.getWorld() == null) {
            plugin.messages().send(player, "lobby-not-found", "&cThat lobby does not exist.");
            return;
        }
        UUID uuid = player.getUniqueId();
        long now = System.currentTimeMillis();
        int cooldownSeconds = plugin.settings().teleportCooldownSeconds();
        long readyAt = cooldowns.getOrDefault(uuid, 0L);
        if (cooldownSeconds > 0 && now < readyAt && !player.hasPermission("lobbymanager.bypass.cooldown")) {
            long remaining = Math.max(1L, (readyAt - now + 999L) / 1000L);
            plugin.messages().send(player, "teleport-cooldown", "&cPlease wait &f{seconds}s &cbefore teleporting again.",
                Map.of("seconds", String.valueOf(remaining)));
            return;
        }

        int warmupSeconds = plugin.settings().teleportWarmupSeconds();
        if (warmupSeconds <= 0) {
            teleportNow(player, target, successKey, successFallback, placeholders);
            return;
        }

        cancelWarmup(uuid, false);
        PendingTeleport pendingTeleport = new PendingTeleport(target, successKey, successFallback, placeholders, blockKey(player.getLocation()), warmupSeconds);
        pending.put(uuid, pendingTeleport);
        plugin.messages().send(player, "teleport-warmup", "&eTeleporting in &f{seconds}s&e. Do not move.",
            Map.of("seconds", String.valueOf(warmupSeconds)));
        sendActionBar(player, "&eTeleporting in &f" + warmupSeconds + "s&e...");

        Object handle = SchedulerCompat.runAtEntityTimer(plugin, player, () -> tick(player), 20L, 20L);
        pendingTeleport.taskHandle = handle;
    }

    public boolean hasPending(UUID uuid) {
        return pending.containsKey(uuid);
    }

    public void cancelWarmup(UUID uuid, boolean notify) {
        PendingTeleport pendingTeleport = pending.remove(uuid);
        if (pendingTeleport == null) {
            return;
        }
        SchedulerCompat.cancelTask(pendingTeleport.taskHandle);
        if (notify) {
            Player player = plugin.getServer().getPlayer(uuid);
            if (player != null) {
                plugin.messages().send(player, "teleport-cancelled", "&cTeleport cancelled because you moved.");
                sendActionBar(player, "&cTeleport cancelled.");
            }
        }
    }

    public void handleMove(Player player, Location to) {
        if (!plugin.settings().cancelWarmupOnMove() || to == null) {
            return;
        }
        PendingTeleport pendingTeleport = pending.get(player.getUniqueId());
        if (pendingTeleport == null) {
            return;
        }
        if (!pendingTeleport.startBlockKey.equals(blockKey(to))) {
            cancelWarmup(player.getUniqueId(), true);
        }
    }

    public void clearAll() {
        for (PendingTeleport value : pending.values()) {
            SchedulerCompat.cancelTask(value.taskHandle);
        }
        pending.clear();
        cooldowns.clear();
    }

    private void tick(Player player) {
        UUID uuid = player.getUniqueId();
        PendingTeleport pendingTeleport = pending.get(uuid);
        if (pendingTeleport == null || !player.isOnline()) {
            cancelWarmup(uuid, false);
            return;
        }
        if (plugin.settings().cancelWarmupOnMove() && !pendingTeleport.startBlockKey.equals(blockKey(player.getLocation()))) {
            cancelWarmup(uuid, true);
            return;
        }
        pendingTeleport.remainingSeconds--;
        if (pendingTeleport.remainingSeconds <= 0) {
            pending.remove(uuid);
            SchedulerCompat.cancelTask(pendingTeleport.taskHandle);
            teleportNow(player, pendingTeleport.target, pendingTeleport.successKey, pendingTeleport.successFallback, pendingTeleport.placeholders);
            return;
        }
        sendActionBar(player, "&eTeleporting in &f" + pendingTeleport.remainingSeconds + "s&e...");
    }

    private void teleportNow(Player player, Location target, String successKey, String successFallback, Map<String, String> placeholders) {
        SchedulerCompat.runAtEntity(plugin, player, () -> {
            player.teleportAsync(target).thenAccept(success -> {
                if (!Boolean.TRUE.equals(success)) {
                    return;
                }
                int cooldownSeconds = plugin.settings().teleportCooldownSeconds();
                if (cooldownSeconds > 0) {
                    cooldowns.put(player.getUniqueId(), System.currentTimeMillis() + (cooldownSeconds * 1000L));
                }
                SchedulerCompat.runAtEntity(plugin, player, () -> {
                    plugin.messages().send(player, successKey, successFallback, placeholders);
                    sendActionBar(player, "&aTeleported.");
                });
            });
        });
    }

    private void sendActionBar(Player player, String message) {
        player.sendActionBar(LEGACY.deserialize(message));
    }

    private String blockKey(Location location) {
        String world = location.getWorld() == null ? "world" : location.getWorld().getName();
        return world + ":" + location.getBlockX() + ":" + location.getBlockY() + ":" + location.getBlockZ();
    }

    private static final class PendingTeleport {
        private final Location target;
        private final String successKey;
        private final String successFallback;
        private final Map<String, String> placeholders;
        private final String startBlockKey;
        private int remainingSeconds;
        private Object taskHandle;

        private PendingTeleport(Location target, String successKey, String successFallback, Map<String, String> placeholders, String startBlockKey, int remainingSeconds) {
            this.target = target;
            this.successKey = successKey;
            this.successFallback = successFallback;
            this.placeholders = placeholders;
            this.startBlockKey = startBlockKey;
            this.remainingSeconds = remainingSeconds;
        }
    }
}
