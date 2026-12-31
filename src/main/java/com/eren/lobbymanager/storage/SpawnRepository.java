package com.eren.lobbymanager.storage;

import com.eren.lobbymanager.model.SerializedLocation;
import java.util.Optional;

public interface SpawnRepository {

    void save(SerializedLocation location);

    Optional<SerializedLocation> load();
}
