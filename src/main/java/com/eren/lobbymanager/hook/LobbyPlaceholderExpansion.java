package com.eren.lobbymanager.hook;

import com.eren.lobbymanager.LobbyManagerPlugin;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

public final class LobbyPlaceholderExpansion extends PlaceholderExpansion {

    private final LobbyManagerPlugin plugin;

    public LobbyPlaceholderExpansion(LobbyManagerPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getIdentifier() {
        return "lobbymanager";
    }

    @Override
    public String getAuthor() {
        return "AzStudio";
    }

    @Override
    public String getVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, String params) {
        if (params.equalsIgnoreCase("lobby_count")) {
            return String.valueOf(plugin.lobbyService().allLobbies().size());
        }
        if (params.equalsIgnoreCase("visible_lobby_count")) {
            return String.valueOf(plugin.lobbyService().visibleLobbies().size());
        }
        if (params.equalsIgnoreCase("spawn_set")) {
            return String.valueOf(plugin.lobbyService().spawn().isPresent());
        }
        if (params.equalsIgnoreCase("current_lobby") || params.equalsIgnoreCase("lobby")) {
            if (player instanceof Player online) {
                String id = plugin.lobbyService().playerLobbyId(online.getUniqueId());
                if (id == null) {
                    return "none";
                }
                return plugin.lobbyService().findLobby(id).map(lobby -> lobby.displayName()).orElse(id);
            }
            return "none";
        }
        if (params.equalsIgnoreCase("current_lobby_id") || params.equalsIgnoreCase("lobby_id")) {
            if (player instanceof Player online) {
                String id = plugin.lobbyService().playerLobbyId(online.getUniqueId());
                return id == null ? "none" : id;
            }
            return "none";
        }
        return null;
    }
}
