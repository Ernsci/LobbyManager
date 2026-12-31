package com.eren.lobbymanager.storage;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

public interface StorageProvider {

    void initialize();

    void close();

    SpawnRepository spawnRepository();

    LobbyRepository lobbyRepository();

    PlayerStateRepository playerStateRepository();

    String description();

    default CompletableFuture<Void> runAsync(Runnable task) {
        task.run();
        return CompletableFuture.completedFuture(null);
    }

    default <T> CompletableFuture<T> supplyAsync(Supplier<T> task) {
        return CompletableFuture.completedFuture(task.get());
    }
}
