package com.eren.lobbymanager.service;

import com.eren.lobbymanager.LobbyManagerPlugin;
import com.eren.lobbymanager.config.PluginSettings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Map;

public final class MessageService {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();
    private static final MiniMessage MINI = MiniMessage.miniMessage();

    private final LobbyManagerPlugin plugin;
    private PluginSettings settings;

    public MessageService(LobbyManagerPlugin plugin, PluginSettings settings) {
        this.plugin = plugin;
        this.settings = settings;
    }

    public void reload() {
        this.settings = plugin.settings();
    }

    public void send(CommandSender sender, String key, String fallback) {
        send(sender, key, fallback, Map.of());
    }

    public void send(CommandSender sender, String key, String fallback, Map<String, String> placeholders) {
        sender.sendMessage(component(rawMessage(key, fallback, placeholders)));
    }

    public String rawMessage(String key, String fallback, Map<String, String> placeholders) {
        String message = settings.message("prefix", "&6LobbyManager &8» &r") + settings.message(key, fallback);
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            message = message.replace("{" + entry.getKey() + "}", escape(entry.getValue()));
        }
        return message;
    }

    public Component component(String text) {
        if (text == null || text.isEmpty()) {
            return Component.empty();
        }
        if (text.indexOf('&') >= 0) {
            return LEGACY.deserialize(text);
        }
        return MINI.deserialize(text);
    }

    public String colorize(String text) {
        return LEGACY.serialize(component(text));
    }

    public boolean requirePlayer(CommandSender sender) {
        if (sender instanceof Player) {
            return true;
        }
        send(sender, "players-only", "&cOnly players can use this command.");
        return false;
    }

    public String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "").replace("§", "");
    }
}
