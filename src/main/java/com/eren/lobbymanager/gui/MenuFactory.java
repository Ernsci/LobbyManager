package com.eren.lobbymanager.gui;

import com.eren.lobbymanager.LobbyManagerPlugin;
import com.eren.lobbymanager.model.Lobby;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

public final class MenuFactory {

    public static final String ACTION_OPEN_EDITOR = "open_editor";
    public static final String ACTION_CREATE = "create";
    public static final String ACTION_SET_LOCATION = "set_location";
    public static final String ACTION_SET_DISPLAY_NAME = "set_display_name";
    public static final String ACTION_SET_ICON = "set_icon";
    public static final String ACTION_TOGGLE_VISIBILITY = "toggle_visibility";
    public static final String ACTION_DELETE = "delete";
    public static final String ACTION_TELEPORT = "teleport";
    public static final String ACTION_BACK = "back";

    private final LobbyManagerPlugin plugin;
    private final NamespacedKey actionKey;
    private final NamespacedKey lobbyIdKey;

    public MenuFactory(LobbyManagerPlugin plugin) {
        this.plugin = plugin;
        this.actionKey = new NamespacedKey(plugin, "action");
        this.lobbyIdKey = new NamespacedKey(plugin, "lobby-id");
    }

    public Inventory buildLobbySelector() {
        LobbySelectorHolder holder = new LobbySelectorHolder();
        Inventory inventory = Bukkit.createInventory(holder, 54, title(plugin.settings().lobbyTitle()));
        holder.setInventory(inventory);
        fillBorder(inventory);
        List<Lobby> lobbies = plugin.lobbyService().visibleLobbies();
        int slot = 10;
        for (Lobby lobby : lobbies) {
            inventory.setItem(slot, actionItem(lobby.icon(), lobby.displayName(), List.of(
                "&7Click to teleport",
                "&8ID: &f" + lobby.id()
            ), ACTION_TELEPORT, lobby.id()));
            slot = nextGridSlot(slot);
            if (slot == -1) {
                break;
            }
        }
        return inventory;
    }

    public Inventory buildAdminPanel() {
        AdminPanelHolder holder = new AdminPanelHolder();
        Inventory inventory = Bukkit.createInventory(holder, 54, title(plugin.settings().adminTitle()));
        holder.setInventory(inventory);
        fillBorder(inventory);
        inventory.setItem(49, actionItem(Material.ANVIL, "&aCreate Lobby", List.of(
            "&7Create a new named lobby",
            "&7using a quick chat prompt"
        ), ACTION_CREATE, null));

        int slot = 10;
        for (Lobby lobby : plugin.lobbyService().allLobbies()) {
            inventory.setItem(slot, actionItem(lobby.icon(), "&f" + lobby.displayName(), List.of(
                "&8ID: &f" + lobby.id(),
                "&7Visible: " + (lobby.visible() ? "&aYes" : "&cNo"),
                "&eClick to manage"
            ), ACTION_OPEN_EDITOR, lobby.id()));
            slot = nextGridSlot(slot);
            if (slot == -1) {
                break;
            }
        }
        return inventory;
    }

    public Inventory buildLobbyEditor(Lobby lobby) {
        LobbyEditorHolder holder = new LobbyEditorHolder(lobby.id());
        String titleText = plugin.settings().editorTitle().replace("{name}", safe(lobby.displayName()));
        Inventory inventory = Bukkit.createInventory(holder, 27, title(titleText));
        holder.setInventory(inventory);
        fillBorder(inventory);
        inventory.setItem(10, actionItem(Material.ENDER_PEARL, "&bSet Location", List.of(
            "&7Save your current position",
            "&7as this lobby's teleport point"
        ), ACTION_SET_LOCATION, lobby.id()));
        inventory.setItem(11, actionItem(Material.NAME_TAG, "&eRename Display", List.of(
            "&7Current: &f" + safe(lobby.displayName()),
            "&7Uses chat input"
        ), ACTION_SET_DISPLAY_NAME, lobby.id()));
        inventory.setItem(12, actionItem(lobby.icon(), "&dChange Icon", List.of(
            "&7Current: &f" + lobby.icon().name(),
            "&7Uses chat input"
        ), ACTION_SET_ICON, lobby.id()));
        inventory.setItem(14, actionItem(lobby.visible() ? Material.LIME_DYE : Material.GRAY_DYE, "&aToggle Visibility", List.of(
            "&7Current: " + (lobby.visible() ? "&aVisible" : "&cHidden"),
            "&7Hidden lobbies are removed from",
            "&7the player selector"
        ), ACTION_TOGGLE_VISIBILITY, lobby.id()));
        inventory.setItem(15, actionItem(Material.REDSTONE_TORCH, "&cDelete Lobby", List.of(
            "&7Remove this lobby entry",
            "&7from storage immediately"
        ), ACTION_DELETE, lobby.id()));
        inventory.setItem(16, actionItem(Material.COMPASS, "&fBack", List.of(
            "&7Return to the admin panel"
        ), ACTION_BACK, lobby.id()));
        return inventory;
    }

    public String actionOf(ItemStack itemStack) {
        if (itemStack == null || !itemStack.hasItemMeta()) {
            return null;
        }
        return itemStack.getItemMeta().getPersistentDataContainer().get(actionKey, PersistentDataType.STRING);
    }

    public String lobbyIdOf(ItemStack itemStack) {
        if (itemStack == null || !itemStack.hasItemMeta()) {
            return null;
        }
        return itemStack.getItemMeta().getPersistentDataContainer().get(lobbyIdKey, PersistentDataType.STRING);
    }

    private ItemStack actionItem(Material material, String name, List<String> lore, String action, String lobbyId) {
        ItemStack itemStack = new ItemStack(material);
        ItemMeta itemMeta = itemStack.getItemMeta();
        itemMeta.displayName(noItalic(plugin.messages().component(name)));
        itemMeta.lore(lore.stream().map(line -> noItalic(plugin.messages().component(line))).toList());
        itemMeta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        itemMeta.getPersistentDataContainer().set(actionKey, PersistentDataType.STRING, action);
        if (lobbyId != null) {
            itemMeta.getPersistentDataContainer().set(lobbyIdKey, PersistentDataType.STRING, lobbyId);
        }
        itemStack.setItemMeta(itemMeta);
        return itemStack;
    }

    private void fillBorder(Inventory inventory) {
        ItemStack filler = new ItemStack(Material.BLACK_STAINED_GLASS_PANE);
        ItemMeta meta = filler.getItemMeta();
        meta.displayName(Component.space());
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
        filler.setItemMeta(meta);
        for (int i = 0; i < inventory.getSize(); i++) {
            if (i < 9 || i >= inventory.getSize() - 9 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, filler);
            }
        }
    }

    private int nextGridSlot(int current) {
        int next = current + 1;
        if (next % 9 == 8) {
            next += 2;
        }
        return next >= 44 ? -1 : next;
    }

    private Component title(String text) {
        return noItalic(plugin.messages().component(text));
    }

    private Component noItalic(Component component) {
        return component.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    private String safe(String value) {
        return plugin.messages().escape(value == null ? "" : value);
    }
}
