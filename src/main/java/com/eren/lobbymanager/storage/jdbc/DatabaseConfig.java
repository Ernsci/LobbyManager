package com.eren.lobbymanager.storage.jdbc;

import com.eren.lobbymanager.LobbyManagerPlugin;
import com.eren.lobbymanager.config.PluginSettings;
import java.nio.file.Path;

public record DatabaseConfig(
    String type,
    String jdbcUrl,
    String username,
    String password,
    Path sqlitePath
) {

    public static DatabaseConfig fromSettings(LobbyManagerPlugin plugin, PluginSettings settings) {
        String type = settings.storageType().toLowerCase(java.util.Locale.ROOT);
        if ("mysql".equals(type) || "mariadb".equals(type)) {
            String url = "jdbc:mysql://"
                + settings.mysqlHost()
                + ":"
                + settings.mysqlPort()
                + "/"
                + settings.mysqlDatabase()
                + settings.mysqlParameters();
            return new DatabaseConfig(type, url, settings.mysqlUsername(), settings.mysqlPassword(), null);
        }

        Path sqlitePath = plugin.getDataFolder().toPath().resolve(settings.sqliteFile());
        String url = "jdbc:sqlite:" + sqlitePath;
        return new DatabaseConfig("sqlite", url, null, null, sqlitePath);
    }
}
