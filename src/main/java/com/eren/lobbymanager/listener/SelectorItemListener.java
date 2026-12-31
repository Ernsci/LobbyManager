package com.eren.lobbymanager.listener;

import com.eren.lobbymanager.LobbyManagerPlugin;
import com.eren.lobbymanager.gui.MenuFactory;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

public final class SelectorItemListener implements Listener {

    private final LobbyManagerPlugin plugin;
    private final MenuFactory menus;

    public SelectorItemListener(LobbyManagerPlugin plugin) {
        this.plugin = plugin;
        this.menus = new MenuFactory(plugin);
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        ItemStack item = event.getItem();
        if (!plugin.selectorItemService().isSelector(item)) {
            return;
        }
        event.setCancelled(true);
        Player player = event.getPlayer();
        if (!player.hasPermission("lobbymanager.lobby")) {
            plugin.messages().send(player, "no-permission", "&cYou do not have permission to do that.");
            return;
        }
        player.openInventory(menus.buildLobbySelector(player));
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        if (plugin.selectorItemService().isSelector(event.getItemDrop().getItemStack())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        ItemStack current = event.getCurrentItem();
        ItemStack cursor = event.getCursor();
        if (plugin.selectorItemService().isSelector(current) || plugin.selectorItemService().isSelector(cursor)) {
            if (event.getView().getTopInventory().getHolder() instanceof com.eren.lobbymanager.gui.BaseMenuHolder) {
                return;
            }
            event.setCancelled(true);
        }
    }
}
