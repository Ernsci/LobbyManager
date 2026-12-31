package com.eren.lobbymanager.config;

import com.eren.lobbymanager.LobbyManagerPlugin;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;

public final class PluginSettings {

    private final LobbyManagerPlugin plugin;
    private FileConfiguration config;

    public PluginSettings(LobbyManagerPlugin plugin) {
        this.plugin = plugin;
        this.config = plugin.getConfig();
    }

    public void reload() {
        this.config = plugin.getConfig();
    }

    public String storageType() {
        return config.getString("storage.type", "sqlite");
    }

    public String sqliteFile() {
        return config.getString("storage.sqlite-file", "lobbymanager.db");
    }

    public String mysqlHost() {
        return config.getString("storage.mysql.host", "localhost");
    }

    public int mysqlPort() {
        return config.getInt("storage.mysql.port", 3306);
    }

    public String mysqlDatabase() {
        return config.getString("storage.mysql.database", "lobbymanager");
    }

    public String mysqlUsername() {
        return config.getString("storage.mysql.username", "root");
    }

    public String mysqlPassword() {
        return config.getString("storage.mysql.password", "");
    }

    public String mysqlParameters() {
        return config.getString("storage.mysql.parameters", "");
    }

    public String lobbyTitle() {
        return config.getString("gui.lobby-title", "&8Lobby Selector");
    }

    public String adminTitle() {
        return config.getString("gui.admin-title", "&8Lobby Manager");
    }

    public String editorTitle() {
        return config.getString("gui.editor-title", "&8Edit Lobby: &f{name}");
    }

    public Material defaultIcon() {
        return Material.matchMaterial(config.getString("gui.default-icon", "COMPASS"), true) == null
            ? Material.COMPASS
            : Material.matchMaterial(config.getString("gui.default-icon", "COMPASS"), true);
    }

    public boolean directLobbyCommandEnabled() {
        return config.getBoolean("behavior.enable-direct-lobby-command", true);
    }

    public boolean metricsEnabled() {
        return config.getBoolean("metrics.enabled", true);
    }

    public String message(String key, String fallback) {
        return config.getString("messages." + key, fallback);
    }
}
