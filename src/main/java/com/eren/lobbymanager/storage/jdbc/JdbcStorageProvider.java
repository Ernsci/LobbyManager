package com.eren.lobbymanager.storage.jdbc;

import com.eren.lobbymanager.storage.LobbyRepository;
import com.eren.lobbymanager.storage.PlayerStateRepository;
import com.eren.lobbymanager.storage.SpawnRepository;
import com.eren.lobbymanager.storage.StorageProvider;

import java.io.IOException;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.logging.Logger;

public final class JdbcStorageProvider implements StorageProvider {

    private final DatabaseConfig config;
    private final Logger logger;
    private final JdbcSpawnRepository spawnRepository;
    private final JdbcLobbyRepository lobbyRepository;
    private final JdbcPlayerStateRepository playerStateRepository;
    private final ExecutorService databaseExecutor;

    public JdbcStorageProvider(DatabaseConfig config, Logger logger) {
        this.config = config;
        this.logger = logger;
        this.spawnRepository = new JdbcSpawnRepository(this);
        this.lobbyRepository = new JdbcLobbyRepository(this);
        this.playerStateRepository = new JdbcPlayerStateRepository(this);
        this.databaseExecutor = Executors.newSingleThreadExecutor(r -> {
            Thread thread = new Thread(r, "LobbyManager-DB");
            thread.setDaemon(true);
            return thread;
        });
    }

    @Override
    public void initialize() {
        try {
            if (config.sqlitePath() != null && config.sqlitePath().getParent() != null) {
                Files.createDirectories(config.sqlitePath().getParent());
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to create plugin data folder for SQLite", exception);
        }

        try (Connection connection = connection(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                CREATE TABLE IF NOT EXISTS spawn_location (
                    id INTEGER PRIMARY KEY,
                    world VARCHAR(128) NOT NULL,
                    x DOUBLE NOT NULL,
                    y DOUBLE NOT NULL,
                    z DOUBLE NOT NULL,
                    yaw FLOAT NOT NULL,
                    pitch FLOAT NOT NULL
                )
                """);
            statement.executeUpdate("""
                CREATE TABLE IF NOT EXISTS lobbies (
                    id VARCHAR(64) PRIMARY KEY,
                    display_name VARCHAR(128) NOT NULL,
                    icon VARCHAR(64) NOT NULL,
                    visible BOOLEAN NOT NULL,
                    world VARCHAR(128) NOT NULL,
                    x DOUBLE NOT NULL,
                    y DOUBLE NOT NULL,
                    z DOUBLE NOT NULL,
                    yaw FLOAT NOT NULL,
                    pitch FLOAT NOT NULL
                )
                """);
            statement.executeUpdate("""
                CREATE TABLE IF NOT EXISTS player_state (
                    player_uuid VARCHAR(36) PRIMARY KEY,
                    return_lobby_id VARCHAR(64) NULL
                )
                """);
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to initialize LobbyManager database", exception);
        }
    }

    Connection connection() throws SQLException {
        if (config.username() == null) {
            return DriverManager.getConnection(config.jdbcUrl());
        }
        return DriverManager.getConnection(config.jdbcUrl(), config.username(), config.password());
    }

    boolean usesSqlite() {
        return "sqlite".equalsIgnoreCase(config.type());
    }

    @Override
    public void close() {
        databaseExecutor.shutdown();
        try {
            if (!databaseExecutor.awaitTermination(5, TimeUnit.SECONDS)) {
                databaseExecutor.shutdownNow();
            }
        } catch (InterruptedException e) {
            databaseExecutor.shutdownNow();
            Thread.currentThread().interrupt();
        }
        logger.info("Closed LobbyManager storage provider: " + description());
    }

    @Override
    public SpawnRepository spawnRepository() {
        return spawnRepository;
    }

    @Override
    public LobbyRepository lobbyRepository() {
        return lobbyRepository;
    }

    @Override
    public PlayerStateRepository playerStateRepository() {
        return playerStateRepository;
    }

    @Override
    public String description() {
        return config.type() + " (" + config.jdbcUrl() + ")";
    }

    @Override
    public CompletableFuture<Void> runAsync(Runnable task) {
        return CompletableFuture.runAsync(task, databaseExecutor);
    }

    @Override
    public <T> CompletableFuture<T> supplyAsync(Supplier<T> task) {
        return CompletableFuture.supplyAsync(task, databaseExecutor);
    }
}
