package com.eren.lobbymanager.config;

import com.eren.lobbymanager.LobbyManagerPlugin;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.List;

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

    public int configVersion() {
        return config.getInt("config-version", 1);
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
        return matchMaterial(config.getString("gui.default-icon", "COMPASS"), Material.COMPASS);
    }

    public Material fillerMaterial() {
        return matchMaterial(config.getString("gui.filler-material", "GRAY_STAINED_GLASS_PANE"), Material.GRAY_STAINED_GLASS_PANE);
    }

    public boolean showHiddenToAdmin() {
        return config.getBoolean("gui.show-hidden-to-admin", true);
    }

    public boolean directLobbyCommandEnabled() {
        return config.getBoolean("behavior.enable-direct-lobby-command", true);
    }

    public boolean teleportOnJoin() {
        return config.getBoolean("behavior.teleport-on-join", true);
    }

    public boolean giveSelectorOnJoin() {
        return config.getBoolean("behavior.give-selector-on-join", true);
    }

    public int selectorSlot() {
        return Math.max(0, Math.min(8, config.getInt("behavior.selector-slot", 4)));
    }

    public boolean voidTeleport() {
        return config.getBoolean("behavior.void-teleport", true);
    }

    public boolean respawnToSpawn() {
        return config.getBoolean("behavior.respawn-to-spawn", true);
    }

    public int teleportCooldownSeconds() {
        return Math.max(0, config.getInt("behavior.teleport-cooldown-seconds", 3));
    }

    public int teleportWarmupSeconds() {
        return Math.max(0, config.getInt("behavior.teleport-warmup-seconds", 0));
    }

    public boolean cancelWarmupOnMove() {
        return config.getBoolean("behavior.cancel-warmup-on-move", true);
    }

    public Material selectorMaterial() {
        return matchMaterial(config.getString("selector-item.material", "COMPASS"), Material.COMPASS);
    }

    public String selectorName() {
        return config.getString("selector-item.name", "&aLobby Selector &7(Right Click)");
    }

    public List<String> selectorLore() {
        return config.getStringList("selector-item.lore");
    }

    public boolean metricsEnabled() {
        return config.getBoolean("metrics.enabled", true);
    }

    public int selectorSize() {
        int value = config.getInt("gui.selector-size", 54);
        value = Math.max(27, Math.min(54, value));
        return value - (value % 9);
    }

    public int adminSize() {
        int value = config.getInt("gui.admin-size", 54);
        value = Math.max(27, Math.min(54, value));
        return value - (value % 9);
    }

    public boolean fillEmptySlots() {
        return config.getBoolean("gui.fill-empty-slots", false);
    }

    public boolean clickSoundEnabled() {
        return config.getBoolean("gui.click-sound.enabled", true);
    }

    public String clickSoundName() {
        return config.getString("gui.click-sound.name", "UI_BUTTON_CLICK");
    }

    public float clickSoundVolume() {
        return (float) config.getDouble("gui.click-sound.volume", 1.0);
    }

    public float clickSoundPitch() {
        return (float) config.getDouble("gui.click-sound.pitch", 1.0);
    }

    public String lobbyOrder() {
        return config.getString("gui.lobby-order", "ID");
    }

    public String selectorItemNameFormat() {
        return config.getString("gui.selector-item-name", "{display_name}");
    }

    public List<String> selectorItemLore() {
        return config.getStringList("gui.selector-item-lore");
    }

    public String adminItemNameFormat() {
        return config.getString("gui.admin-item-name", "&f{display_name}");
    }

    public List<String> adminItemLore() {
        return config.getStringList("gui.admin-item-lore");
    }

    public String message(String key, String fallback) {
        return config.getString("messages." + key, fallback);
    }

    private Material matchMaterial(String value, Material fallback) {
        Material matched = Material.matchMaterial(value == null ? "" : value, true);
        return matched == null ? fallback : matched;
    }
}
