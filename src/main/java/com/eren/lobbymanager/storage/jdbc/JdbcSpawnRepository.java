package com.eren.lobbymanager.storage.jdbc;

import com.eren.lobbymanager.model.SerializedLocation;
import com.eren.lobbymanager.storage.SpawnRepository;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public final class JdbcSpawnRepository implements SpawnRepository {

    private final JdbcStorageProvider storageProvider;

    public JdbcSpawnRepository(JdbcStorageProvider storageProvider) {
        this.storageProvider = storageProvider;
    }

    @Override
    public void save(SerializedLocation location) {
        try (
            var connection = storageProvider.connection();
            PreparedStatement statement = connection.prepareStatement(saveSql())
        ) {
            statement.setString(1, location.world());
            statement.setDouble(2, location.x());
            statement.setDouble(3, location.y());
            statement.setDouble(4, location.z());
            statement.setFloat(5, location.yaw());
            statement.setFloat(6, location.pitch());
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to save spawn location", exception);
        }
    }

    private String saveSql() {
        if (storageProvider.usesSqlite()) {
            return """
                INSERT INTO spawn_location (id, world, x, y, z, yaw, pitch)
                VALUES (1, ?, ?, ?, ?, ?, ?)
                ON CONFLICT(id) DO UPDATE SET
                    world = excluded.world,
                    x = excluded.x,
                    y = excluded.y,
                    z = excluded.z,
                    yaw = excluded.yaw,
                    pitch = excluded.pitch
                """;
        }

        return """
            INSERT INTO spawn_location (id, world, x, y, z, yaw, pitch)
            VALUES (1, ?, ?, ?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE
                world = VALUES(world),
                x = VALUES(x),
                y = VALUES(y),
                z = VALUES(z),
                yaw = VALUES(yaw),
                pitch = VALUES(pitch)
            """;
    }

    @Override
    public Optional<SerializedLocation> load() {
        try (
            var connection = storageProvider.connection();
            PreparedStatement statement = connection.prepareStatement("SELECT world, x, y, z, yaw, pitch FROM spawn_location WHERE id = 1");
            ResultSet resultSet = statement.executeQuery()
        ) {
            if (!resultSet.next()) {
                return Optional.empty();
            }
            return Optional.of(new SerializedLocation(
                resultSet.getString("world"),
                resultSet.getDouble("x"),
                resultSet.getDouble("y"),
                resultSet.getDouble("z"),
                resultSet.getFloat("yaw"),
                resultSet.getFloat("pitch")
            ));
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to load spawn location", exception);
        }
    }
}
