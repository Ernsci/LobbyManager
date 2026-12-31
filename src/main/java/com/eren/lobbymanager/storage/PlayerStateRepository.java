package com.eren.lobbymanager.storage;

import java.util.Optional;
import java.util.UUID;

public interface PlayerStateRepository {

    void saveReturnLobby(UUID playerId, String lobbyId);

    Optional<String> loadReturnLobby(UUID playerId);

    void clearReturnLobby(UUID playerId);
}
