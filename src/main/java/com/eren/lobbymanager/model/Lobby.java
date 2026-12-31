package com.eren.lobbymanager.model;

import org.bukkit.Material;

public record Lobby(String id, String displayName, Material icon, boolean visible, SerializedLocation location) {

    public Lobby withDisplayName(String newDisplayName) {
        return new Lobby(id, newDisplayName, icon, visible, location);
    }

    public Lobby withIcon(Material newIcon) {
        return new Lobby(id, displayName, newIcon, visible, location);
    }

    public Lobby withVisible(boolean newVisible) {
        return new Lobby(id, displayName, icon, newVisible, location);
    }

    public Lobby withLocation(SerializedLocation newLocation) {
        return new Lobby(id, displayName, icon, visible, newLocation);
    }
}
