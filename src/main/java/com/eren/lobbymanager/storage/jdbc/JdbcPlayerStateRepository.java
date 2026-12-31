package com.eren.lobbymanager.storage.jdbc;

import com.eren.lobbymanager.storage.PlayerStateRepository;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

public final class JdbcPlayerStateRepository implements PlayerStateRepository {

    private final JdbcStorageProvider storageProvider;

    public JdbcPlayerStateRepository(JdbcStorageProvider storageProvider) {
        this.storageProvider = storageProvider;
    }

    @Override
    public void saveReturnLobby(UUID playerId, String lobbyId) {
        try (
            var connection = storageProvider.connection();
            PreparedStatement statement = connection.prepareStatement(saveSql())
        ) {
            statement.setString(1, playerId.toString());
            statement.setString(2, lobbyId);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to save player state", exception);
        }
    }

    private String saveSql() {
        if (storageProvider.usesSqlite()) {
            return """
                INSERT INTO player_state (player_uuid, return_lobby_id)
                VALUES (?, ?)
                ON CONFLICT(player_uuid) DO UPDATE SET
                    return_lobby_id = excluded.return_lobby_id
                """;
        }

        return """
            INSERT INTO player_state (player_uuid, return_lobby_id)
            VALUES (?, ?)
            ON DUPLICATE KEY UPDATE
                return_lobby_id = VALUES(return_lobby_id)
            """;
    }

    @Override
    public Optional<String> loadReturnLobby(UUID playerId) {
        try (
            var connection = storageProvider.connection();
            PreparedStatement statement = connection.prepareStatement("""
                SELECT return_lobby_id
                FROM player_state
                WHERE player_uuid = ?
                """)
        ) {
            statement.setString(1, playerId.toString());
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                return Optional.ofNullable(resultSet.getString("return_lobby_id"));
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to load player state", exception);
        }
    }

    @Override
    public void clearReturnLobby(UUID playerId) {
        try (
            var connection = storageProvider.connection();
            PreparedStatement statement = connection.prepareStatement("DELETE FROM player_state WHERE player_uuid = ?")
        ) {
            statement.setString(1, playerId.toString());
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to clear player state", exception);
        }
    }
}
