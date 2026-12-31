package com.eren.lobbymanager.listener;

import com.eren.lobbymanager.LobbyManagerPlugin;
import com.eren.lobbymanager.gui.MenuFactory;
import com.eren.lobbymanager.model.Lobby;
import com.eren.lobbymanager.service.PromptService.PromptRequest;
import com.eren.lobbymanager.service.PromptService.PromptType;
import com.eren.lobbymanager.util.SchedulerCompat;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

import java.util.Locale;
import java.util.Map;

public final class PromptListener implements Listener {

    private final LobbyManagerPlugin plugin;
    private final MenuFactory menuFactory;

    public PromptListener(LobbyManagerPlugin plugin) {
        this.plugin = plugin;
        this.menuFactory = new MenuFactory(plugin);
    }

    @EventHandler
    public void onAsyncChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        PromptRequest request = plugin.promptService().get(player.getUniqueId());
        if (request == null) {
            return;
        }

        event.setCancelled(true);
        String message = event.getMessage().trim();
        SchedulerCompat.runAtEntity(plugin, player, () -> handlePrompt(player, request, message));
    }

    private void handlePrompt(Player player, PromptRequest request, String message) {
        plugin.promptService().remove(player.getUniqueId());
        if (message.equalsIgnoreCase("cancel")) {
            plugin.messages().send(player, "action-cancelled", "&7Action cancelled.");
            return;
        }

        if (request.type() == PromptType.CREATE_LOBBY) {
            String normalizedId = plugin.lobbyService().normalizeId(message);
            if (!plugin.lobbyService().isValidLobbyId(normalizedId)) {
                plugin.promptService().openCreateLobbyPrompt(player.getUniqueId());
                plugin.messages().send(player, "invalid-name", "&cLobby ids must be lowercase letters, numbers, underscores, or hyphens.");
                plugin.messages().send(player, "type-cancel", "&7Type your response in chat or type &fcancel &7to stop.");
                return;
            }
            if (plugin.lobbyService().findLobby(normalizedId).isPresent()) {
                plugin.promptService().openCreateLobbyPrompt(player.getUniqueId());
                plugin.messages().send(player, "invalid-name", "&cA lobby with that id already exists.");
                plugin.messages().send(player, "type-cancel", "&7Type your response in chat or type &fcancel &7to stop.");
                return;
            }
            plugin.lobbyService().createLobby(normalizedId).thenCompose(lobby ->
                plugin.lobbyService().updateLobbyLocation(lobby.id(), player.getLocation()).thenApply(updated -> updated)
            ).thenAccept(updated -> SchedulerCompat.runAtEntity(plugin, player, () -> {
                plugin.messages().send(player, "lobby-created", "&aCreated lobby &f{name}&a.", Map.of("name", updated.id()));
                plugin.lobbyService().findLobby(updated.id()).ifPresent(found -> player.openInventory(menuFactory.buildLobbyEditor(found)));
            }));
            return;
        }

        String lobbyId = request.lobbyId();
        Lobby lobby = plugin.lobbyService().findLobby(lobbyId).orElse(null);
        if (lobby == null) {
            plugin.messages().send(player, "lobby-not-found", "&cThat lobby does not exist.");
            return;
        }

        if (request.type() == PromptType.DISPLAY_NAME) {
            plugin.lobbyService().updateDisplayName(lobbyId, message).thenAccept(updated ->
                SchedulerCompat.runAtEntity(plugin, player, () -> {
                    plugin.messages().send(player, "lobby-updated", "&aUpdated lobby &f{name}&a.", Map.of("name", updated.displayName()));
                    player.openInventory(menuFactory.buildLobbyEditor(updated));
                }));
            return;
        }

        if (request.type() == PromptType.ICON) {
            Material material = Material.matchMaterial(message.toUpperCase(Locale.ROOT), true);
            if (material == null || !material.isItem()) {
                plugin.promptService().openIconPrompt(player.getUniqueId(), lobbyId);
                plugin.messages().send(player, "invalid-material", "&cThat material is not valid.");
                plugin.messages().send(player, "type-cancel", "&7Type your response in chat or type &fcancel &7to stop.");
                return;
            }
            plugin.lobbyService().updateIcon(lobbyId, material).thenAccept(updated ->
                SchedulerCompat.runAtEntity(plugin, player, () -> {
                    plugin.messages().send(player, "lobby-updated", "&aUpdated lobby &f{name}&a.", Map.of("name", updated.displayName()));
                    player.openInventory(menuFactory.buildLobbyEditor(updated));
                }));
        }
    }
}
