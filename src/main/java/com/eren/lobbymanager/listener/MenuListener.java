package com.eren.lobbymanager.listener;

import com.eren.lobbymanager.LobbyManagerPlugin;
import com.eren.lobbymanager.gui.AdminPanelHolder;
import com.eren.lobbymanager.gui.LobbyEditorHolder;
import com.eren.lobbymanager.gui.LobbySelectorHolder;
import com.eren.lobbymanager.gui.MenuFactory;
import com.eren.lobbymanager.model.Lobby;
import com.eren.lobbymanager.util.SchedulerCompat;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class MenuListener implements Listener {

    private final LobbyManagerPlugin plugin;
    private final MenuFactory menus;
    private final Map<UUID, PendingDelete> pendingDeletes = new ConcurrentHashMap<>();

    public MenuListener(LobbyManagerPlugin plugin) {
        this.plugin = plugin;
        this.menus = new MenuFactory(plugin);
    }

    @EventHandler(ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        InventoryHolder holder = event.getView().getTopInventory().getHolder();
        if (!(holder instanceof LobbySelectorHolder) && !(holder instanceof AdminPanelHolder) && !(holder instanceof LobbyEditorHolder)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getClickedInventory() == null || !event.getClickedInventory().equals(event.getView().getTopInventory())) {
            return;
        }
        ItemStack item = event.getCurrentItem();
        String action = menus.actionOf(item);
        if (action == null) {
            return;
        }
        playClickSound(player);

        if (holder instanceof LobbySelectorHolder) {
            handleSelector(player, action, menus.lobbyIdOf(item));
            return;
        }
        if (!player.hasPermission("lobbymanager.admin")) {
            plugin.messages().send(player, "no-permission", "&cYou do not have permission to do that.");
            player.closeInventory();
            return;
        }
        if (holder instanceof AdminPanelHolder) {
            handleAdmin(player, action, menus.lobbyIdOf(item));
            return;
        }
        handleEditor(player, action, menus.lobbyIdOf(item));
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrag(InventoryDragEvent event) {
        InventoryHolder holder = event.getView().getTopInventory().getHolder();
        if (holder instanceof LobbySelectorHolder || holder instanceof AdminPanelHolder || holder instanceof LobbyEditorHolder) {
            event.setCancelled(true);
        }
    }

    private void handleSelector(Player player, String action, String lobbyId) {
        if (!MenuFactory.ACTION_TELEPORT.equals(action) || lobbyId == null) {
            return;
        }
        Lobby lobby = plugin.lobbyService().findLobby(lobbyId).orElse(null);
        if (lobby == null || lobby.location().toLocation() == null) {
            plugin.messages().send(player, "lobby-not-found", "&cThat lobby does not exist.");
            return;
        }
        if (!lobby.visible() && !player.hasPermission("lobbymanager.admin")) {
            plugin.messages().send(player, "lobby-hidden", "&cThat lobby is not available.");
            return;
        }
        String perm = "lobbymanager.lobby." + lobby.id();
        if (player.isPermissionSet(perm) && !player.hasPermission(perm) && !player.hasPermission("lobbymanager.admin")) {
            plugin.messages().send(player, "lobby-no-permission", "&cYou do not have permission to use this lobby.");
            return;
        }
        player.closeInventory();
        plugin.teleportService().teleport(player, lobby.location().toLocation(), "teleported-lobby", "&aTeleported to lobby &f{lobby}&a.", Map.of("lobby", lobby.displayName()));
    }

    private void handleAdmin(Player player, String action, String lobbyId) {
        if (MenuFactory.ACTION_CREATE.equals(action)) {
            player.closeInventory();
            plugin.promptService().openCreateLobbyPrompt(player.getUniqueId());
            plugin.messages().send(player, "prompt-create-lobby", "&eEnter a unique lobby id in chat.");
            return;
        }
        if (MenuFactory.ACTION_OPEN_EDITOR.equals(action) && lobbyId != null) {
            plugin.lobbyService().findLobby(lobbyId).ifPresent(lobby -> player.openInventory(menus.buildLobbyEditor(lobby)));
        }
    }

    private void handleEditor(Player player, String action, String lobbyId) {
        if (lobbyId == null) {
            return;
        }
        Lobby lobby = plugin.lobbyService().findLobby(lobbyId).orElse(null);
        if (lobby == null) {
            plugin.messages().send(player, "lobby-not-found", "&cThat lobby does not exist.");
            player.closeInventory();
            return;
        }
        switch (action) {
            case MenuFactory.ACTION_SET_LOCATION -> plugin.lobbyService().updateLobbyLocation(lobby.id(), player.getLocation()).thenAccept(updated -> {
                SchedulerCompat.runAtEntity(plugin, player, () -> {
                    plugin.messages().send(player, "lobby-updated", "&aUpdated lobby &f{name}&a.", Map.of("name", updated.displayName()));
                    player.openInventory(menus.buildLobbyEditor(updated));
                });
            });
            case MenuFactory.ACTION_SET_DISPLAY_NAME -> {
                player.closeInventory();
                plugin.promptService().openDisplayNamePrompt(player.getUniqueId(), lobby.id());
                plugin.messages().send(player, "prompt-display-name", "&eEnter a new display name in chat.");
            }
            case MenuFactory.ACTION_SET_ICON -> {
                player.closeInventory();
                plugin.promptService().openIconPrompt(player.getUniqueId(), lobby.id());
                plugin.messages().send(player, "prompt-icon", "&eEnter a valid Material name in chat, like &fCOMPASS&e.");
            }
            case MenuFactory.ACTION_TOGGLE_VISIBILITY -> plugin.lobbyService().toggleVisibility(lobby.id()).thenAccept(updated -> {
                SchedulerCompat.runAtEntity(plugin, player, () -> {
                    plugin.messages().send(player, "lobby-updated", "&aUpdated lobby &f{name}&a.", Map.of("name", updated.displayName()));
                    player.openInventory(menus.buildLobbyEditor(updated));
                });
            });
            case MenuFactory.ACTION_DELETE -> {
                PendingDelete pending = pendingDeletes.get(player.getUniqueId());
                long now = System.currentTimeMillis();
                if (pending == null || !pending.lobbyId().equals(lobby.id()) || now - pending.createdAt() > 10000L) {
                    pendingDeletes.put(player.getUniqueId(), new PendingDelete(lobby.id(), now));
                    plugin.messages().send(player, "delete-confirm", "&eClick delete again to confirm removing &f{name}&e.", Map.of("name", lobby.displayName()));
                    return;
                }
                pendingDeletes.remove(player.getUniqueId());
                plugin.lobbyService().deleteLobby(lobby.id()).thenRun(() -> {
                    SchedulerCompat.runAtEntity(plugin, player, () -> {
                        plugin.messages().send(player, "lobby-deleted", "&cDeleted lobby &f{name}&c.", Map.of("name", lobby.displayName()));
                        player.openInventory(menus.buildAdminPanel());
                    });
                });
            }
            case MenuFactory.ACTION_BACK -> player.openInventory(menus.buildAdminPanel());
            default -> {
            }
        }
    }

    private void playClickSound(Player player) {
        if (!plugin.settings().clickSoundEnabled()) {
            return;
        }
        String name = plugin.settings().clickSoundName();
        if (name == null || name.isBlank()) {
            return;
        }
        try {
            Sound sound = Sound.valueOf(name.trim().toUpperCase(Locale.ROOT));
            player.playSound(player.getLocation(), sound, plugin.settings().clickSoundVolume(), plugin.settings().clickSoundPitch());
        } catch (IllegalArgumentException ignored) {
        }
    }

    private record PendingDelete(String lobbyId, long createdAt) {
    }
}
