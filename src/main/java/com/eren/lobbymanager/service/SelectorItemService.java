package com.eren.lobbymanager.service;

import com.eren.lobbymanager.LobbyManagerPlugin;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public final class SelectorItemService {

    private final LobbyManagerPlugin plugin;
    private final NamespacedKey key;

    public SelectorItemService(LobbyManagerPlugin plugin) {
        this.plugin = plugin;
        this.key = new NamespacedKey(plugin, "selector-item");
    }

    public ItemStack create() {
        ItemStack item = new ItemStack(plugin.settings().selectorMaterial());
        ItemMeta meta = item.getItemMeta();
        meta.displayName(plugin.messages().component(plugin.settings().selectorName()).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE));
        meta.lore(plugin.settings().selectorLore().stream().map(line -> plugin.messages().component(line).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE)).toList());
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        meta.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    public boolean isSelector(ItemStack itemStack) {
        if (itemStack == null || !itemStack.hasItemMeta()) {
            return false;
        }
        return itemStack.getItemMeta().getPersistentDataContainer().has(key, PersistentDataType.BYTE);
    }

    public void give(Player player) {
        if (!plugin.settings().giveSelectorOnJoin()) {
            return;
        }
        int slot = plugin.settings().selectorSlot();
        ItemStack existing = player.getInventory().getItem(slot);
        if (existing == null || existing.getType().isAir() || isSelector(existing)) {
            player.getInventory().setItem(slot, create());
        } else {
            player.getInventory().addItem(create());
        }
    }
}
