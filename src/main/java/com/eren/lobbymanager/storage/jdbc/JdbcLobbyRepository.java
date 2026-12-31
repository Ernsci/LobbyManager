package com.eren.lobbymanager.storage.jdbc;

import com.eren.lobbymanager.model.Lobby;
import com.eren.lobbymanager.model.SerializedLocation;
import com.eren.lobbymanager.storage.LobbyRepository;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.bukkit.Material;

public final class JdbcLobbyRepository implements LobbyRepository {

    private final JdbcStorageProvider storageProvider;

    public JdbcLobbyRepository(JdbcStorageProvider storageProvider) {
        this.storageProvider = storageProvider;
    }

    @Override
    public void save(Lobby lobby) {
        try (
            var connection = storageProvider.connection();
            PreparedStatement statement = connection.prepareStatement(saveSql())
        ) {
            statement.setString(1, lobby.id());
            statement.setString(2, lobby.displayName());
            statement.setString(3, lobby.icon().name());
            statement.setBoolean(4, lobby.visible());
            statement.setString(5, lobby.location().world());
            statement.setDouble(6, lobby.location().x());
            statement.setDouble(7, lobby.location().y());
            statement.setDouble(8, lobby.location().z());
            statement.setFloat(9, lobby.location().yaw());
            statement.setFloat(10, lobby.location().pitch());
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to save lobby " + lobby.id(), exception);
        }
    }

    private String saveSql() {
        if (storageProvider.usesSqlite()) {
            return """
                INSERT INTO lobbies (id, display_name, icon, visible, world, x, y, z, yaw, pitch)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT(id) DO UPDATE SET
                    display_name = excluded.display_name,
                    icon = excluded.icon,
                    visible = excluded.visible,
                    world = excluded.world,
                    x = excluded.x,
                    y = excluded.y,
                    z = excluded.z,
                    yaw = excluded.yaw,
                    pitch = excluded.pitch
                """;
        }

        return """
            INSERT INTO lobbies (id, display_name, icon, visible, world, x, y, z, yaw, pitch)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE
                display_name = VALUES(display_name),
                icon = VALUES(icon),
                visible = VALUES(visible),
                world = VALUES(world),
                x = VALUES(x),
                y = VALUES(y),
                z = VALUES(z),
                yaw = VALUES(yaw),
                pitch = VALUES(pitch)
            """;
    }

    @Override
    public List<Lobby> findAll() {
        try (
            var connection = storageProvider.connection();
            PreparedStatement statement = connection.prepareStatement("""
                SELECT id, display_name, icon, visible, world, x, y, z, yaw, pitch
                FROM lobbies
                ORDER BY id ASC
                """);
            ResultSet resultSet = statement.executeQuery()
        ) {
            List<Lobby> lobbies = new ArrayList<>();
            while (resultSet.next()) {
                lobbies.add(mapLobby(resultSet));
            }
            return lobbies;
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to load lobbies", exception);
        }
    }

    @Override
    public Optional<Lobby> findById(String id) {
        try (
            var connection = storageProvider.connection();
            PreparedStatement statement = connection.prepareStatement("""
                SELECT id, display_name, icon, visible, world, x, y, z, yaw, pitch
                FROM lobbies
                WHERE id = ?
                """)
        ) {
            statement.setString(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                return Optional.of(mapLobby(resultSet));
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to load lobby " + id, exception);
        }
    }

    @Override
    public void delete(String id) {
        try (
            var connection = storageProvider.connection();
            PreparedStatement statement = connection.prepareStatement("DELETE FROM lobbies WHERE id = ?")
        ) {
            statement.setString(1, id);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to delete lobby " + id, exception);
        }
    }

    private Lobby mapLobby(ResultSet resultSet) throws SQLException {
        Material material = Material.matchMaterial(resultSet.getString("icon"), true);
        if (material == null) {
            material = Material.COMPASS;
        }
        return new Lobby(
            resultSet.getString("id"),
            resultSet.getString("display_name"),
            material,
            resultSet.getBoolean("visible"),
            new SerializedLocation(
                resultSet.getString("world"),
                resultSet.getDouble("x"),
                resultSet.getDouble("y"),
                resultSet.getDouble("z"),
                resultSet.getFloat("yaw"),
                resultSet.getFloat("pitch")
            )
        );
    }
}
