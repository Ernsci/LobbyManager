package com.eren.lobbymanager.listener;

import com.eren.lobbymanager.LobbyManagerPlugin;
import com.eren.lobbymanager.gui.AdminPanelHolder;
import com.eren.lobbymanager.gui.LobbyEditorHolder;
import com.eren.lobbymanager.gui.LobbySelectorHolder;
import com.eren.lobbymanager.gui.MenuFactory;
import com.eren.lobbymanager.model.Lobby;
import com.eren.lobbymanager.util.SchedulerCompat;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class MenuListener implements Listener {

    private final LobbyManagerPlugin plugin;
    private final MenuFactory menuFactory;
    private final Map<UUID, PendingDelete> pendingDeletes = new ConcurrentHashMap<>();

    public MenuListener(LobbyManagerPlugin plugin) {
        this.plugin = plugin;
        this.menuFactory = new MenuFactory(plugin);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        InventoryHolder holder = event.getView().getTopInventory().getHolder();
        if (!isMenu(holder)) {
            return;
        }

        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getClickedInventory() == null || !isMenu(event.getClickedInventory().getHolder())) {
            return;
        }

        ItemStack currentItem = event.getCurrentItem();
        String action = menuFactory.actionOf(currentItem);
        String lobbyId = menuFactory.lobbyIdOf(currentItem);
        if (action == null) {
            return;
        }

        switch (action) {
            case MenuFactory.ACTION_TELEPORT -> {
                Lobby lobby = lobbyId == null ? null : plugin.lobbyService().findLobby(lobbyId).orElse(null);
                if (lobby == null || lobby.location().toLocation() == null) {
                    plugin.messages().send(player, "lobby-not-found", "&cThat lobby does not exist.");
                    player.closeInventory();
                    return;
                }
                player.closeInventory();
                SchedulerCompat.runAtEntity(plugin, player, () -> {
                    player.teleportAsync(lobby.location().toLocation());
                    plugin.messages().send(player, "teleported-lobby", "&aTeleported to lobby &f{lobby}&a.", Map.of("lobby", lobby.displayName()));
                });
            }
            case MenuFactory.ACTION_CREATE -> {
                plugin.promptService().openCreateLobbyPrompt(player.getUniqueId());
                plugin.messages().send(player, "prompt-create-lobby", "&eEnter a unique lobby id in chat.");
                plugin.messages().send(player, "type-cancel", "&7Type your response in chat or type &fcancel &7to stop.");
                player.closeInventory();
            }
            case MenuFactory.ACTION_OPEN_EDITOR -> {
                if (lobbyId == null) {
                    return;
                }
                plugin.lobbyService().findLobby(lobbyId).ifPresent(lobby -> player.openInventory(menuFactory.buildLobbyEditor(lobby)));
            }
            case MenuFactory.ACTION_SET_LOCATION -> {
                if (lobbyId == null) {
                    return;
                }
                plugin.lobbyService().updateLobbyLocation(lobbyId, player.getLocation()).thenAccept(updated ->
                    SchedulerCompat.runAtEntity(plugin, player, () -> {
                        plugin.messages().send(player, "lobby-updated", "&aUpdated lobby &f{name}&a.", Map.of("name", updated.displayName()));
                        player.openInventory(menuFactory.buildLobbyEditor(updated));
                    }));
            }
            case MenuFactory.ACTION_SET_DISPLAY_NAME -> {
                if (lobbyId == null) {
                    return;
                }
                plugin.promptService().openDisplayNamePrompt(player.getUniqueId(), lobbyId);
                plugin.messages().send(player, "prompt-display-name", "&eEnter a new display name in chat.");
                plugin.messages().send(player, "type-cancel", "&7Type your response in chat or type &fcancel &7to stop.");
                player.closeInventory();
            }
            case MenuFactory.ACTION_SET_ICON -> {
                if (lobbyId == null) {
                    return;
                }
                plugin.promptService().openIconPrompt(player.getUniqueId(), lobbyId);
                plugin.messages().send(player, "prompt-icon", "&eEnter a valid Material name in chat, like &fCOMPASS&e.");
                plugin.messages().send(player, "type-cancel", "&7Type your response in chat or type &fcancel &7to stop.");
                player.closeInventory();
            }
            case MenuFactory.ACTION_TOGGLE_VISIBILITY -> {
                if (lobbyId == null) {
                    return;
                }
                plugin.lobbyService().toggleVisibility(lobbyId).thenAccept(updated ->
                    SchedulerCompat.runAtEntity(plugin, player, () -> {
                        plugin.messages().send(player, "lobby-updated", "&aUpdated lobby &f{name}&a.", Map.of("name", updated.displayName()));
                        player.openInventory(menuFactory.buildLobbyEditor(updated));
                    }));
            }
            case MenuFactory.ACTION_DELETE -> {
                if (lobbyId == null) {
                    return;
                }
                PendingDelete pending = pendingDeletes.get(player.getUniqueId());
                long now = System.currentTimeMillis();
                if (pending == null || !pending.lobbyId().equals(lobbyId) || now - pending.createdAt() > 10000L) {
                    pendingDeletes.put(player.getUniqueId(), new PendingDelete(lobbyId, now));
                    plugin.messages().send(player, "delete-confirm", "&eClick delete again to confirm removing &f{name}&e.", Map.of("name", lobbyId));
                    return;
                }
                pendingDeletes.remove(player.getUniqueId());
                plugin.lobbyService().deleteLobby(lobbyId).thenRun(() ->
                    SchedulerCompat.runAtEntity(plugin, player, () -> {
                        plugin.messages().send(player, "lobby-deleted", "&cDeleted lobby &f{name}&c.", Map.of("name", lobbyId));
                        player.openInventory(menuFactory.buildAdminPanel());
                    }));
            }
            case MenuFactory.ACTION_BACK -> player.openInventory(menuFactory.buildAdminPanel());
            default -> {
            }
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        InventoryHolder holder = event.getView().getTopInventory().getHolder();
        if (!isMenu(holder)) {
            return;
        }
        for (int slot : event.getRawSlots()) {
            if (slot < event.getView().getTopInventory().getSize()) {
                event.setCancelled(true);
                return;
            }
        }
    }

    private boolean isMenu(InventoryHolder holder) {
        return holder instanceof LobbySelectorHolder || holder instanceof AdminPanelHolder || holder instanceof LobbyEditorHolder;
    }

    private record PendingDelete(String lobbyId, long createdAt) {
    }
}
