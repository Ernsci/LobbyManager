package com.eren.lobbymanager.service;

import com.eren.lobbymanager.LobbyManagerPlugin;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class PromptService {

    private final LobbyManagerPlugin plugin;
    private final Map<UUID, PromptRequest> requests = new ConcurrentHashMap<>();

    public PromptService(LobbyManagerPlugin plugin) {
        this.plugin = plugin;
    }

    public void openCreateLobbyPrompt(UUID playerId) {
        requests.put(playerId, new PromptRequest(PromptType.CREATE_LOBBY, null));
    }

    public void openDisplayNamePrompt(UUID playerId, String lobbyId) {
        requests.put(playerId, new PromptRequest(PromptType.DISPLAY_NAME, lobbyId));
    }

    public void openIconPrompt(UUID playerId, String lobbyId) {
        requests.put(playerId, new PromptRequest(PromptType.ICON, lobbyId));
    }

    public PromptRequest remove(UUID playerId) {
        return requests.remove(playerId);
    }

    public PromptRequest get(UUID playerId) {
        return requests.get(playerId);
    }

    public boolean hasPrompt(UUID playerId) {
        return requests.containsKey(playerId);
    }

    public void clear(UUID playerId) {
        requests.remove(playerId);
    }

    public void clearAll() {
        requests.clear();
    }

    public enum PromptType {
        CREATE_LOBBY,
        DISPLAY_NAME,
        ICON
    }

    public record PromptRequest(PromptType type, String lobbyId) {
    }
}
