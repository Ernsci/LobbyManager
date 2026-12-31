package com.eren.lobbymanager.model;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

public record SerializedLocation(String world, double x, double y, double z, float yaw, float pitch) {

    public static SerializedLocation fromLocation(Location location) {
        String worldName = location.getWorld() == null ? "world" : location.getWorld().getName();
        return new SerializedLocation(
            worldName,
            location.getX(),
            location.getY(),
            location.getZ(),
            location.getYaw(),
            location.getPitch()
        );
    }

    public Location toLocation() {
        World bukkitWorld = Bukkit.getWorld(world);
        if (bukkitWorld == null) {
            return null;
        }
        return new Location(bukkitWorld, x, y, z, yaw, pitch);
    }
}
