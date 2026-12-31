package com.eren.lobbymanager.storage;

import com.eren.lobbymanager.model.Lobby;
import java.util.List;
import java.util.Optional;

public interface LobbyRepository {

    void save(Lobby lobby);

    List<Lobby> findAll();

    Optional<Lobby> findById(String id);

    void delete(String id);
}
